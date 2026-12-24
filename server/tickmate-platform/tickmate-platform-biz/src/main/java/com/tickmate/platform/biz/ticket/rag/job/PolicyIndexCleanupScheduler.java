package com.tickmate.platform.biz.ticket.rag.job;

import com.tickmate.platform.biz.ticket.job.JobService;
import com.tickmate.platform.api.ticket.constant.DomainKeys;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;

/**
 * 政策旧索引清理入队器，每十分钟提交一次幂等任务。
 */
@Component
@RequiredArgsConstructor
public class PolicyIndexCleanupScheduler {

    private static final DateTimeFormatter MINUTE_FORMAT = DateTimeFormatter.ofPattern("yyyyMMddHHmm");

    private final JobService jobService;

    @Scheduled(fixedDelayString = "${tickmate.jobs.scheduler-interval-ms:30000}",
            initialDelayString = "${tickmate.jobs.scheduler-initial-delay-ms:15000}")
    public void enqueue() {
        String minute = LocalDateTime.now(ZoneOffset.UTC).truncatedTo(ChronoUnit.MINUTES)
                .format(MINUTE_FORMAT);
        if (minute.endsWith("0")) {
            jobService.enqueue(PolicyIndexJobTypes.CLEANUP, "{}", DomainKeys.POLICY_INDEX_CLEANUP_JOB + minute);
        }
    }
}
