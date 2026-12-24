package com.tickmate.platform.api.ticket.dto;

import lombok.Data;

import java.io.Serializable;

/**
 * 政策文档新增/更新入参（US-09：上传/更新政策文档并发布新版本，M4）
 *
 * @author hguanchao
 */
@Data
public class PolicyDocUpsertDTO implements Serializable {

    /** 景区id */
    private Long scenicId;

    /** 文档类型 TICKET/RESERVATION/REFUND/NOTICE/FAQ */
    private String docType;

    /** 文档标题 */
    private String title;

    /** 文档正文（markdown，不含 frontmatter） */
    private String content;

    /** 来源链接（RAG 引用） */
    private String sourceUrl;

    /** 生效日期 yyyy-MM-dd，可空（默认当天） */
    private String effectiveDate;

    /** 失效日期 yyyy-MM-dd，可空（长期有效） */
    private String expireDate;
}
