package com.tickmate.platform.api.chat.dto;

import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.Date;

/**
 * 对话消息展示对象
 *
 * <p>通俗说明：会话历史恢复接口返回的消息结构；ASSISTANT 消息的 token/成本字段
 * 主要服务于成本报表与调试，前端可选择性展示。</p>
 *
 * @author hguanchao
 */
@Data
public class ChatMessageVO implements Serializable {

    /**
     * 消息id
     */
    private Long id;

    /**
     * 角色 USER/ASSISTANT/TOOL
     */
    private String role;

    /**
     * 消息内容
     */
    private String content;

    /**
     * 工具调用记录 JSON（ASSISTANT 消息）
     */
    private String toolCalls;

    /**
     * 提示 tokens
     */
    private Integer promptTokens;

    /**
     * 补全 tokens
     */
    private Integer completionTokens;

    /**
     * 成本（元）
     */
    private BigDecimal cost;

    /**
     * 发送时间
     */
    private Date createTime;
}
