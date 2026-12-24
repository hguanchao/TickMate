package com.tickmate.platform.api.ticket.dto;

import lombok.Data;

import java.io.Serializable;
import java.util.List;

/**
 * 订单预览入参（preview_order 工具 / REST 共用）
 *
 * @author hguanchao
 */
@Data
public class OrderPreviewDTO implements Serializable {

    /** 景区id */
    private Long scenicId;

    /** 游玩日期 yyyy-MM-dd */
    private String visitDate;

    /** 场次时段（上午/下午/全天/09:00-12:00），可空表示任选可售场次 */
    private String timeSlot;

    /** 票种组合（票种 × 数量） */
    private List<TicketComboInput> ticketCombos;
}
