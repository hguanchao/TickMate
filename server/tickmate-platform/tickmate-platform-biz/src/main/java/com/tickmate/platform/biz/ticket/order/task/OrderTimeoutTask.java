package com.tickmate.platform.biz.ticket.order.task;

import com.tickmate.platform.biz.ticket.order.service.IOrderService;
import com.tickmate.platform.api.ticket.entity.JobRecord;
import com.tickmate.platform.biz.ticket.job.JobHandler;
import com.tickmate.platform.biz.ticket.job.JobTypes;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * 订单超时关闭任务（需求文档 3.3：15 分钟未支付自动释放库存并置 TIMEOUT）
 *
 * <p>由持久化任务队列每分钟触发一次；每笔超时订单使用独立事务和状态 CAS 关闭，多实例不会重复释放库存。</p>
 *
 * @author hguanchao
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class OrderTimeoutTask implements JobHandler {

    private final IOrderService orderService;

    @Override
    public String jobType() {
        return JobTypes.ORDER_TIMEOUT_SCAN;
    }

    @Override
    public void handle(JobRecord job) {
        try {
            int closed = orderService.closeTimeoutOrders();
            if (closed > 0) {
                log.info("超时订单清理完成：closed={}", closed);
            }
        } catch (Exception e) {
            throw new IllegalStateException("超时订单清理失败", e);
        }
    }
}
