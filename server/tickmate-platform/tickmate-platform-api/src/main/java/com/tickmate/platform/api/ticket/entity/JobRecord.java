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
 * 持久化任务记录，由多实例 Worker 通过数据库租约竞争领取。
 */
@Data
@TableName("ts_job")
@EqualsAndHashCode(callSuper = true)
public class JobRecord extends BaseEntity implements Serializable {

    public static final String STATUS_PENDING = DomainStates.Job.PENDING;
    public static final String STATUS_RUNNING = DomainStates.Job.RUNNING;
    public static final String STATUS_DONE = DomainStates.Job.DONE;
    public static final String STATUS_DEAD = DomainStates.Job.DEAD;

    @TableId
    private Long id;

    @TableField(fill = FieldFill.INSERT)
    private String tenantId;

    private String jobType;

    private String payload;

    private String dedupKey;

    private String status;

    private LocalDateTime availableAt;

    private LocalDateTime leaseUntil;

    private String leaseOwner;

    private Integer attempts;

    private Integer maxAttempts;

    private String lastError;

    private LocalDateTime finishedAt;
}
