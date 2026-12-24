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
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 放票订阅表实体（需求文档 8.8，M4）
 *
 * <p>通俗说明：用户订阅"某景区某日期某场次"，定时任务每分钟扫描，
 * 场次放票时间已到且有余票时置 TRIGGERED（已提醒）——只提醒不代抢（第 15 章合规边界）。</p>
 *
 * @author hguanchao
 */
@Data
@TableName(value = "ts_release_subscription")
@EqualsAndHashCode(callSuper = true)
public class ReleaseSubscription extends BaseEntity implements Serializable {

    /** 渠道：站内推送（订阅列表轮询展示） */
    public static final String CHANNEL_SSE_PUSH = DomainStates.Subscription.CHANNEL_SSE_PUSH;

    /** 渠道：Webhook（模拟回调） */
    public static final String CHANNEL_WEBHOOK = DomainStates.Subscription.CHANNEL_WEBHOOK;

    /** 状态：生效中 */
    public static final String STATUS_ACTIVE = DomainStates.Subscription.ACTIVE;

    /** 状态：已提醒（放票命中） */
    public static final String STATUS_TRIGGERED = DomainStates.Subscription.TRIGGERED;

    /** 状态：已取消 */
    public static final String STATUS_CANCELLED = DomainStates.Subscription.CANCELLED;

    /** 数据id */
    @TableId
    private Long id;

    /** 租户编码（插入时自动填充） */
    @TableField(fill = FieldFill.INSERT)
    private String tenantId;

    /** 订阅用户id */
    private Long userId;

    /** 景区id */
    private Long scenicId;

    /** 游玩日期 */
    private LocalDate visitDate;

    /** 场次时段（空=不限场次） */
    private String timeSlot;

    /** 提醒渠道 SSE_PUSH/WEBHOOK */
    private String channel;

    /** 状态 ACTIVE=生效中 TRIGGERED=已提醒 CANCELLED=已取消 */
    private String status;

    /** 生效订阅唯一键；取消或触发后清空，允许重新订阅 */
    private String activeKey;

    /** 最近检查时间 */
    private LocalDateTime lastCheckTime;
}
