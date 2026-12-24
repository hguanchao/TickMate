package com.tickmate.platform.biz.ticket.subscription.task;

import com.tickmate.platform.api.ticket.entity.JobRecord;
import com.tickmate.platform.biz.ticket.job.JobHandler;
import com.tickmate.platform.biz.ticket.job.JobTypes;
import com.tickmate.platform.biz.ticket.subscription.service.IReleaseSubscriptionService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * 放票扫描定时任务（需求文档 4.2 FR-12：每分钟扫描，放票 1 分钟内提醒）
 *
 * <p>通俗说明：复用订单超时任务的同款调度（@EnableScheduling 已开），
 * 每分钟把生效中的订阅对一遍场次表，放票时间已到且有余票即提醒。</p>
 *
 * @author hguanchao
 */
@Component
@RequiredArgsConstructor
public class ReleaseScanTask implements JobHandler {

    private final IReleaseSubscriptionService subscriptionService;

    @Override
    public String jobType() {
        return JobTypes.RELEASE_SCAN;
    }

    @Override
    public void handle(JobRecord job) {
        subscriptionService.scanAndNotify();
    }
}
