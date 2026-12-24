package com.tickmate.platform.biz.ticket.order.task;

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
 * 订单超时扫描入队器；业务任务类型由订单模块自己管理。
 */
@Component
@RequiredArgsConstructor
public class OrderTimeoutScheduler {

    private static final DateTimeFormatter MINUTE_FORMAT = DateTimeFormatter.ofPattern("yyyyMMddHHmm");

    private final JobService jobService;

    @Scheduled(fixedDelayString = "${tickmate.jobs.scheduler-interval-ms:30000}",
            initialDelayString = "${tickmate.jobs.scheduler-initial-delay-ms:15000}")
    public void enqueue() {
        String minute = LocalDateTime.now(ZoneOffset.UTC).truncatedTo(ChronoUnit.MINUTES)
                .format(MINUTE_FORMAT);
        jobService.enqueue(OrderTimeoutTask.JOB_TYPE, "{}", DomainKeys.ORDER_TIMEOUT_SCAN_JOB + minute);
    }
}
