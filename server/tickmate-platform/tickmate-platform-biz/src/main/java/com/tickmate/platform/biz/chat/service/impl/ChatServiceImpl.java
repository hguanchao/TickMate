package com.tickmate.platform.biz.chat.service.impl;

import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.tickmate.common.core.exception.ServiceException;
import com.tickmate.common.core.utils.StrUtil;
import com.tickmate.common.security.model.AuthUser;
import com.tickmate.common.security.utils.AuthUtil;
import com.tickmate.platform.api.chat.dto.ChatMessageVO;
import com.tickmate.platform.api.chat.dto.ChatSendDTO;
import com.tickmate.platform.api.chat.dto.ChatTurnVO;
import com.tickmate.platform.api.chat.dto.ChatSessionVO;
import com.tickmate.platform.api.chat.entity.ChatMessage;
import com.tickmate.platform.api.chat.entity.ChatSession;
import com.tickmate.platform.api.chat.entity.ChatTurn;
import com.tickmate.platform.api.ticket.constant.DomainKeys;
import com.tickmate.platform.biz.chat.mapper.ChatMessageMapper;
import com.tickmate.platform.biz.chat.mapper.ChatSessionMapper;
import com.tickmate.platform.biz.chat.service.ChatSseStreamer;
import com.tickmate.platform.biz.chat.service.ChatTurnService;
import com.tickmate.platform.biz.chat.service.IChatService;
import com.tickmate.platform.biz.ticket.config.AiProperties;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import lombok.extern.slf4j.Slf4j;
import org.redisson.api.RRateLimiter;
import org.redisson.api.RateType;
import org.redisson.api.RedissonClient;
import org.springframework.stereotype.Service;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Semaphore;
import java.util.concurrent.TimeUnit;

/**
 * 对话接入服务：创建轮次、写入任务、返回 SSE，不直接执行 Agent。
 */
@Slf4j
@Service
public class ChatServiceImpl implements IChatService {

    private static final String SESSION_NO_PREFIX = "TM";

    private final ChatSessionMapper sessionMapper;
    private final ChatMessageMapper messageMapper;
    private final AiProperties aiProperties;
    private final RedissonClient redissonClient;
    private final ChatTurnService chatTurnService;
    private final ChatSseStreamer chatSseStreamer;

    private final ExecutorService streamExecutor = Executors.newVirtualThreadPerTaskExecutor();
    private Semaphore sseSlots;

    public ChatServiceImpl(ChatSessionMapper sessionMapper,
                           ChatMessageMapper messageMapper,
                           AiProperties aiProperties,
                           RedissonClient redissonClient,
                           ChatTurnService chatTurnService,
                           ChatSseStreamer chatSseStreamer) {
        this.sessionMapper = sessionMapper;
        this.messageMapper = messageMapper;
        this.aiProperties = aiProperties;
        this.redissonClient = redissonClient;
        this.chatTurnService = chatTurnService;
        this.chatSseStreamer = chatSseStreamer;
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
        acquireSseSlot();

        ChatTurn turn;
        try {
            ChatSession session = resolveSession(dto.getSessionNo(), authUser.getId());
            turn = chatTurnService.enqueue(session, dto.getMessage(), authUser);
        } catch (RuntimeException e) {
            sseSlots.release();
            throw e;
        }

        SseEmitter emitter = new SseEmitter(ChatSseStreamer.SSE_TIMEOUT_MS);
        try {
            streamExecutor.execute(() -> {
                try {
                    chatSseStreamer.stream(emitter, turn);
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
    public List<ChatSessionVO> listSessions() {
        Long userId = AuthUtil.getUserId();
        if (userId == null) {
            throw new ServiceException("请先登录后再对话");
        }
        return sessionMapper.selectList(Wrappers.<ChatSession>lambdaQuery()
                .eq(ChatSession::getUserId, userId)
                .orderByDesc(ChatSession::getUpdateTime))
                .stream()
                .map(this::toSessionVO)
                .toList();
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

    private void acquireSseSlot() {
        try {
            boolean acquired = sseSlots.tryAcquire(
                    Math.max(0, aiProperties.getChat().getSseAcquireWaitMs()), TimeUnit.MILLISECONDS);
            if (!acquired) {
                throw new ServiceException("当前对话连接较多，请稍后重试");
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new ServiceException("对话排队被中断，请稍后重试");
        }
    }

    private void checkUserRateLimit(Long userId) {
        RRateLimiter limiter = redissonClient.getRateLimiter(DomainKeys.CHAT_USER_RATE_LIMIT + userId);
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

    private ChatSessionVO toSessionVO(ChatSession session) {
        ChatSessionVO vo = new ChatSessionVO();
        vo.setId(session.getId());
        vo.setSessionNo(session.getSessionNo());
        vo.setTitle(session.getTitle());
        vo.setStatus(session.getStatus());
        vo.setCreateTime(session.getCreateTime());
        vo.setUpdateTime(session.getUpdateTime());
        return vo;
    }
}
