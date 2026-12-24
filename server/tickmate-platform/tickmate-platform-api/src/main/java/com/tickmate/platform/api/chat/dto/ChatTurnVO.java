package com.tickmate.platform.api.chat.dto;

import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 对话轮次状态与结果。
 */
@Data
public class ChatTurnVO implements Serializable {

    private String turnId;

    private String sessionNo;

    private Long seq;

    private String status;

    private String answer;

    private String cardsJson;

    private Long assistantMessageId;

    private Integer promptTokens;

    private Integer completionTokens;

    private BigDecimal cost;

    private String error;

    private LocalDateTime finishedAt;
}
