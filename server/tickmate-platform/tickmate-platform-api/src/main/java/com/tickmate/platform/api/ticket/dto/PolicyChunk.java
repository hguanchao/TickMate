package com.tickmate.platform.api.ticket.dto;

import lombok.Data;

import java.io.Serializable;

/**
 * 政策引用片段：政策问答的引用明细（M2 起 RAG 检索补 score）
 *
 * @author hguanchao
 */
@Data
public class PolicyChunk implements Serializable {

    /** 文档标题 */
    private String docTitle;

    /** 命中内容（条款原文或摘要） */
    private String content;

    /** 来源链接 */
    private String sourceUrl;

    /** 生效日期（yyyy-MM-dd） */
    private String effectiveDate;

    /** 政策版本号（如 v2026.1） */
    private String version;

    /** 相关度得分（M1 结构化匹配为命中权重，M2 起为向量相似度） */
    private Double score;
}
