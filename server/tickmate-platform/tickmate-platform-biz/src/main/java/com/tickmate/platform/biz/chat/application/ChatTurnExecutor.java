package com.tickmate.platform.biz.chat.application;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.tickmate.common.core.exception.ServiceException;
import com.tickmate.common.core.utils.JsonUtil;
import com.tickmate.common.core.utils.StrUtil;
import com.tickmate.common.security.context.UserContext;
import com.tickmate.common.security.model.AuthUser;
import com.tickmate.platform.api.chat.entity.ChatMessage;
import com.tickmate.platform.api.chat.entity.ChatSession;
import com.tickmate.platform.api.chat.entity.ChatTurn;
import com.tickmate.platform.biz.chat.mapper.ChatMessageMapper;
import com.tickmate.platform.biz.chat.mapper.ChatSessionMapper;
import com.tickmate.platform.biz.chat.service.ChatTurnService;
import com.tickmate.platform.biz.ticket.agent.ScenicTicketAgent;
import com.tickmate.platform.biz.ticket.config.AiProperties;
import com.tickmate.platform.biz.ticket.job.JobDeferredException;
import com.tickmate.platform.biz.ticket.trace.ChatTraceContext;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * 执行一个已入队的对话轮次。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ChatTurnExecutor {

    private static final String ROLE_USER = "USER";
    private static final String ROLE_ASSISTANT = "ASSISTANT";
    private static final int TITLE_MAX_LENGTH = 20;

    private final ChatSessionMapper sessionMapper;
    private final ChatMessageMapper messageMapper;
    private final ScenicTicketAgent agent;
    private final AiProperties aiProperties;
    private final ChatTurnService chatTurnService;

    public void execute(Long turnId) {
        ChatTurn turn = chatTurnService.getEntity(turnId);
        if (turn == null
                || ChatTurn.STATUS_DONE.equals(turn.getStatus())
                || ChatTurn.STATUS_FAILED.equals(turn.getStatus())) {
            return;
        }
        if (!chatTurnService.isEarliestUnfinished(turn)) {
            throw new JobDeferredException(2, "等待同会话前序轮次完成");
        }
        if (!chatTurnService.claim(turnId)) {
            throw new JobDeferredException(2, "同会话已有轮次正在执行");
        }

        ChatSession session = sessionMapper.selectById(turn.getSessionId());
        if (session == null) {
            chatTurnService.fail(turnId, "会话不存在");
            return;
        }

        try {
            UserContext.bind(userOf(turn));
            ChatTraceContext.bind(session.getId(), session.getSessionNo());

            ChatMessage existingAssistant = messageMapper.selectByTurnAndRole(turnId, ROLE_ASSISTANT);
            if (existingAssistant != null) {
                completeFromExistingAssistant(turnId, existingAssistant);
                return;
            }

            ensureUserMessage(session, turn);
            List<Message> history = loadHistory(session.getId());
            AssistantMessage answer = agent.chat(history);
            String answerText = answer.getText() == null ? "" : answer.getText();

            List<ChatTraceContext.Card> cards = ChatTraceContext.takeCards();
            String cardsJson = cards.isEmpty() ? null : JsonUtil.toJson(cards);
            ChatTraceContext.Context trace = ChatTraceContext.get();
            ChatMessage saved = appendMessage(session.getId(), turnId, ROLE_ASSISTANT, answerText,
                    ChatTraceContext.toolCallsJson(),
                    trace == null ? null : trace.getPromptTokens(),
                    trace == null ? null : trace.getCompletionTokens(),
                    trace == null ? null : trace.getCost());

            chatTurnService.complete(turnId, answerText, cardsJson, saved.getToolCalls(),
                    saved.getId(), saved.getPromptTokens(), saved.getCompletionTokens(), saved.getCost());
        } catch (JobDeferredException e) {
            throw e;
        } catch (Exception e) {
            String reason = e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage();
            log.error("对话轮次执行失败：turnId={}, session={}", turnId, session.getSessionNo(), e);
            chatTurnService.fail(turnId, reason);
        } finally {
            UserContext.clear();
            ChatTraceContext.clear();
        }
    }

    private AuthUser userOf(ChatTurn turn) {
        AuthUser user = new AuthUser();
        user.setId(turn.getUserId());
        user.setTenantId(turn.getTenantId());
        user.setAccount("chat-user-" + turn.getUserId());
        user.setStatus(1);
        return user;
    }

    private void completeFromExistingAssistant(Long turnId, ChatMessage assistant) {
        chatTurnService.complete(turnId, assistant.getContent(), null,
                assistant.getToolCalls(), assistant.getId(),
                assistant.getPromptTokens(), assistant.getCompletionTokens(), assistant.getCost());
    }

    private void ensureUserMessage(ChatSession session, ChatTurn turn) {
        ChatMessage existing = messageMapper.selectByTurnAndRole(turn.getId(), ROLE_USER);
        if (existing == null) {
            appendMessage(session.getId(), turn.getId(), ROLE_USER, turn.getUserText(),
                    null, null, null, null);
        }
        fillTitleIfNeeded(session, turn.getUserText());
    }

    private ChatMessage appendMessage(Long sessionId, Long turnId, String role, String content,
                                      String toolCalls, Integer promptTokens,
                                      Integer completionTokens, BigDecimal cost) {
        ChatMessage message = new ChatMessage();
        message.setSessionId(sessionId);
        message.setTurnId(turnId);
        message.setRole(role);
        message.setContent(content);
        message.setToolCalls(toolCalls);
        message.setPromptTokens(promptTokens);
        message.setCompletionTokens(completionTokens);
        message.setCost(cost);
        if (messageMapper.insert(message) != 1) {
            throw new ServiceException("对话消息写入失败");
        }
        return message;
    }

    private void fillTitleIfNeeded(ChatSession session, String userText) {
        if (StrUtil.isNotBlank(session.getTitle())) {
            return;
        }
        String title = userText.length() <= TITLE_MAX_LENGTH
                ? userText : userText.substring(0, TITLE_MAX_LENGTH);
        ChatSession update = new ChatSession();
        update.setId(session.getId());
        update.setTitle(title);
        sessionMapper.updateById(update);
        session.setTitle(title);
    }

    private List<Message> loadHistory(Long sessionId) {
        List<ChatMessage> latest = messageMapper.selectList(Wrappers.<ChatMessage>lambdaQuery()
                .eq(ChatMessage::getSessionId, sessionId)
                .in(ChatMessage::getRole, List.of(ROLE_USER, ROLE_ASSISTANT))
                .orderByDesc(ChatMessage::getCreateTime)
                .orderByDesc(ChatMessage::getId)
                .last("LIMIT " + aiProperties.getMemoryWindow()));
        Collections.reverse(latest);
        List<Message> messages = new ArrayList<>(latest.size());
        for (ChatMessage message : latest) {
            if (ROLE_USER.equals(message.getRole())) {
                messages.add(new UserMessage(message.getContent() == null ? "" : message.getContent()));
            } else if (ROLE_ASSISTANT.equals(message.getRole())) {
                messages.add(new AssistantMessage(message.getContent() == null ? "" : message.getContent()));
            }
        }
        return messages;
    }
}
