package com.tickmate.platform.api.ticket.dto;

import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 退改结果 VO（金额全部来自规则引擎，LLM 只转述——ADR-005）
 *
 * @author hguanchao
 */
@Data
public class RefundResultVO implements Serializable {

    /** 订单号 */
    private String orderNo;

    /** 动作 CANCEL=取消未支付订单 REFUND=退已支付订单 */
    private String action;

    /** 执行后订单状态 */
    private String orderStatus;

    /** 原价合计 */
    private BigDecimal originAmount;

    /** 手续费合计 */
    private BigDecimal feeAmount;

    /** 实退金额 */
    private BigDecimal refundAmount;

    /** 退改规则说明（逐明细档位描述） */
    private String ruleDesc;
}
