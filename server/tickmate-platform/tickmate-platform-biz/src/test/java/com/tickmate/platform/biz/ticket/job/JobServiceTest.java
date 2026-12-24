package com.tickmate.platform.biz.ticket.job;

import com.tickmate.platform.api.ticket.entity.JobRecord;
import com.tickmate.platform.biz.ticket.mapper.JobRecordMapper;
import com.tickmate.platform.biz.ticket.order.task.OrderTimeoutTask;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class JobServiceTest {

    @Mock
    private JobRecordMapper jobMapper;

    @InjectMocks
    private JobService service;

    @Test
    void claimShouldWriteLeaseAndIncrementAttempts() {
        JobRecord job = job(0, 3);
        when(jobMapper.selectClaimable(any(LocalDateTime.class), eq(10))).thenReturn(List.of(job));
        when(jobMapper.markRunning(eq(1L), eq("worker-1"), any(LocalDateTime.class))).thenReturn(1);

        List<JobRecord> claimed = service.claimBatch("worker-1", 10, 120);

        assertEquals(1, claimed.size());
        assertEquals(1, claimed.get(0).getAttempts());
        assertEquals(JobRecord.STATUS_RUNNING, claimed.get(0).getStatus());
        verify(jobMapper).markRunning(eq(1L), eq("worker-1"), any(LocalDateTime.class));
    }

    @Test
    void exhaustedJobShouldMoveToDead() {
        JobRecord job = job(3, 3);
        service.retryOrDead(job, "worker-1", new IllegalStateException("boom"));
        verify(jobMapper).markDead(1L, "worker-1", "boom");
    }

    @Test
    void failedJobShouldRetryWithBackoff() {
        JobRecord job = job(1, 3);
        service.retryOrDead(job, "worker-1", new IllegalStateException("temporary"));

        ArgumentCaptor<LocalDateTime> availableAt = ArgumentCaptor.forClass(LocalDateTime.class);
        verify(jobMapper).markRetry(eq(1L), eq("worker-1"), availableAt.capture(), eq("temporary"));
        assertEquals(true, availableAt.getValue().isAfter(LocalDateTime.now()));
    }

    private JobRecord job(int attempts, int maxAttempts) {
        JobRecord job = new JobRecord();
        job.setId(1L);
        job.setJobType(OrderTimeoutTask.JOB_TYPE);
        job.setAttempts(attempts);
        job.setMaxAttempts(maxAttempts);
        job.setStatus(JobRecord.STATUS_RUNNING);
        return job;
    }
}
