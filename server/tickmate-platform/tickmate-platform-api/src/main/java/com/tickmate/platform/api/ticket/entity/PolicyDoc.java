package com.tickmate.platform.api.ticket.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.tickmate.common.jdbc.base.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serializable;
import java.time.LocalDate;

/**
 * 政策文档表实体（M1 结构化查询，M2 升级 RAG 向量检索）
 *
 * @author hguanchao
 */
@Data
@TableName(value = "ts_policy_doc")
@EqualsAndHashCode(callSuper = true)
public class PolicyDoc extends BaseEntity implements Serializable {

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
     * 景区id
     */
    private Long scenicId;

    /**
     * 文档类型 TICKET=票务 RESERVATION=预约 REFUND=退改 NOTICE=公告 FAQ=常见问题
     */
    private String docType;

    /**
     * 文档标题
     */
    private String title;

    /**
     * 文档正文
     */
    private String content;

    /**
     * 来源链接（RAG 引用）
     */
    private String sourceUrl;

    /**
     * 生效日期
     */
    private LocalDate effectiveDate;

    /**
     * 失效日期（空=长期有效）
     */
    private LocalDate expireDate;

    /**
     * 版本号
     */
    private Integer version;

    /**
     * 状态 0=草稿 1=已发布
     */
    private Integer status;
}
