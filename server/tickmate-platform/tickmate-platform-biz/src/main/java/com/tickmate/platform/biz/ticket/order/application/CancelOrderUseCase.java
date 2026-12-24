package com.tickmate.platform.biz.ticket.order.application;

import com.tickmate.common.core.exception.ServiceException;
import com.tickmate.platform.api.ticket.dto.RefundResultVO;
import com.tickmate.platform.api.ticket.entity.Order;
import com.tickmate.platform.api.ticket.entity.StockReservation;
import com.tickmate.platform.biz.ticket.inventory.InventoryReservationService;
import com.tickmate.platform.biz.ticket.mapper.OrderMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

/**
 * 未支付订单取消用例。
 */
@Service
@RequiredArgsConstructor
public class CancelOrderUseCase {

    private final OrderMapper orderMapper;
    private final OrderQueryUseCase orderQueryUseCase;
    private final InventoryReservationService inventoryReservationService;

    @Transactional(rollbackFor = Exception.class)
    public RefundResultVO execute(Long userId, String orderNo) {
        Order order = orderQueryUseCase.requireOwned(userId, orderNo);
        if (!Order.STATUS_PENDING_PAYMENT.equals(order.getStatus())) {
            throw new ServiceException("仅待支付订单可取消，当前状态 " + order.getStatus());
        }
        if (orderMapper.transitionStatus(order.getId(), Order.STATUS_PENDING_PAYMENT,
                Order.STATUS_CANCELLED, null, null) != 1) {
            Order latest = orderMapper.selectById(order.getId());
            throw new ServiceException("订单状态已变化（当前 "
                    + (latest == null ? "不存在" : latest.getStatus()) + "），无法取消");
        }
        inventoryReservationService.release(order.getId(), StockReservation.STATUS_HELD);
        order.setStatus(Order.STATUS_CANCELLED);

        RefundResultVO result = new RefundResultVO();
        result.setOrderNo(order.getOrderNo());
        result.setAction("CANCEL");
        result.setOrderStatus(Order.STATUS_CANCELLED);
        result.setOriginAmount(order.getTotalAmount());
        result.setFeeAmount(BigDecimal.ZERO);
        result.setRefundAmount(BigDecimal.ZERO);
        result.setRuleDesc("未支付订单取消，不产生费用，库存已释放");
        return result;
    }
}
