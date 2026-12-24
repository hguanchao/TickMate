package com.tickmate.platform.biz.ticket.order.application;

import com.tickmate.common.core.exception.ServiceException;
import com.tickmate.common.core.utils.StrUtil;
import com.tickmate.platform.api.ticket.entity.Order;
import com.tickmate.platform.biz.ticket.inventory.InventoryReservationService;
import com.tickmate.platform.biz.ticket.mapper.OrderMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Date;

/**
 * 模拟支付用例。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class PayOrderUseCase {

    private final OrderMapper orderMapper;
    private final OrderQueryUseCase orderQueryUseCase;
    private final InventoryReservationService inventoryReservationService;

    @Transactional(rollbackFor = Exception.class)
    public Order execute(Long userId, String orderNo, String payType) {
        Order order = orderQueryUseCase.requireOwned(userId, orderNo);
        if (!Order.STATUS_PENDING_PAYMENT.equals(order.getStatus())) {
            throw new ServiceException("订单状态为 " + order.getStatus() + "，无法支付");
        }
        String actualPayType = StrUtil.isBlank(payType) ? "MOCK" : payType;
        if (orderMapper.transitionStatus(order.getId(), Order.STATUS_PENDING_PAYMENT,
                Order.STATUS_PAID, actualPayType, new Date()) != 1) {
            Order latest = orderMapper.selectById(order.getId());
            throw new ServiceException("订单状态已变化（当前 "
                    + (latest == null ? "不存在" : latest.getStatus()) + "），无法支付");
        }
        inventoryReservationService.confirmReservations(order.getId());
        order.setStatus(Order.STATUS_PAID);
        order.setPayType(actualPayType);
        log.info("订单模拟支付完成：orderNo={}", orderNo);
        return order;
    }
}
