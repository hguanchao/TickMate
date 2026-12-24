package com.tickmate.platform.api.ticket.dto;

import com.tickmate.platform.api.ticket.entity.OrderVisitor;
import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Date;
import java.util.List;

/**
 * 订单 VO（证件号脱敏展示）
 *
 * @author hguanchao
 */
@Data
public class OrderVO implements Serializable {

    /** 订单号 */
    private String orderNo;

    /** 景区名称 */
    private String scenicName;

    /** 游玩日期 */
    private LocalDate visitDate;

    /** 场次时段 */
    private String timeSlot;

    /** 订单总额 */
    private BigDecimal totalAmount;

    /** 订单状态 PENDING_PAYMENT/PAID/USED/CANCELLED/REFUNDED/TIMEOUT */
    private String status;

    /** 下单渠道 */
    private String channel;

    /** 支付时间 */
    private Date payTime;

    /** 下单时间 */
    private Date createTime;

    /** 票种明细 */
    private List<PreviewItem> items;

    /** 实名游客（证件号脱敏） */
    private List<String> visitors;

    /**
     * 订单票种明细项（确认单快照回显）
     */
    @Data
    public static class PreviewItem implements Serializable {

        /** 票种id */
        private Long ticketTypeId;

        /** 票种名称 */
        private String ticketName;

        /** 单价（快照） */
        private BigDecimal unitPrice;

        /** 数量 */
        private Integer quantity;

        /** 小计 */
        private BigDecimal subtotal;
    }

    /**
     * 由实名实体构造脱敏展示串
     *
     * @param visitor 游客实体
     * @return 姓名 + 脱敏证件号
     */
    public static String visitorDisplay(OrderVisitor visitor) {
        return visitor.getName() + "（" + OrderVisitor.maskIdCard(visitor.getIdCardNo()) + "）";
    }
}
