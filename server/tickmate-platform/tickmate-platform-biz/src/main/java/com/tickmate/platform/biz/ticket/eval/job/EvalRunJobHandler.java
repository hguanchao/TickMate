package com.tickmate.platform.biz.ticket.eval.job;

import com.tickmate.platform.api.ticket.entity.JobRecord;
import com.tickmate.platform.biz.ticket.eval.application.EvalRunExecutor;
import com.tickmate.platform.biz.ticket.job.JobHandler;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * 评测任务处理器：把队列任务适配到评测执行用例。
 */
@Component
@RequiredArgsConstructor
public class EvalRunJobHandler implements JobHandler {

    private final EvalRunExecutor evalRunExecutor;

    @Override
    public String jobType() {
        return EvalJobTypes.EVAL_RUN;
    }

    @Override
    public void handle(JobRecord job) {
        if (job.getPayload() == null) {
            throw new IllegalArgumentException("评测任务缺少跑次id");
        }
        evalRunExecutor.execute(Long.parseLong(job.getPayload().trim()));
    }
}
