package com.tickmate.platform.biz.ticket.inventory;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.tickmate.common.core.exception.ServiceException;
import com.tickmate.common.core.utils.StrUtil;
import com.tickmate.platform.api.ticket.entity.Order;
import com.tickmate.platform.api.ticket.entity.OrderItem;
import com.tickmate.platform.api.ticket.entity.StockReservation;
import com.tickmate.platform.api.ticket.entity.TicketSession;
import com.tickmate.platform.biz.ticket.mapper.OrderItemMapper;
import com.tickmate.platform.biz.ticket.mapper.StockReservationMapper;
import com.tickmate.platform.biz.ticket.mapper.TicketSessionMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * 库存预占服务：扣减和释放都绑定到具体场次，保证释放幂等且不串场次。
 */
@Service
@RequiredArgsConstructor
public class InventoryReservationService {

    private final TicketSessionMapper ticketSessionMapper;
    private final StockReservationMapper reservationMapper;
    private final OrderItemMapper orderItemMapper;

    /**
     * 按订单明细精确扣减库存并记录预占流水。
     */
    public void reserve(Order order, List<OrderItem> orderItems) {
        List<OrderItem> sortedItems = orderItems.stream()
                .sorted(Comparator.comparing(OrderItem::getTicketTypeId).thenComparing(OrderItem::getId))
                .toList();
        LocalDateTime now = LocalDateTime.now();

        for (OrderItem item : sortedItems) {
            List<TicketSession> candidates = ticketSessionMapper.selectList(Wrappers.<TicketSession>lambdaQuery()
                            .eq(TicketSession::getScenicId, order.getScenicId())
                            .eq(TicketSession::getVisitDate, order.getVisitDate())
                            .eq(TicketSession::getStatus, 1)
                            .and(wrapper -> wrapper
                                    .eq(TicketSession::getTicketTypeId, item.getTicketTypeId())
                                    .or()
                                    .eq(TicketSession::getTicketTypeId, TicketSession.COMMON_TICKET_TYPE_ID)))
                    .stream()
                    .filter(session -> StrUtil.isBlank(order.getTimeSlot())
                            || order.getTimeSlot().equals(session.getTimeSlot()))
                    .filter(session -> session.getReleaseTime() == null
                            || !session.getReleaseTime().isAfter(now))
                    .sorted(Comparator
                            .comparingInt((TicketSession session) ->
                                    item.getTicketTypeId().equals(session.getTicketTypeId()) ? 0 : 1)
                            .thenComparing(TicketSession::getId))
                    .toList();

            boolean reserved = false;
            for (TicketSession candidate : candidates) {
                if (ticketSessionMapper.deductExact(candidate.getId(), item.getQuantity()) != 1) {
                    continue;
                }
                StockReservation reservation = new StockReservation();
                reservation.setOrderId(order.getId());
                reservation.setOrderItemId(item.getId());
                reservation.setSessionId(candidate.getId());
                reservation.setTicketTypeId(item.getTicketTypeId());
                reservation.setQuantity(item.getQuantity());
                reservation.setStatus(StockReservation.STATUS_HELD);
                if (reservationMapper.insert(reservation) != 1) {
                    throw new ServiceException("库存预占记录写入失败");
                }
                reserved = true;
                break;
            }
            if (!reserved) {
                throw new ServiceException("库存不足，下单已回滚（票种 " + item.getTicketTypeId()
                        + "，需求 " + item.getQuantity() + " 张）");
            }
        }
    }

    /**
     * 支付成功后把全部 HELD 预占改为 CONFIRMED。
     */
    public void confirmReservations(Long orderId) {
        long expected = expectedReservationCount(orderId);
        int updated = reservationMapper.markConfirmedByOrderId(orderId);
        if (updated != expected) {
            throw new ServiceException("订单库存预占记录不完整，无法确认支付");
        }
    }

    /**
     * 只释放订单创建时实际预占的场次；重复或缺失都会直接失败并回滚业务事务。
     */
    public void release(Long orderId, String expectedStatus) {
        long expected = expectedReservationCount(orderId);
        List<StockReservation> reservations = reservationMapper.lockByOrderAndStatus(orderId, expectedStatus);
        if (reservations.size() != expected) {
            throw new ServiceException("订单库存预占记录不完整，无法释放库存");
        }
        List<StockReservation> sorted = new ArrayList<>(reservations);
        sorted.sort(Comparator.comparing(StockReservation::getSessionId).thenComparing(StockReservation::getId));
        for (StockReservation reservation : sorted) {
            if (reservationMapper.markReleased(reservation.getId(), expectedStatus) != 1) {
                throw new ServiceException("库存预占记录已变化，释放操作已回滚");
            }
            if (ticketSessionMapper.restoreExact(reservation.getSessionId(), reservation.getQuantity()) != 1) {
                throw new ServiceException("场次库存回滚失败，可能存在库存对账异常");
            }
        }
    }

    private long expectedReservationCount(Long orderId) {
        Long count = orderItemMapper.selectCount(Wrappers.<OrderItem>lambdaQuery()
                .eq(OrderItem::getOrderId, orderId));
        if (count == null || count == 0) {
            throw new ServiceException("订单缺少明细，无法处理库存预占");
        }
        return count;
    }
}
