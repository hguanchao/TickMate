package com.tickmate.platform.api.ticket.dto;

import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Date;

/**
 * 放票订阅 VO（订阅列表展示：订阅条件 + 景区名 + 当前放票状态）
 *
 * @author hguanchao
 */
@Data
public class ReleaseSubscriptionVO implements Serializable {

    /** 订阅id */
    private Long id;

    /** 景区id */
    private Long scenicId;

    /** 景区名称 */
    private String scenicName;

    /** 游玩日期 */
    private LocalDate visitDate;

    /** 场次时段（空=不限场次） */
    private String timeSlot;

    /** 提醒渠道 */
    private String channel;

    /** 状态 ACTIVE/TRIGGERED/CANCELLED */
    private String status;

    /** 最近检查时间 */
    private LocalDateTime lastCheckTime;

    /** 命中场次余票（TRIGGERED 时有值） */
    private Integer remainQty;

    /** 订阅时间 */
    private Date createTime;
}
