package com.tickmate.platform.api.ticket.dto;

import lombok.Data;

import java.io.Serializable;
import java.util.List;

/**
 * 订单确认入参（前端确认按钮直调 REST，不经模型——ADR-004 HITL）
 *
 * @author hguanchao
 */
@Data
public class OrderConfirmDTO implements Serializable {

    /** 预览单编号 */
    private String previewId;

    /** 幂等键（重复提交返回同一订单） */
    private String idempotentKey;

    /** 实名游客信息（数量须与预览卡 requiredVisitorCount 一致） */
    private List<VisitorInfo> visitors;

    /** 模拟支付方式（如 MOCK_WECHAT/MOCK_ALIPAY），可空 */
    private String payType;
}
