package com.tickmate.platform.api.ticket.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.tickmate.common.jdbc.base.BaseEntity;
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

    public static final String STATUS_PENDING = "PENDING";
    public static final String STATUS_RUNNING = "RUNNING";
    public static final String STATUS_DONE = "DONE";
    public static final String STATUS_DEAD = "DEAD";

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
