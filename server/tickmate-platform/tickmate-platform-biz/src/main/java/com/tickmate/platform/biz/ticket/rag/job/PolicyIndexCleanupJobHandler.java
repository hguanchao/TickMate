package com.tickmate.platform.biz.ticket.rag.job;

import com.tickmate.platform.api.ticket.entity.JobRecord;
import com.tickmate.platform.api.ticket.entity.PolicyIndexVersion;
import com.tickmate.platform.biz.ticket.job.JobHandler;
import com.tickmate.platform.biz.ticket.rag.PolicyIndexService;
import lombok.RequiredArgsConstructor;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.ai.vectorstore.filter.FilterExpressionBuilder;
import org.springframework.stereotype.Component;

/**
 * 延迟清理非活动索引版本。
 */
@Component
@RequiredArgsConstructor
public class PolicyIndexCleanupJobHandler implements JobHandler {

    private static final int RETENTION_HOURS = 24;
    private static final int CLEANUP_LIMIT = 20;

    private final PolicyIndexService indexService;
    private final VectorStore vectorStore;

    @Override
    public String jobType() {
        return PolicyIndexJobTypes.CLEANUP;
    }

    @Override
    public void handle(JobRecord job) {
        for (PolicyIndexVersion version
                : indexService.cleanupCandidates(RETENTION_HOURS, CLEANUP_LIMIT)) {
            FilterExpressionBuilder.Op expression = new FilterExpressionBuilder()
                    .eq("indexVersion", version.getVersionKey());
            vectorStore.delete(expression.build());
            indexService.markCleaned(version.getId());
        }
    }
}
