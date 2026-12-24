package com.tickmate.platform.api.ticket.dto;

import lombok.Data;

import java.io.Serializable;

/**
 * 预览/下单的票种组合项：票种 × 数量
 *
 * @author hguanchao
 */
@Data
public class TicketComboInput implements Serializable {

    /** 票种id */
    private Long ticketTypeId;

    /** 购买数量 */
    private Integer quantity;
}
