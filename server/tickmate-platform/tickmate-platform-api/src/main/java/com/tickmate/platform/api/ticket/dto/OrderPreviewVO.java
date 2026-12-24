package com.tickmate.platform.api.ticket.dto;

import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.Date;
import java.util.List;

/**
 * 订单预览卡 VO（HITL 三段式第一段：前端渲染 + 确认按钮的数据来源）
 *
 * <p>字段由服务端生成（ADR-004：卡片字段不得由模型拼装），模型只转述。</p>
 *
 * @author hguanchao
 */
@Data
public class OrderPreviewVO implements Serializable {

    /** 预览单编号 */
    private String previewId;

    /** 景区id */
    private Long scenicId;

    /** 景区名称 */
    private String scenicName;

    /** 游玩日期 yyyy-MM-dd */
    private String visitDate;

    /** 场次时段 */
    private String timeSlot;

    /** 票种明细 */
    private List<PreviewItem> items;

    /** 订单总额 */
    private BigDecimal totalAmount;

    /** 退改规则摘要（按票种档位拼装） */
    private String refundSummary;

    /** 所需实名游客数量（确认下单时需提供同等数量的 VisitorInfo） */
    private Integer requiredVisitorCount;

    /** 幂等键（确认接口透传） */
    private String idempotentKey;

    /** 预览单过期时间 */
    private Date expireTime;

    /**
     * 预览明细项
     */
    @Data
    public static class PreviewItem implements Serializable {

        /** 票种id */
        private Long ticketTypeId;

        /** 票种名称 */
        private String ticketName;

        /** 单价（当日档位价） */
        private BigDecimal unitPrice;

        /** 数量 */
        private Integer quantity;

        /** 小计 */
        private BigDecimal subtotal;
    }
}
