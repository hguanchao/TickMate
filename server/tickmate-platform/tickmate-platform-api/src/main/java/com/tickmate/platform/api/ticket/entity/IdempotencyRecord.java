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
 * 数据库接口幂等记录。
 */
@Data
@TableName("ts_idempotency_request")
@EqualsAndHashCode(callSuper = true)
public class IdempotencyRecord extends BaseEntity implements Serializable {

    public static final String STATUS_PROCESSING = DomainStates.Idempotency.PROCESSING;
    public static final String STATUS_DONE = DomainStates.Idempotency.DONE;

    @TableId
    private Long id;

    @TableField(fill = FieldFill.INSERT)
    private String tenantId;

    private Long userId;

    private String scope;

    private String idempotencyKey;

    private String requestHash;

    private String status;

    private Long resourceId;

    private String responseBody;

    private LocalDateTime expiresAt;
}
