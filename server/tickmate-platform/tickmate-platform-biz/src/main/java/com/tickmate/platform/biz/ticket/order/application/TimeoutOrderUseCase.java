package com.tickmate.platform.biz.ticket.order.application;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.tickmate.platform.api.ticket.entity.Order;
import com.tickmate.platform.api.ticket.entity.StockReservation;
import com.tickmate.platform.biz.ticket.inventory.InventoryReservationService;
import com.tickmate.platform.biz.ticket.mapper.OrderMapper;
import com.tickmate.platform.biz.ticket.order.service.IOrderService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Date;
import java.util.List;

/**
 * 超时订单扫描用例；每笔订单使用独立事务。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class TimeoutOrderUseCase {

    private final OrderMapper orderMapper;
    private final InventoryReservationService inventoryReservationService;
    private final TransactionTemplate transactionTemplate;

    public int execute() {
        Date deadline = Date.from(LocalDateTime.now().minusMinutes(IOrderService.PAYMENT_TIMEOUT_MINUTES)
                .atZone(ZoneId.systemDefault()).toInstant());
        List<Order> candidates = orderMapper.selectList(Wrappers.<Order>lambdaQuery()
                .eq(Order::getStatus, Order.STATUS_PENDING_PAYMENT)
                .lt(Order::getCreateTime, deadline)
                .last("limit 100"));

        int closed = 0;
        for (Order candidate : candidates) {
            Boolean success = transactionTemplate.execute(status -> timeoutOne(candidate.getId()));
            if (Boolean.TRUE.equals(success)) {
                closed++;
                log.info("订单支付超时关闭：orderNo={}", candidate.getOrderNo());
            }
        }
        return closed;
    }

    private boolean timeoutOne(Long orderId) {
        Order order = orderMapper.selectById(orderId);
        if (order == null || !Order.STATUS_PENDING_PAYMENT.equals(order.getStatus())) {
            return false;
        }
        if (orderMapper.transitionStatus(orderId, Order.STATUS_PENDING_PAYMENT,
                Order.STATUS_TIMEOUT, null, null) != 1) {
            return false;
        }
        inventoryReservationService.release(orderId, StockReservation.STATUS_HELD);
        return true;
    }
}
