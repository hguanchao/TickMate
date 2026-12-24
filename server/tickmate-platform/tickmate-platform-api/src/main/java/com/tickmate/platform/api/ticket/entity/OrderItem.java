package com.tickmate.platform.api.ticket.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.tickmate.common.jdbc.base.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 订单明细表实体（需求文档 8.4：票种 × 数量 × 单价）
 *
 * @author hguanchao
 */
@Data
@TableName(value = "ts_order_item")
@EqualsAndHashCode(callSuper = true)
public class OrderItem extends BaseEntity implements Serializable {

    /** 数据id */
    @TableId
    private Long id;

    /** 租户编码（插入时自动填充） */
    @TableField(fill = FieldFill.INSERT)
    private String tenantId;

    /** 订单id */
    private Long orderId;

    /** 票种id */
    private Long ticketTypeId;

    /** 票种名称（冗余） */
    private String ticketName;

    /** 成交单价 */
    private BigDecimal unitPrice;

    /** 购买数量 */
    private Integer quantity;

    /** 小计金额 */
    private BigDecimal subtotal;
}
