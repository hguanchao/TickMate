package com.tickmate.platform.biz.ticket.job;

import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;

/**
 * 周期任务入队器。所有实例都可以入队，dedup_key 唯一约束保证每分钟只有一个任务。
 */
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(name = "tickmate.jobs.scheduler-enabled", havingValue = "true", matchIfMissing = true)
public class JobScheduler {

    private static final DateTimeFormatter MINUTE_FORMAT = DateTimeFormatter.ofPattern("yyyyMMddHHmm");

    private final JobService jobService;

    @Scheduled(fixedDelayString = "${tickmate.jobs.scheduler-interval-ms:30000}",
            initialDelayString = "${tickmate.jobs.scheduler-initial-delay-ms:15000}")
    public void enqueuePeriodicJobs() {
        String minute = LocalDateTime.now(ZoneOffset.UTC).truncatedTo(ChronoUnit.MINUTES).format(MINUTE_FORMAT);
        jobService.enqueue(JobTypes.ORDER_TIMEOUT_SCAN, "{}", "order-timeout-scan:" + minute);
        jobService.enqueue(JobTypes.RELEASE_SCAN, "{}", "release-scan:" + minute);
        if (minute.endsWith("0")) {
            jobService.enqueue(JobTypes.POLICY_INDEX_CLEANUP, "{}", "policy-index-cleanup:" + minute);
        }
    }
}
