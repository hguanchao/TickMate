package com.tickmate.platform.biz.ticket.job;

/**
 * 任务暂时不满足执行条件，延迟后重新调度且不消耗重试次数。
 */
public class JobDeferredException extends RuntimeException {

    private final int delaySeconds;

    public JobDeferredException(int delaySeconds, String message) {
        super(message);
        this.delaySeconds = Math.max(1, delaySeconds);
    }

    public int getDelaySeconds() {
        return delaySeconds;
    }
}
