package com.tickmate.platform.biz.chat.service;

import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.tickmate.common.core.exception.ServiceException;
import com.tickmate.common.security.model.AuthUser;
import com.tickmate.platform.api.chat.dto.ChatTurnVO;
import com.tickmate.platform.api.chat.entity.ChatSession;
import com.tickmate.platform.api.chat.entity.ChatTurn;
import com.tickmate.platform.api.ticket.constant.DomainKeys;
import com.tickmate.platform.biz.chat.mapper.ChatSessionMapper;
import com.tickmate.platform.biz.chat.mapper.ChatTurnMapper;
import com.tickmate.platform.biz.chat.job.ChatJobTypes;
import com.tickmate.platform.biz.ticket.job.JobService;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

/**
 * 对话轮次入队、串行领取和结果状态管理。
 */
@Service
@RequiredArgsConstructor
public class ChatTurnService {

    private static final int ERROR_MAX_LENGTH = 1000;

    private final ChatSessionMapper sessionMapper;
    private final ChatTurnMapper turnMapper;
    private final JobService jobService;

    @Transactional(rollbackFor = Exception.class)
    public ChatTurn enqueue(ChatSession session, String userText, AuthUser user) {
        Long seq = sessionMapper.nextSeq(session.getId());
        if (seq == null) {
            throw new ServiceException("会话不存在或已关闭");
        }
        long id = IdWorker.getId();
        ChatTurn turn = new ChatTurn();
        turn.setId(id);
        turn.setTenantId(user.getTenantId());
        turn.setTurnNo("CT" + id);
        turn.setSessionId(session.getId());
        turn.setSessionNo(session.getSessionNo());
        turn.setUserId(user.getId());
        turn.setSeq(seq);
        turn.setUserText(userText);
        turn.setStatus(ChatTurn.STATUS_QUEUED);
        turn.setCreateUser(user.getId());
        if (turnMapper.insert(turn) != 1) {
            throw new ServiceException("对话轮次创建失败");
        }
        jobService.enqueue(ChatJobTypes.CHAT_TURN, String.valueOf(id), DomainKeys.CHAT_TURN_JOB + id);
        return turn;
    }

    public ChatTurn getEntity(Long turnId) {
        return turnMapper.selectById(turnId);
    }

    public ChatTurnVO getVO(Long turnId) {
        ChatTurn turn = getEntity(turnId);
        if (turn == null) {
            throw new ServiceException("对话轮次不存在：" + turnId);
        }
        return toVO(turn);
    }

    public ChatTurnVO getVOByTurnNo(String turnNo) {
        ChatTurn turn = turnMapper.selectByTurnNo(turnNo);
        if (turn == null) {
            throw new ServiceException("对话轮次不存在：" + turnNo);
        }
        return toVO(turn);
    }

    public boolean isEarliestUnfinished(ChatTurn turn) {
        ChatTurn earliest = turnMapper.selectEarliestUnfinished(turn.getSessionId());
        return earliest != null && earliest.getId().equals(turn.getId());
    }

    public boolean claim(Long turnId) {
        try {
            return turnMapper.markRunning(turnId) == 1;
        } catch (DataIntegrityViolationException e) {
            return false;
        }
    }

    public void complete(Long turnId, String answer, String cardsJson, String toolCalls,
                         Long assistantMessageId, Integer promptTokens,
                         Integer completionTokens, BigDecimal cost) {
        if (turnMapper.markDone(turnId, answer, cardsJson, toolCalls, assistantMessageId,
                promptTokens, completionTokens, cost) != 1) {
            throw new ServiceException("对话轮次完成状态更新失败");
        }
    }

    public void fail(Long turnId, String reason) {
        String message = reason == null ? "对话执行失败" : reason;
        if (message.length() > ERROR_MAX_LENGTH) {
            message = message.substring(0, ERROR_MAX_LENGTH);
        }
        turnMapper.markFailed(turnId, message);
    }

    private ChatTurnVO toVO(ChatTurn turn) {
        ChatTurnVO vo = new ChatTurnVO();
        vo.setTurnId(turn.getTurnNo());
        vo.setSessionNo(turn.getSessionNo());
        vo.setSeq(turn.getSeq());
        vo.setStatus(turn.getStatus());
        vo.setAnswer(turn.getAnswer());
        vo.setCardsJson(turn.getCardsJson());
        vo.setAssistantMessageId(turn.getAssistantMessageId());
        vo.setPromptTokens(turn.getPromptTokens());
        vo.setCompletionTokens(turn.getCompletionTokens());
        vo.setCost(turn.getCost());
        vo.setError(turn.getError());
        vo.setFinishedAt(turn.getFinishedAt());
        return vo;
    }
}
