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
 * 退改规则表实体
 *
 * @author hguanchao
 */
@Data
@TableName(value = "ts_refund_rule")
@EqualsAndHashCode(callSuper = true)
public class RefundRule extends BaseEntity implements Serializable {

    /**
     * 已检票档位：days_before 取该值表示已检票不可退
     */
    public static final int CHECKED_IN = -1;

    /**
     * 数据id
     */
    @TableId
    private Long id;

    /**
     * 租户编码（插入时自动填充）
     */
    @TableField(fill = FieldFill.INSERT)
    private String tenantId;

    /**
     * 票种id
     */
    private Long ticketTypeId;

    /**
     * 提前天数下限（-1=已检票）
     */
    private Integer daysBefore;

    /**
     * 退款比例（0.00-1.00）
     */
    private BigDecimal refundRate;

    /**
     * 手续费说明
     */
    private String feeDesc;
}
