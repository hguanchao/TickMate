package com.tickmate.platform.api.chat.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.tickmate.common.jdbc.base.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serializable;

/**
 * 对话消息表实体
 *
 * <p>ASSISTANT 消息附带本次调用的 token 用量与成本（模型拦截器采集），会话维度
 * 成本报表由本表聚合，不单设 trace 表。</p>
 *
 * @author hguanchao
 */
@Data
@TableName(value = "ts_chat_message")
@EqualsAndHashCode(callSuper = true)
public class ChatMessage extends BaseEntity implements Serializable {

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
     * 会话id
     */
    private Long sessionId;

    /**
     * 所属对话轮次id，用于任务重放时消息幂等
     */
    private Long turnId;

    /**
     * 角色 USER=用户 ASSISTANT=助手 TOOL=工具
     */
    private String role;

    /**
     * 消息内容
     */
    private String content;

    /**
     * 工具调用记录（JSON 数组：toolName/arguments/success/durationMs/error）
     */
    private String toolCalls;

    /**
     * 提示 tokens
     */
    private Integer promptTokens;

    /**
     * 补全 tokens
     */
    private Integer completionTokens;

    /**
     * 本次调用成本（元）
     */
    private java.math.BigDecimal cost;
}
