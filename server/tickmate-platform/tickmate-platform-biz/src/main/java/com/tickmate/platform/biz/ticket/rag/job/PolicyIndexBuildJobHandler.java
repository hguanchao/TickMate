package com.tickmate.platform.biz.ticket.rag.job;

import com.tickmate.platform.api.ticket.entity.JobRecord;
import com.tickmate.platform.api.ticket.entity.PolicyIndexVersion;
import com.tickmate.platform.biz.ticket.job.JobHandler;
import com.tickmate.platform.biz.ticket.rag.PolicyIndexBuilder;
import com.tickmate.platform.biz.ticket.rag.PolicyIndexService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * 政策索引构建任务处理器。
 */
@Component
@RequiredArgsConstructor
public class PolicyIndexBuildJobHandler implements JobHandler {

    private final PolicyIndexService indexService;
    private final PolicyIndexBuilder indexBuilder;

    @Override
    public String jobType() {
        return PolicyIndexJobTypes.BUILD;
    }

    @Override
    public void handle(JobRecord job) {
        PolicyIndexVersion version = job.getAttempts() != null && job.getAttempts() > 1
                ? indexService.createVersion()
                : indexService.prepareVersionForJob(job.getPayload());
        indexBuilder.build(version);
    }
}
