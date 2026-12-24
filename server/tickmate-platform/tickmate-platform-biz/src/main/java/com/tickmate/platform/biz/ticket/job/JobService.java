package com.tickmate.platform.biz.ticket.job;

import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.tickmate.platform.api.ticket.entity.JobRecord;
import com.tickmate.platform.biz.ticket.mapper.JobRecordMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

/**
 * 持久化任务入队、领取和状态迁移服务。
 */
@Service
@RequiredArgsConstructor
public class JobService {

    private static final String SYSTEM_TENANT = "000000";
    private static final int DEFAULT_MAX_ATTEMPTS = 3;
    private static final int ERROR_MAX_LENGTH = 1000;

    private final JobRecordMapper jobMapper;

    public boolean enqueue(String jobType, String payload, String dedupKey) {
        JobRecord job = new JobRecord();
        job.setId(IdWorker.getId());
        job.setTenantId(SYSTEM_TENANT);
        job.setJobType(jobType);
        job.setPayload(payload);
        job.setDedupKey(dedupKey == null || dedupKey.isBlank() ? UUID.randomUUID().toString() : dedupKey);
        job.setAvailableAt(LocalDateTime.now());
        job.setMaxAttempts(DEFAULT_MAX_ATTEMPTS);
        return jobMapper.insertIfAbsent(job) == 1;
    }

    /**
     * 在同一事务中锁定候选任务并写入租约，其他实例通过 SKIP LOCKED 自动跳过。
     */
    @Transactional(rollbackFor = Exception.class)
    public List<JobRecord> claimBatch(String owner, int limit, int leaseSeconds) {
        LocalDateTime now = LocalDateTime.now();
        List<JobRecord> jobs = jobMapper.selectClaimable(now, Math.max(1, limit));
        LocalDateTime leaseUntil = now.plusSeconds(Math.max(10, leaseSeconds));
        for (JobRecord job : jobs) {
            if (jobMapper.markRunning(job.getId(), owner, leaseUntil) != 1) {
                throw new IllegalStateException("任务领取状态更新失败：" + job.getId());
            }
            job.setStatus(JobRecord.STATUS_RUNNING);
            job.setLeaseOwner(owner);
            job.setLeaseUntil(leaseUntil);
            job.setAttempts((job.getAttempts() == null ? 0 : job.getAttempts()) + 1);
        }
        return jobs;
    }

    public void complete(JobRecord job, String owner) {
        jobMapper.markDone(job.getId(), owner);
    }

    public boolean renewLease(Long jobId, String owner, int leaseSeconds) {
        return jobMapper.renewLease(jobId, owner,
                LocalDateTime.now().plusSeconds(Math.max(10, leaseSeconds))) == 1;
    }

    public void retryOrDead(JobRecord job, String owner, Throwable error) {
        String message = error.getMessage() == null ? error.getClass().getSimpleName() : error.getMessage();
        if (message.length() > ERROR_MAX_LENGTH) {
            message = message.substring(0, ERROR_MAX_LENGTH);
        }
        int attempts = job.getAttempts() == null ? 1 : job.getAttempts();
        int maxAttempts = job.getMaxAttempts() == null ? DEFAULT_MAX_ATTEMPTS : job.getMaxAttempts();
        if (attempts >= maxAttempts) {
            jobMapper.markDead(job.getId(), owner, message);
            return;
        }
        long backoffSeconds = 5L << Math.min(attempts - 1, 6);
        jobMapper.markRetry(job.getId(), owner,
                LocalDateTime.now().plusSeconds(backoffSeconds), message);
    }

    public void defer(JobRecord job, String owner, int delaySeconds, String reason) {
        String message = reason == null ? "任务暂时等待执行条件" : reason;
        if (message.length() > ERROR_MAX_LENGTH) {
            message = message.substring(0, ERROR_MAX_LENGTH);
        }
        jobMapper.markDeferred(job.getId(), owner,
                LocalDateTime.now().plusSeconds(Math.max(1, delaySeconds)), message);
    }

    public void markDead(JobRecord job, String owner, String reason) {
        String message = reason == null ? "超过最大重试次数" : reason;
        if (message.length() > ERROR_MAX_LENGTH) {
            message = message.substring(0, ERROR_MAX_LENGTH);
        }
        jobMapper.markDead(job.getId(), owner, message);
    }
}
