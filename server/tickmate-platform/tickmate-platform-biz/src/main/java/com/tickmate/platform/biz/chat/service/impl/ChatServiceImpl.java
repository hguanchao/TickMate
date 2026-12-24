package com.tickmate.platform.biz.chat.service.impl;

import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.tickmate.common.core.exception.ServiceException;
import com.tickmate.common.core.utils.JsonUtil;
import com.tickmate.common.core.utils.StrUtil;
import com.tickmate.common.security.context.UserContext;
import com.tickmate.common.security.model.AuthUser;
import com.tickmate.common.security.utils.AuthUtil;
import com.tickmate.platform.api.chat.dto.ChatMessageVO;
import com.tickmate.platform.api.chat.dto.ChatSendDTO;
import com.tickmate.platform.api.chat.dto.ChatTurnVO;
import com.tickmate.platform.api.chat.entity.ChatMessage;
import com.tickmate.platform.api.chat.entity.ChatSession;
import com.tickmate.platform.api.chat.entity.ChatTurn;
import com.tickmate.platform.biz.chat.mapper.ChatMessageMapper;
import com.tickmate.platform.biz.chat.mapper.ChatSessionMapper;
import com.tickmate.platform.biz.chat.service.ChatTurnService;
import com.tickmate.platform.biz.chat.service.IChatService;
import com.tickmate.platform.biz.ticket.agent.ScenicTicketAgent;
import com.tickmate.platform.biz.ticket.config.AiProperties;
import com.tickmate.platform.biz.ticket.job.JobDeferredException;
import com.tickmate.platform.biz.ticket.trace.ChatTraceContext;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import lombok.extern.slf4j.Slf4j;
import org.redisson.api.RRateLimiter;
import org.redisson.api.RateType;
import org.redisson.api.RedissonClient;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.stereotype.Service;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;
import tools.jackson.core.type.TypeReference;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Semaphore;
import java.util.concurrent.TimeUnit;

/**
 * 对话服务：请求入持久化队列，Worker 执行 Agent，SSE 线程只订阅轮次结果。
 */
@Slf4j
@Service
public class ChatServiceImpl implements IChatService {

    private static final String SESSION_NO_PREFIX = "TM";
    private static final String ROLE_USER = "USER";
    private static final String ROLE_ASSISTANT = "ASSISTANT";
    private static final int CHUNK_SIZE = 80;
    private static final int TITLE_MAX_LENGTH = 20;
    private static final long SSE_TIMEOUT_MS = 300_000L;
    private static final long POLL_INTERVAL_MS = 250L;

    private final ChatSessionMapper sessionMapper;
    private final ChatMessageMapper messageMapper;
    private final ScenicTicketAgent agent;
    private final AiProperties aiProperties;
    private final RedissonClient redissonClient;
    private final ChatTurnService chatTurnService;

    private final ExecutorService streamExecutor = Executors.newVirtualThreadPerTaskExecutor();
    private Semaphore sseSlots;

    public ChatServiceImpl(ChatSessionMapper sessionMapper,
                           ChatMessageMapper messageMapper,
                           ScenicTicketAgent agent,
                           AiProperties aiProperties,
                           RedissonClient redissonClient,
                           ChatTurnService chatTurnService) {
        this.sessionMapper = sessionMapper;
        this.messageMapper = messageMapper;
        this.agent = agent;
        this.aiProperties = aiProperties;
        this.redissonClient = redissonClient;
        this.chatTurnService = chatTurnService;
    }

    @PostConstruct
    void initSseSlots() {
        sseSlots = new Semaphore(
                Math.max(1, aiProperties.getChat().getMaxSseConnectionsPerNode()), true);
    }

    @PreDestroy
    void shutdownStreamExecutor() {
        streamExecutor.shutdownNow();
    }

    @Override
    public SseEmitter stream(ChatSendDTO dto) {
        AuthUser authUser = AuthUtil.getUser();
        if (authUser == null || authUser.getId() == null) {
            throw new ServiceException("请先登录后再对话");
        }
        checkUserRateLimit(authUser.getId());

        boolean slotAcquired;
        try {
            slotAcquired = sseSlots.tryAcquire(
                    Math.max(0, aiProperties.getChat().getSseAcquireWaitMs()), TimeUnit.MILLISECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new ServiceException("对话排队被中断，请稍后重试");
        }
        if (!slotAcquired) {
            throw new ServiceException("当前对话连接较多，请稍后重试");
        }

        ChatTurn turn;
        try {
            ChatSession session = resolveSession(dto.getSessionNo(), authUser.getId());
            turn = chatTurnService.enqueue(session, dto.getMessage(), authUser);
        } catch (RuntimeException e) {
            sseSlots.release();
            throw e;
        }

        SseEmitter emitter = new SseEmitter(SSE_TIMEOUT_MS);
        try {
            streamExecutor.execute(() -> {
                try {
                    streamTurn(emitter, turn);
                } finally {
                    sseSlots.release();
                }
            });
            return emitter;
        } catch (RuntimeException e) {
            sseSlots.release();
            throw e;
        }
    }

    @Override
    public List<ChatSession> listSessions() {
        Long userId = AuthUtil.getUserId();
        if (userId == null) {
            throw new ServiceException("请先登录后再对话");
        }
        return sessionMapper.selectList(Wrappers.<ChatSession>lambdaQuery()
                .eq(ChatSession::getUserId, userId)
                .orderByDesc(ChatSession::getUpdateTime));
    }

    @Override
    public List<ChatMessageVO> listMessages(String sessionNo) {
        ChatSession session = requireOwnedSession(sessionNo);
        List<ChatMessage> messages = messageMapper.selectList(Wrappers.<ChatMessage>lambdaQuery()
                .eq(ChatMessage::getSessionId, session.getId())
                .orderByAsc(ChatMessage::getCreateTime)
                .orderByAsc(ChatMessage::getId));
        List<ChatMessageVO> result = new ArrayList<>(messages.size());
        for (ChatMessage message : messages) {
            ChatMessageVO vo = new ChatMessageVO();
            vo.setId(message.getId());
            vo.setRole(message.getRole());
            vo.setContent(message.getContent());
            vo.setToolCalls(message.getToolCalls());
            vo.setPromptTokens(message.getPromptTokens());
            vo.setCompletionTokens(message.getCompletionTokens());
            vo.setCost(message.getCost());
            vo.setCreateTime(message.getCreateTime());
            result.add(vo);
        }
        return result;
    }

    @Override
    public ChatTurnVO getTurn(String turnNo) {
        return chatTurnService.getVOByTurnNo(turnNo);
    }

    /**
     * Worker 执行入口。同一会话只允许最早未完成轮次运行。
     */
    @Override
    public void executeTurn(Long turnId) {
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
        AuthUser user = new AuthUser();
        user.setId(turn.getUserId());
        user.setTenantId(turn.getTenantId());
        user.setAccount("chat-user-" + turn.getUserId());
        user.setStatus(1);

        try {
            UserContext.bind(user);
            ChatTraceContext.bind(session.getId(), session.getSessionNo());

            // 节点崩溃后的任务重放：已有助手消息时直接完成，不重复调用模型。
            ChatMessage existingAssistant = messageMapper.selectByTurnAndRole(turnId, ROLE_ASSISTANT);
            if (existingAssistant != null) {
                chatTurnService.complete(turnId, existingAssistant.getContent(), null,
                        existingAssistant.getToolCalls(), existingAssistant.getId(),
                        existingAssistant.getPromptTokens(), existingAssistant.getCompletionTokens(),
                        existingAssistant.getCost());
                return;
            }

            ChatMessage existingUser = messageMapper.selectByTurnAndRole(turnId, ROLE_USER);
            if (existingUser == null) {
                appendMessage(session.getId(), turnId, ROLE_USER, turn.getUserText(),
                        null, null, null, null);
            }
            fillTitleIfNeeded(session, turn.getUserText());

            List<Message> messages = loadHistory(session.getId());
            AssistantMessage answer = agent.chat(messages);
            String answerText = answer.getText() == null ? "" : answer.getText();
            List<ChatTraceContext.Card> cards = ChatTraceContext.takeCards();
            String cardsJson = cards.isEmpty() ? null : JsonUtil.toJson(cards);
            ChatTraceContext.Context context = ChatTraceContext.get();
            ChatMessage saved = appendMessage(session.getId(), turnId, ROLE_ASSISTANT, answerText,
                    ChatTraceContext.toolCallsJson(),
                    context == null ? null : context.getPromptTokens(),
                    context == null ? null : context.getCompletionTokens(),
                    context == null ? null : context.getCost());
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

    private void streamTurn(SseEmitter emitter, ChatTurn turn) {
        long deadline = System.currentTimeMillis() + SSE_TIMEOUT_MS;
        try {
            Map<String, Object> begin = new HashMap<>();
            begin.put("sessionNo", turn.getSessionNo());
            begin.put("turnId", turn.getTurnNo());
            sendEvent(emitter, "begin", begin);

            while (System.currentTimeMillis() < deadline) {
                ChatTurn current = chatTurnService.getEntity(turn.getId());
                if (current == null) {
                    sendEvent(emitter, "error", Map.of("message", "对话轮次不存在"));
                    emitter.complete();
                    return;
                }
                if (ChatTurn.STATUS_DONE.equals(current.getStatus())) {
                    sendCompleted(emitter, current);
                    emitter.complete();
                    return;
                }
                if (ChatTurn.STATUS_FAILED.equals(current.getStatus())) {
                    sendEvent(emitter, "error",
                            Map.of("message", StrUtil.toStr(current.getError(), "对话执行失败，请稍后重试")));
                    emitter.complete();
                    return;
                }
                Thread.sleep(POLL_INTERVAL_MS);
            }
            sendEvent(emitter, "error", Map.of("message", "对话仍在处理中，请稍后刷新会话查看结果"));
            emitter.complete();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            emitter.complete();
        } catch (Exception e) {
            log.debug("SSE 订阅结束：turnId={}", turn.getId(), e);
            try {
                emitter.completeWithError(e);
            } catch (Exception ignored) {
                // 连接已关闭
            }
        }
    }

    private void sendCompleted(SseEmitter emitter, ChatTurn turn) throws java.io.IOException {
        String answer = turn.getAnswer() == null ? "" : turn.getAnswer();
        for (int i = 0; i < answer.length(); i += CHUNK_SIZE) {
            String chunk = answer.substring(i, Math.min(answer.length(), i + CHUNK_SIZE));
            sendEvent(emitter, "chunk", Map.of("text", chunk));
        }
        if (StrUtil.isNotBlank(turn.getCardsJson())) {
            List<ChatTraceContext.Card> cards = JsonUtil.toBean(turn.getCardsJson(),
                    new TypeReference<List<ChatTraceContext.Card>>() {
                    });
            for (ChatTraceContext.Card card : cards) {
                Map<String, Object> cardEvent = new HashMap<>();
                cardEvent.put("type", card.getType());
                cardEvent.put("data", card.getData());
                sendEvent(emitter, "card", cardEvent);
            }
        }
        Map<String, Object> done = new HashMap<>();
        done.put("sessionNo", turn.getSessionNo());
        done.put("turnId", turn.getTurnNo());
        done.put("messageId", turn.getAssistantMessageId());
        done.put("promptTokens", turn.getPromptTokens());
        done.put("completionTokens", turn.getCompletionTokens());
        done.put("cost", turn.getCost());
        sendEvent(emitter, "done", done);
    }

    private void checkUserRateLimit(Long userId) {
        RRateLimiter limiter = redissonClient.getRateLimiter("tickmate:chat:user:" + userId);
        int permits = Math.max(1, aiProperties.getChat().getMaxTurnsPerMinutePerUser());
        limiter.trySetRate(RateType.OVERALL, permits, Duration.ofMinutes(1));
        if (!limiter.tryAcquire()) {
            throw new ServiceException("发送过于频繁，请稍后再试");
        }
    }

    private ChatSession resolveSession(String sessionNo, Long userId) {
        if (StrUtil.isBlank(sessionNo)) {
            ChatSession session = new ChatSession();
            session.setSessionNo(SESSION_NO_PREFIX + IdWorker.getIdStr());
            session.setUserId(userId);
            session.setStatus(1);
            session.setNextSeq(0L);
            sessionMapper.insert(session);
            return session;
        }
        return requireOwnedSession(sessionNo);
    }

    private ChatSession requireOwnedSession(String sessionNo) {
        ChatSession session = sessionMapper.selectOne(Wrappers.<ChatSession>lambdaQuery()
                .eq(ChatSession::getSessionNo, sessionNo));
        if (session == null) {
            throw new ServiceException("会话不存在：" + sessionNo);
        }
        Long userId = AuthUtil.getUserId();
        if (!session.getUserId().equals(userId)) {
            throw new ServiceException("无权访问该会话");
        }
        return session;
    }

    private ChatMessage appendMessage(Long sessionId, Long turnId, String role, String content,
                                      String toolCallsJson, Integer promptTokens,
                                      Integer completionTokens, BigDecimal cost) {
        ChatMessage message = new ChatMessage();
        message.setSessionId(sessionId);
        message.setTurnId(turnId);
        message.setRole(role);
        message.setContent(content);
        message.setToolCalls(toolCallsJson);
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

    private void sendEvent(SseEmitter emitter, String event, Object data) throws java.io.IOException {
        emitter.send(SseEmitter.event().name(event).data(JsonUtil.toJson(data)));
    }
}
