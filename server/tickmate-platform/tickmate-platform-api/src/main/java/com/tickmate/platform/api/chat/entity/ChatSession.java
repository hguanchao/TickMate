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
 * 对话会话表实体
 *
 * @author hguanchao
 */
@Data
@TableName(value = "ts_chat_session")
@EqualsAndHashCode(callSuper = true)
public class ChatSession extends BaseEntity implements Serializable {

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
     * 会话编号（前端持有，恢复会话用）
     */
    private String sessionNo;

    /**
     * 用户id
     */
    private Long userId;

    /**
     * 会话标题（默认取首条消息摘要）
     */
    private String title;

    /**
     * 状态 0=已关闭 1=活跃
     */
    private Integer status;

    /**
     * 会话内轮次序号，原子递增保证同会话消息顺序
     */
    private Long nextSeq;
}
