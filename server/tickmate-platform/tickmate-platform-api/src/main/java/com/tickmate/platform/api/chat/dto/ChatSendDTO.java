package com.tickmate.platform.api.chat.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

import java.io.Serializable;

/**
 * 发送对话消息入参
 *
 * <p>通俗说明：前端每轮带上 sessionNo 与消息文本；首次对话可不带 sessionNo，
 * 服务端新建会话并通过 SSE begin 事件回传编号。</p>
 *
 * @author hguanchao
 */
@Data
public class ChatSendDTO implements Serializable {

    /**
     * 会话编号（空则新建会话）
     */
    private String sessionNo;

    /**
     * 用户消息
     */
    @NotBlank(message = "消息内容不能为空")
    private String message;
}
