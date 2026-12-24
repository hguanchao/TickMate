package com.tickmate.platform.api.ticket.dto;

import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.List;

/**
 * 政策问答结果：M1 为结构化关键词匹配，M2 升级 RAG 后结构不变
 *
 * @author hguanchao
 */
@Data
public class PolicyResult implements Serializable {

    /** 景区id */
    private Long scenicId;

    /** 景区名称 */
    private String scenicName;

    /** 用户问题（原样回传，便于调试与评测） */
    private String question;

    /** 命中数量（0 表示知识库未收录该问题） */
    private Integer matchedCount;

    /** 是否命中（false 时上层应明确回答"未收录"） */
    private Boolean matched;

    /** 引用片段列表（答案必须引用，无引用不得回答政策类问题） */
    private List<PolicyChunk> chunks;
}
