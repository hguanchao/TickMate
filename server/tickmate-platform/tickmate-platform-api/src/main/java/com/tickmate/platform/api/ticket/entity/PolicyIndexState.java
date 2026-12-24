package com.tickmate.platform.api.ticket.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 当前活动政策索引版本指针。
 */
@Data
@TableName("ts_policy_index_state")
public class PolicyIndexState implements Serializable {

    @TableId
    private Integer id;

    private Long activeVersionId;

    private LocalDateTime updateTime;
}
