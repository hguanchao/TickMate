package com.tickmate.platform.biz.ticket.job;

import com.tickmate.platform.api.ticket.entity.JobRecord;
import com.tickmate.platform.biz.ticket.eval.service.impl.EvalRunServiceImpl;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * 评测任务处理器。节点崩溃后由任务租约重放，跑次结果会先清理再重算。
 */
@Component
@RequiredArgsConstructor
public class EvalRunJobHandler implements JobHandler {

    private final EvalRunServiceImpl evalRunService;

    @Override
    public String jobType() {
        return JobTypes.EVAL_RUN;
    }

    @Override
    public void handle(JobRecord job) {
        if (job.getPayload() == null) {
            throw new IllegalArgumentException("评测任务缺少跑次id");
        }
        evalRunService.executeRunForJob(Long.parseLong(job.getPayload().trim()));
    }
}
