package com.tickmate.platform.api.ticket.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.tickmate.common.jdbc.base.BaseEntity;
import com.tickmate.platform.api.ticket.constant.DomainStates;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 订单库存预占流水。
 */
@Data
@TableName("ts_stock_reservation")
@EqualsAndHashCode(callSuper = true)
public class StockReservation extends BaseEntity implements Serializable {

    public static final String STATUS_HELD = DomainStates.Reservation.HELD;
    public static final String STATUS_CONFIRMED = DomainStates.Reservation.CONFIRMED;
    public static final String STATUS_RELEASED = DomainStates.Reservation.RELEASED;

    @TableId
    private Long id;

    @TableField(fill = FieldFill.INSERT)
    private String tenantId;

    private Long orderId;

    private Long orderItemId;

    private Long sessionId;

    private Long ticketTypeId;

    private Integer quantity;

    private String status;

    private LocalDateTime releasedAt;
}
