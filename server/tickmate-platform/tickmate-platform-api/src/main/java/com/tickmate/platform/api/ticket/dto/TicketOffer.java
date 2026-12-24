package com.tickmate.platform.api.ticket.dto;

import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 票种报价：查询工具返回的单个可售票种（含当日价与余票）
 *
 * @author hguanchao
 */
@Data
public class TicketOffer implements Serializable {

    /** 票种id */
    private Long ticketTypeId;

    /** 票种名称 */
    private String ticketName;

    /** 票种类型 SINGLE=单票 COMBO=联票套票 */
    private String ticketKind;

    /** 当日价（按场次 holiday_flag 取平日价或节假日价） */
    private BigDecimal price;

    /** 平日价 */
    private BigDecimal priceNormal;

    /** 节假日价 */
    private BigDecimal priceHoliday;

    /** 剩余库存（无场次信息时为空） */
    private Integer remainQty;

    /** 场次时段 */
    private String timeSlot;

    /** 适用条件描述（身高/年龄/证件） */
    private String applyRule;

    /** 是否适用当前游客构成（条件不满足时不返回该票种） */
    private Boolean applicable;

    /** 退改类型 NO_REFUND/FREE_REFUND/FEE_REFUND */
    private String refundType;

    /** 有效期类型 SAME_DAY/AFTER_DAYS/FIXED_PERIOD */
    private String validType;

    /** 每单限购数量 */
    private Integer perOrderLimit;

    /** 是否需实名预约 */
    private Boolean reservationRequired;

    /** 提前放票天数 */
    private Integer bookingLeadDays;

    /** 可预售天数 */
    private Integer preSaleDays;
}
