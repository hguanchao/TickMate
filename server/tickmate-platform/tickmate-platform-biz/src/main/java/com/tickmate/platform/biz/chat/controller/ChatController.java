package com.tickmate.platform.biz.chat.controller;

import com.tickmate.common.core.http.R;
import com.tickmate.platform.api.chat.dto.ChatMessageVO;
import com.tickmate.platform.api.chat.dto.ChatSendDTO;
import com.tickmate.platform.api.chat.dto.ChatTurnVO;
import com.tickmate.platform.api.chat.dto.ChatSessionVO;
import com.tickmate.platform.biz.chat.service.IChatService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.AllArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.util.List;

/**
 * 对话接口控制器：SSE 对话流、会话列表与历史消息
 *
 * <p>通俗说明：前端对话购票台的 HTTP 入口。/chat/stream 建立 SSE 长连接后，
 * 依次收到 begin（会话编号）、chunk（回答分块）、done（本轮用量）事件；
 * 会话列表与历史消息用于页面刷新后恢复对话。</p>
 *
 * <p>在系统里的角色：只做参数校验与统一响应，业务全部委托 IChatService；
 * 当前用户从登录态取（AuthUtil），会话与消息均绑定用户隔离。</p>
 *
 * @author hguanchao
 */
@RestController
@AllArgsConstructor
@RequestMapping("/chat")
@Tag(name = "对话购票", description = "对话流式接口与会话历史API")
public class ChatController {

    /** 会话服务 */
    private final IChatService chatService;

    /**
     * 发送消息（SSE 流式响应）
     *
     * <p>事件协议：begin={sessionNo} → chunk={text}×n → done={messageId,promptTokens,
     * completionTokens,cost}；失败 error={message}。data 均为 JSON 字符串。</p>
     *
     * @param body 消息入参
     * @return SSE 发射器
     */
    @PostMapping(value = "/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    @Operation(summary = "发送对话消息", description = "SSE 流式返回：begin→chunk×n→done；首次对话可不带 sessionNo")
    public SseEmitter stream(@RequestBody @Valid ChatSendDTO body) {
        return chatService.stream(body);
    }

    /**
     * 当前用户会话列表
     *
     * @return 会话列表
     */
    @GetMapping("/sessions")
    @Operation(summary = "会话列表", description = "当前登录用户的会话，按最近更新倒序")
    public R<List<ChatSessionVO>> sessions() {
        return R.data(chatService.listSessions());
    }

    /**
     * 会话历史消息
     *
     * @param sessionNo 会话编号
     * @return 消息列表（时间正序）
     */
    @GetMapping("/sessions/{sessionNo}/messages")
    @Operation(summary = "会话历史消息", description = "恢复会话展示用，时间正序")
    public R<List<ChatMessageVO>> messages(@PathVariable("sessionNo") String sessionNo) {
        return R.data(chatService.listMessages(sessionNo));
    }

    /**
     * 查询轮次结果，用于 SSE 断线后的状态恢复。
     */
    @GetMapping("/turns/{turnNo}")
    @Operation(summary = "查询对话轮次", description = "按 turnId 查询排队、执行或完成状态")
    public R<ChatTurnVO> turn(@PathVariable("turnNo") String turnNo) {
        return R.data(chatService.getTurn(turnNo));
    }
}
