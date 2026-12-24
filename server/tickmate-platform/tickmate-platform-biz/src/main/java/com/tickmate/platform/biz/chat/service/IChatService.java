package com.tickmate.platform.biz.chat.service;

import com.tickmate.platform.api.chat.dto.ChatMessageVO;
import com.tickmate.platform.api.chat.dto.ChatSendDTO;
import com.tickmate.platform.api.chat.dto.ChatTurnVO;
import com.tickmate.platform.api.chat.entity.ChatSession;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.util.List;

/**
 * 对话会话服务
 *
 * <p>通俗说明：负责会话的创建/恢复、消息落库、历史窗口组装与 SSE 推送，
 * Agent 调用只是其中一步；token/成本/工具轨迹由 trace 上下文随消息落库。</p>
 *
 * @author hguanchao
 */
public interface IChatService {

    /**
     * 发送消息并开启 SSE 推送
     *
     * <p>事件协议（data 均为 JSON）：
     * begin={sessionNo} → chunk={text}×n → done={messageId,tokens,cost}；失败 error={message}。</p>
     *
     * @param dto 消息入参（sessionNo 空则新建会话）
     * @return SSE 发射器
     */
    SseEmitter stream(ChatSendDTO dto);

    /**
     * 当前用户的会话列表（按最近更新倒序）
     *
     * @return 会话列表
     */
    List<ChatSession> listSessions();

    /**
     * 会话历史消息（时间正序）
     *
     * @param sessionNo 会话编号
     * @return 消息列表
     */
    List<ChatMessageVO> listMessages(String sessionNo);

    /**
     * 查询轮次状态，用于 SSE 断线后恢复。
     */
    ChatTurnVO getTurn(String turnNo);

    /**
     * 由持久化任务 Worker 执行一轮对话。
     */
    void executeTurn(Long turnId);
}
