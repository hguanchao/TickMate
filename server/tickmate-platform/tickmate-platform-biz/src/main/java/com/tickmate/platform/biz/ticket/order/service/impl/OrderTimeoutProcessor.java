package com.tickmate.platform.biz.ticket.order.service.impl;

import com.tickmate.platform.api.ticket.entity.Order;
import com.tickmate.platform.api.ticket.entity.StockReservation;
import com.tickmate.platform.biz.ticket.inventory.InventoryReservationService;
import com.tickmate.platform.biz.ticket.mapper.OrderMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 单笔订单超时关闭事务。每笔订单独立提交，避免一个异常回滚整批扫描。
 */
@Service
@RequiredArgsConstructor
public class OrderTimeoutProcessor {

    private final OrderMapper orderMapper;
    private final InventoryReservationService inventoryReservationService;

    @Transactional(rollbackFor = Exception.class)
    public boolean timeoutOrder(Long orderId) {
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
