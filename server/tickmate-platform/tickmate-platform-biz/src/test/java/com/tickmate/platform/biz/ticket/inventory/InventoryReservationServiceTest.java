package com.tickmate.platform.biz.ticket.inventory;

import com.tickmate.common.core.exception.ServiceException;
import com.tickmate.platform.api.ticket.entity.Order;
import com.tickmate.platform.api.ticket.entity.OrderItem;
import com.tickmate.platform.api.ticket.entity.StockReservation;
import com.tickmate.platform.api.ticket.entity.TicketSession;
import com.tickmate.platform.biz.ticket.mapper.OrderItemMapper;
import com.tickmate.platform.biz.ticket.mapper.StockReservationMapper;
import com.tickmate.platform.biz.ticket.mapper.TicketSessionMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class InventoryReservationServiceTest {

    @Mock
    private TicketSessionMapper ticketSessionMapper;
    @Mock
    private StockReservationMapper reservationMapper;
    @Mock
    private OrderItemMapper orderItemMapper;

    @InjectMocks
    private InventoryReservationService service;

    @Test
    void reserveShouldPreferSpecificSessionAndPersistExactSession() {
        Order order = order();
        OrderItem item = item();
        TicketSession common = session(2L, 0L);
        TicketSession specific = session(1L, 1L);
        when(ticketSessionMapper.selectList(any())).thenReturn(List.of(common, specific));
        when(ticketSessionMapper.deductExact(1L, 2)).thenReturn(1);
        when(reservationMapper.insert(any(StockReservation.class))).thenReturn(1);

        service.reserve(order, List.of(item));

        verify(ticketSessionMapper).deductExact(1L, 2);
        verify(ticketSessionMapper, never()).deductExact(2L, 2);
        ArgumentCaptor<StockReservation> captor = ArgumentCaptor.forClass(StockReservation.class);
        verify(reservationMapper).insert(captor.capture());
        assertEquals(1L, captor.getValue().getSessionId());
        assertEquals(StockReservation.STATUS_HELD, captor.getValue().getStatus());
    }

    @Test
    void reserveShouldFailWhenNoSessionCanSatisfyStock() {
        when(ticketSessionMapper.selectList(any())).thenReturn(List.of(session(1L, 1L)));
        when(ticketSessionMapper.deductExact(1L, 2)).thenReturn(0);

        assertThrows(ServiceException.class, () -> service.reserve(order(), List.of(item())));
        verify(reservationMapper, never()).insert(any(StockReservation.class));
    }

    @Test
    void releaseShouldRestoreOnlyRecordedSession() {
        StockReservation reservation = reservation();
        when(orderItemMapper.selectCount(any())).thenReturn(1L);
        when(reservationMapper.lockByOrderAndStatus(100L, StockReservation.STATUS_HELD))
                .thenReturn(List.of(reservation));
        when(reservationMapper.markReleased(20L, StockReservation.STATUS_HELD)).thenReturn(1);
        when(ticketSessionMapper.restoreExact(9L, 2)).thenReturn(1);

        service.release(100L, StockReservation.STATUS_HELD);

        verify(reservationMapper).markReleased(20L, StockReservation.STATUS_HELD);
        verify(ticketSessionMapper).restoreExact(9L, 2);
    }

    @Test
    void releaseShouldRollbackWhenReservationIsMissing() {
        when(orderItemMapper.selectCount(any())).thenReturn(1L);
        when(reservationMapper.lockByOrderAndStatus(100L, StockReservation.STATUS_HELD))
                .thenReturn(List.of());

        assertThrows(ServiceException.class,
                () -> service.release(100L, StockReservation.STATUS_HELD));
        verify(ticketSessionMapper, never()).restoreExact(any(), any());
    }

    private Order order() {
        Order order = new Order();
        order.setId(100L);
        order.setScenicId(1L);
        order.setVisitDate(LocalDate.of(2027, 6, 15));
        order.setTimeSlot("全天");
        return order;
    }

    private OrderItem item() {
        OrderItem item = new OrderItem();
        item.setId(10L);
        item.setOrderId(100L);
        item.setTicketTypeId(1L);
        item.setQuantity(2);
        return item;
    }

    private TicketSession session(Long id, Long ticketTypeId) {
        TicketSession session = new TicketSession();
        session.setId(id);
        session.setTicketTypeId(ticketTypeId);
        session.setTimeSlot("全天");
        session.setStatus(1);
        return session;
    }

    private StockReservation reservation() {
        StockReservation reservation = new StockReservation();
        reservation.setId(20L);
        reservation.setOrderId(100L);
        reservation.setSessionId(9L);
        reservation.setQuantity(2);
        reservation.setStatus(StockReservation.STATUS_HELD);
        return reservation;
    }
}
