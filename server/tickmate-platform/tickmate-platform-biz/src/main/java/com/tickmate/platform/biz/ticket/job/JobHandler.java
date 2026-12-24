package com.tickmate.platform.biz.ticket.job;

import com.tickmate.platform.api.ticket.entity.JobRecord;

/**
 * 持久化任务处理器。实现必须幂等，任务可能因租约超时被其他实例重放。
 */
public interface JobHandler {

    String jobType();

    void handle(JobRecord job);
}
