package com.tickmate.platform.api.ticket.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.tickmate.common.jdbc.base.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 评测结果表实体（需求文档 8.11，M4）：一轮跑次内逐题的判分明细
 *
 * @author hguanchao
 */
@Data
@TableName(value = "ts_eval_result")
@EqualsAndHashCode(callSuper = true)
public class EvalResult extends BaseEntity implements Serializable {

    /** 数据id */
    @TableId
    private Long id;

    /** 租户编码（插入时自动填充） */
    @TableField(fill = FieldFill.INSERT)
    private String tenantId;

    /** 跑次id（ts_eval_run.id） */
    private Long runId;

    /** 评测题id（ts_eval_case.id） */
    private Long caseId;

    /** 评测分类 POLICY/PRICE/COMBO/ORDER/REFUND */
    private String category;

    /** 评测问题 */
    private String question;

    /** 期望答案要点 */
    private String expectedAnswer;

    /** 实际回答全文 */
    private String actualAnswer;

    /** 是否通过 0=否 1=是 */
    private Integer pass;

    /** 期望引用来源 */
    private String sourceUrl;

    /** 引用是否命中 0=否 1=是 */
    private Integer sourceHit;

    /** 实际返回的引用 JSON 数组 */
    private String hitUrls;

    /** 工具调用轨迹 JSON */
    private String toolCalls;

    /** 提示 tokens */
    private Integer promptTokens;

    /** 补全 tokens */
    private Integer completionTokens;

    /** 成本（元） */
    private BigDecimal cost;

    /** 耗时毫秒 */
    private Long durationMs;
}
