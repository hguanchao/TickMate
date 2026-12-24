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
import java.math.BigDecimal;
import java.util.Date;

/**
 * 订单预览单表实体（需求文档 8.10：HITL 三段式的中间态）
 *
 * @author hguanchao
 */
@Data
@TableName(value = "ts_order_preview")
@EqualsAndHashCode(callSuper = true)
public class OrderPreview extends BaseEntity implements Serializable {

    /** 状态：有效（可确认下单） */
    public static final String STATUS_VALID = DomainStates.OrderPreview.VALID;

    /** 状态：已确认（已生成订单） */
    public static final String STATUS_CONFIRMED = DomainStates.OrderPreview.CONFIRMED;

    /** 状态：已过期（超过 15 分钟未确认或订单已取消） */
    public static final String STATUS_EXPIRED = DomainStates.OrderPreview.EXPIRED;

    /** 数据id */
    @TableId
    private Long id;

    /** 租户编码（插入时自动填充） */
    @TableField(fill = FieldFill.INSERT)
    private String tenantId;

    /** 预览单编号（唯一） */
    private String previewId;

    /** 预览用户id（确认时校验归属） */
    private Long userId;

    /** 计价快照 JSON（票种组合与金额明细，confirm 时服务端重算比对） */
    private String payload;

    /** 预览总额 */
    private BigDecimal totalAmount;

    /** 幂等键（预先生成，确认时透传） */
    private String idempotentKey;

    /** 过期时间（默认 15 分钟） */
    private Date expireTime;

    /** 状态 VALID/CONFIRMED/EXPIRED */
    private String status;
}
