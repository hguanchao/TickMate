package com.tickmate.platform.biz.ticket.order.application;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.tickmate.common.core.exception.ServiceException;
import com.tickmate.platform.api.ticket.dto.RefundResultVO;
import com.tickmate.platform.api.ticket.entity.Order;
import com.tickmate.platform.api.ticket.entity.OrderItem;
import com.tickmate.platform.api.ticket.entity.StockReservation;
import com.tickmate.platform.api.ticket.entity.TicketType;
import com.tickmate.platform.biz.ticket.inventory.InventoryReservationService;
import com.tickmate.platform.biz.ticket.mapper.OrderItemMapper;
import com.tickmate.platform.biz.ticket.mapper.OrderMapper;
import com.tickmate.platform.biz.ticket.mapper.TicketTypeMapper;
import com.tickmate.platform.biz.ticket.rule.RefundRuleResolver;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * 已支付订单退款用例。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class RefundOrderUseCase {

    private final OrderMapper orderMapper;
    private final OrderItemMapper orderItemMapper;
    private final TicketTypeMapper ticketTypeMapper;
    private final RefundRuleResolver refundRuleResolver;
    private final OrderQueryUseCase orderQueryUseCase;
    private final InventoryReservationService inventoryReservationService;

    @Transactional(rollbackFor = Exception.class)
    public RefundResultVO execute(Long userId, String orderNo) {
        Order order = orderQueryUseCase.requireOwned(userId, orderNo);
        if (!Order.STATUS_PAID.equals(order.getStatus())) {
            throw new ServiceException("仅已支付订单可退款，当前状态 " + order.getStatus()
                    + (Order.STATUS_USED.equals(order.getStatus()) ? "（已检票订单不可退）" : ""));
        }

        RefundAmounts amounts = calculateRefund(order);
        if (orderMapper.transitionStatus(order.getId(), Order.STATUS_PAID,
                Order.STATUS_REFUNDED, null, null) != 1) {
            Order latest = orderMapper.selectById(order.getId());
            throw new ServiceException("订单状态已变化（当前 "
                    + (latest == null ? "不存在" : latest.getStatus()) + "），无法退款");
        }
        inventoryReservationService.release(order.getId(), StockReservation.STATUS_CONFIRMED);
        order.setStatus(Order.STATUS_REFUNDED);

        RefundResultVO result = new RefundResultVO();
        result.setOrderNo(order.getOrderNo());
        result.setAction("REFUND");
        result.setOrderStatus(Order.STATUS_REFUNDED);
        result.setOriginAmount(amounts.origin());
        result.setFeeAmount(amounts.origin().subtract(amounts.refund()));
        result.setRefundAmount(amounts.refund());
        result.setRuleDesc(String.join("；", amounts.rules()) + "；库存已释放");
        log.info("订单退款完成：orderNo={}, refund={}", order.getOrderNo(), amounts.refund());
        return result;
    }

    private RefundAmounts calculateRefund(Order order) {
        LocalDate today = LocalDate.now();
        BigDecimal origin = BigDecimal.ZERO;
        BigDecimal refund = BigDecimal.ZERO;
        List<String> rules = new ArrayList<>();
        List<OrderItem> items = orderItemMapper.selectList(Wrappers.<OrderItem>lambdaQuery()
                .eq(OrderItem::getOrderId, order.getId()));
        for (OrderItem item : items) {
            TicketType ticketType = ticketTypeMapper.selectById(item.getTicketTypeId());
            BigDecimal rate = ticketType == null ? BigDecimal.ZERO
                    : refundRuleResolver.refundRate(ticketType, order.getVisitDate(), today);
            origin = origin.add(item.getSubtotal());
            refund = refund.add(item.getSubtotal().multiply(rate));
            rules.add(item.getTicketName() + "：退 "
                    + rate.multiply(BigDecimal.valueOf(100)).stripTrailingZeros().toPlainString() + "%");
        }
        return new RefundAmounts(origin, refund.setScale(2, RoundingMode.HALF_UP), rules);
    }

    private record RefundAmounts(BigDecimal origin, BigDecimal refund, List<String> rules) {
    }
}
