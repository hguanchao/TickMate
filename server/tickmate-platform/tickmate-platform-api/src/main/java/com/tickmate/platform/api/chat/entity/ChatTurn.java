package com.tickmate.platform.api.chat.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.tickmate.common.jdbc.base.BaseEntity;
import com.tickmate.platform.api.ticket.constant.DomainStates;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 对话轮次持久化记录。
 */
@Data
@TableName("ts_chat_turn")
@EqualsAndHashCode(callSuper = true)
public class ChatTurn extends BaseEntity implements Serializable {

    public static final String STATUS_QUEUED = DomainStates.ChatTurn.QUEUED;
    public static final String STATUS_RUNNING = DomainStates.ChatTurn.RUNNING;
    public static final String STATUS_DONE = DomainStates.ChatTurn.DONE;
    public static final String STATUS_FAILED = DomainStates.ChatTurn.FAILED;

    @TableId
    private Long id;

    @TableField(fill = FieldFill.INSERT)
    private String tenantId;

    private String turnNo;

    private Long sessionId;

    private String sessionNo;

    private Long userId;

    private Long seq;

    private String userText;

    private String status;

    private String answer;

    private String cardsJson;

    private String toolCalls;

    private Long assistantMessageId;

    private Integer promptTokens;

    private Integer completionTokens;

    private BigDecimal cost;

    private String error;

    private LocalDateTime finishedAt;
}
