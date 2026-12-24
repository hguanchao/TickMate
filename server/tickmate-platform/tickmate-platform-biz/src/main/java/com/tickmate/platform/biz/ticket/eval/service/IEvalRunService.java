package com.tickmate.platform.biz.ticket.eval.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.tickmate.platform.api.ticket.dto.EvalRunVO;
import com.tickmate.platform.api.ticket.entity.EvalRun;

/**
 * 评测跑次服务（M4：50 题评测集回归，产出准确率/引用命中率/成本报告）
 *
 * <p>通俗说明：一键跑评测——后台虚拟线程逐题调 Agent、按"期望答案要点全命中 + 期望引用命中"
 * 判分，逐题落 ts_eval_result，跑完汇总 ts_eval_run；前端轮询跑次列表刷新报告。</p>
 *
 * @author hguanchao
 */
public interface IEvalRunService {

    /**
     * 启动一轮评测（异步执行，立即返回跑次；同租户已有 RUNNING 跑次时拒绝）
     *
     * @return 刚创建的跑次 VO（RUNNING）
     */
    EvalRunVO startRun();

    /**
     * 跑次分页（按创建时间倒序）
     *
     * @param page 页码
     * @param size 页大小
     * @return 分页
     */
    IPage<EvalRunVO> pageRuns(int page, int size);

    /**
     * 跑次详情（含逐题结果）
     *
     * @param runNo 跑次编号
     * @return 跑次 VO
     */
    EvalRunVO detail(String runNo);

    /**
     * 跑次报告导出（Markdown 文本）
     *
     * @param runNo 跑次编号
     * @return Markdown 文本
     */
    String exportMarkdown(String runNo);
}
