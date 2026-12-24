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
 * 政策向量索引构建版本。
 */
@Data
@TableName("ts_policy_index_version")
@EqualsAndHashCode(callSuper = true)
public class PolicyIndexVersion extends BaseEntity implements Serializable {

    public static final String STATUS_BUILDING = DomainStates.PolicyIndex.BUILDING;
    public static final String STATUS_READY = DomainStates.PolicyIndex.READY;
    public static final String STATUS_FAILED = DomainStates.PolicyIndex.FAILED;

    @TableId
    private Long id;

    @TableField(fill = FieldFill.INSERT)
    private String tenantId;

    private String versionKey;

    private String status;

    private Integer chunkCount;

    private String error;

    private LocalDateTime startedAt;

    private LocalDateTime finishedAt;
}
