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
import java.time.LocalDate;
import java.util.Date;

/**
 * 订单表实体（需求文档 8.4）
 *
 * @author hguanchao
 */
@Data
@TableName(value = "ts_order")
@EqualsAndHashCode(callSuper = true)
public class Order extends BaseEntity implements Serializable {

    /** 状态：待支付 */
    public static final String STATUS_PENDING_PAYMENT = DomainStates.Order.PENDING_PAYMENT;

    /** 状态：已支付 */
    public static final String STATUS_PAID = DomainStates.Order.PAID;

    /** 状态：已使用（入园核销） */
    public static final String STATUS_USED = DomainStates.Order.USED;

    /** 状态：已取消 */
    public static final String STATUS_CANCELLED = DomainStates.Order.CANCELLED;

    /** 状态：已退款 */
    public static final String STATUS_REFUNDED = DomainStates.Order.REFUNDED;

    /** 状态：支付超时（15 分钟未支付自动关闭） */
    public static final String STATUS_TIMEOUT = DomainStates.Order.TIMEOUT;

    /** 渠道：对话购票台 */
    public static final String CHANNEL_WEB_CHAT = DomainStates.Order.CHANNEL_WEB_CHAT;

    /** 渠道：MCP 外部智能体 */
    public static final String CHANNEL_MCP = DomainStates.Order.CHANNEL_MCP;

    /** 渠道：Matps 行程规划 */
    public static final String CHANNEL_MATPS = DomainStates.Order.CHANNEL_MATPS;

    /** 数据id */
    @TableId
    private Long id;

    /** 租户编码（插入时自动填充） */
    @TableField(fill = FieldFill.INSERT)
    private String tenantId;

    /** 订单号（TK+yyyyMMdd+序列） */
    private String orderNo;

    /** 下单用户id */
    private Long userId;

    /** 景区id（冗余） */
    private Long scenicId;

    /** 景区名称（冗余） */
    private String scenicName;

    /** 游玩日期 */
    private LocalDate visitDate;

    /** 场次时段 */
    private String timeSlot;

    /** 订单总额 */
    private BigDecimal totalAmount;

    /** 订单状态 PENDING_PAYMENT/PAID/USED/CANCELLED/REFUNDED/TIMEOUT */
    private String status;

    /** 下单渠道 WEB_CHAT/MCP/MATPS */
    private String channel;

    /** 模拟支付方式 */
    private String payType;

    /** 支付时间 */
    private Date payTime;

    /** 幂等键（同键重放返回原单） */
    private String idempotentKey;

    /** 来源预览单编号 */
    private String previewId;
}
