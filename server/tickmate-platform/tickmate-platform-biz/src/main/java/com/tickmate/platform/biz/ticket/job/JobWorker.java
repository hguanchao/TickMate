package com.tickmate.platform.biz.ticket.job;

import com.tickmate.platform.api.ticket.entity.JobRecord;
import jakarta.annotation.PreDestroy;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.net.InetAddress;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Semaphore;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * 多实例任务 Worker：每个实例都可运行，通过数据库租约保证同一任务只被一个实例领取。
 */
@Slf4j
@Component
@ConditionalOnProperty(name = "tickmate.jobs.worker-enabled", havingValue = "true", matchIfMissing = true)
public class JobWorker {

    private final JobService jobService;
    private final Map<String, JobHandler> handlers;
    private final String owner;
    private final int batchSize;
    private final int leaseSeconds;
    private final ExecutorService jobExecutor;
    private final Semaphore workerSlots;

    public JobWorker(JobService jobService,
                     List<JobHandler> handlers,
                     @Value("${spring.application.name:tickmate}") String appName,
                     @Value("${tickmate.jobs.batch-size:10}") int batchSize,
                     @Value("${tickmate.jobs.lease-seconds:120}") int leaseSeconds,
                     @Value("${tickmate.jobs.worker-concurrency:4}") int concurrency) {
        this.jobService = jobService;
        this.handlers = new LinkedHashMap<>();
        for (JobHandler handler : handlers) {
            this.handlers.put(handler.jobType(), handler);
        }
        this.owner = appName + "-" + hostName() + "-" + UUID.randomUUID().toString().substring(0, 8);
        this.batchSize = batchSize;
        this.leaseSeconds = leaseSeconds;
        int workers = Math.max(1, concurrency);
        this.workerSlots = new Semaphore(workers, true);
        this.jobExecutor = Executors.newFixedThreadPool(workers, runnable -> {
            Thread thread = new Thread(runnable, "tickmate-job-worker");
            thread.setDaemon(true);
            return thread;
        });
    }

    @Scheduled(fixedDelayString = "${tickmate.jobs.poll-interval-ms:1000}",
            initialDelayString = "${tickmate.jobs.initial-delay-ms:10000}")
    public void poll() {
        int acquired = 0;
        while (acquired < batchSize && workerSlots.tryAcquire()) {
            acquired++;
        }
        if (acquired == 0) {
            return;
        }
        List<JobRecord> jobs;
        try {
            jobs = jobService.claimBatch(owner, acquired, leaseSeconds);
        } catch (RuntimeException e) {
            workerSlots.release(acquired);
            throw e;
        }
        workerSlots.release(acquired - jobs.size());
        for (JobRecord job : jobs) {
            jobExecutor.submit(() -> {
                try {
                    execute(job);
                } finally {
                    workerSlots.release();
                }
            });
        }
    }

    @PreDestroy
    public void shutdown() {
        jobExecutor.shutdownNow();
    }

    private void execute(JobRecord job) {
        int attempts = job.getAttempts() == null ? 1 : job.getAttempts();
        int maxAttempts = job.getMaxAttempts() == null ? 3 : job.getMaxAttempts();
        if (attempts > maxAttempts) {
            jobService.markDead(job, owner, "租约恢复时已超过最大重试次数");
            return;
        }
        JobHandler handler = handlers.get(job.getJobType());
        if (handler == null) {
            jobService.markDead(job, owner, "未注册任务处理器：" + job.getJobType());
            return;
        }
        AtomicBoolean running = new AtomicBoolean(true);
        Thread renewer = Thread.ofVirtual().name("tickmate-job-lease-" + job.getId()).start(() -> {
            long sleepMs = Math.max(1000L, leaseSeconds * 1000L / 3);
            while (running.get()) {
                try {
                    Thread.sleep(sleepMs);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    return;
                }
                if (!running.get() || !jobService.renewLease(job.getId(), owner, leaseSeconds)) {
                    return;
                }
            }
        });
        try {
            handler.handle(job);
            jobService.complete(job, owner);
        } catch (JobDeferredException e) {
            jobService.defer(job, owner, e.getDelaySeconds(), e.getMessage());
        } catch (Exception e) {
            log.error("任务执行失败：id={}, type={}, attempt={}", job.getId(), job.getJobType(), attempts, e);
            jobService.retryOrDead(job, owner, e);
        } finally {
            running.set(false);
            renewer.interrupt();
        }
    }

    private static String hostName() {
        try {
            return InetAddress.getLocalHost().getHostName();
        } catch (Exception e) {
            return "unknown";
        }
    }
}
