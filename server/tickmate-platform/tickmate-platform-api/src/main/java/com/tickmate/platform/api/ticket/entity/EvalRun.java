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
import java.math.BigDecimal;

/**
 * 评测跑次表实体（需求文档 8.11，M4）
 *
 * @author hguanchao
 */
@Data
@TableName(value = "ts_eval_run")
@EqualsAndHashCode(callSuper = true)
public class EvalRun extends BaseEntity implements Serializable {

    /** 状态：执行中（防止并发双跑） */
    public static final String STATUS_RUNNING = DomainStates.EvalRun.RUNNING;

    /** 状态：完成 */
    public static final String STATUS_DONE = DomainStates.EvalRun.DONE;

    /** 状态：失败 */
    public static final String STATUS_FAILED = DomainStates.EvalRun.FAILED;

    /** 数据id */
    @TableId
    private Long id;

    /** 租户编码（插入时自动填充） */
    @TableField(fill = FieldFill.INSERT)
    private String tenantId;

    /** 跑次编号 EVAL-yyyyMMdd-HHmmss */
    private String runNo;

    /** 评测题数 */
    private Integer total;

    /** 通过题数 */
    private Integer passed;

    /** 答案准确率 %（passed/total） */
    private BigDecimal answerRate;

    /** 期望引用的题数（expected_source_url 非空） */
    private Integer citationTotal;

    /** 引用命中题数 */
    private Integer citationHit;

    /** 引用命中率 %（citation_hit/citation_total） */
    private BigDecimal citationRate;

    /** 提示 tokens 合计 */
    private Long promptTokens;

    /** 补全 tokens 合计 */
    private Long completionTokens;

    /** 成本合计（元） */
    private BigDecimal cost;

    /** 总耗时毫秒 */
    private Long durationMs;

    /** 评测所用对话模型 */
    private String model;

    /** 状态 RUNNING/DONE/FAILED */
    private String status;

    /** 失败原因 */
    private String error;
}
