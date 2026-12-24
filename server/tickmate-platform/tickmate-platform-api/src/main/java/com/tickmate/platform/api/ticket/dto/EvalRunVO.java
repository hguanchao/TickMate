package com.tickmate.platform.api.ticket.dto;

import com.tickmate.platform.api.ticket.entity.EvalResult;
import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.Date;
import java.util.List;

/**
 * 评测跑次 VO（报告页展示：汇总指标 + 逐题明细）
 *
 * @author hguanchao
 */
@Data
public class EvalRunVO implements Serializable {

    /** 跑次编号 */
    private String runNo;

    /** 评测题数 */
    private Integer total;

    /** 通过题数 */
    private Integer passed;

    /** 答案准确率 % */
    private BigDecimal answerRate;

    /** 期望引用的题数 */
    private Integer citationTotal;

    /** 引用命中题数 */
    private Integer citationHit;

    /** 引用命中率 % */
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

    /** 开始时间 */
    private Date createTime;

    /** 逐题明细（详情接口返回，列表接口不返回） */
    private List<EvalResult> results;
}
