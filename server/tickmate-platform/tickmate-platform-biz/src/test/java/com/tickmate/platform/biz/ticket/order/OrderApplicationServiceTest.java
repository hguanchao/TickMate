package com.tickmate.platform.biz.ticket.order;

import com.tickmate.platform.api.ticket.dto.OrderConfirmDTO;
import com.tickmate.platform.api.ticket.dto.OrderQueryDTO;
import com.tickmate.platform.api.ticket.dto.OrderVO;
import com.tickmate.platform.api.ticket.dto.RefundResultVO;
import com.tickmate.platform.api.ticket.entity.Order;
import com.tickmate.platform.biz.ticket.order.application.CancelOrderUseCase;
import com.tickmate.platform.biz.ticket.order.application.ConfirmOrderUseCase;
import com.tickmate.platform.biz.ticket.order.application.OrderApplicationService;
import com.tickmate.platform.biz.ticket.order.application.OrderQueryUseCase;
import com.tickmate.platform.biz.ticket.order.application.PayOrderUseCase;
import com.tickmate.platform.biz.ticket.order.application.RefundOrderUseCase;
import com.tickmate.platform.biz.ticket.order.application.TimeoutOrderUseCase;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 订单入口适配器只验证委托关系，核心业务由 UseCase 测试覆盖。
 */
@ExtendWith(MockitoExtension.class)
class OrderApplicationServiceTest {

    @Mock
    private ConfirmOrderUseCase confirmOrderUseCase;
    @Mock
    private PayOrderUseCase payOrderUseCase;
    @Mock
    private CancelOrderUseCase cancelOrderUseCase;
    @Mock
    private RefundOrderUseCase refundOrderUseCase;
    @Mock
    private OrderQueryUseCase orderQueryUseCase;
    @Mock
    private TimeoutOrderUseCase timeoutOrderUseCase;

    @InjectMocks
    private OrderApplicationService service;

    @Test
    void confirmShouldDelegateToConfirmUseCase() {
        OrderConfirmDTO dto = new OrderConfirmDTO();
        Order expected = new Order();
        OrderVO expectedVO = new OrderVO();
        when(confirmOrderUseCase.execute(1L, dto)).thenReturn(expected);
        when(orderQueryUseCase.detail(1L, "TK-1")).thenReturn(expectedVO);
        expected.setOrderNo("TK-1");

        assertSame(expectedVO, service.confirm(1L, dto));
    }

    @Test
    void cancelAndRefundShouldDispatchToDifferentUseCases() {
        RefundResultVO cancel = new RefundResultVO();
        RefundResultVO refund = new RefundResultVO();
        when(cancelOrderUseCase.execute(1L, "TK-1")).thenReturn(cancel);
        when(refundOrderUseCase.execute(1L, "TK-1")).thenReturn(refund);

        assertSame(cancel, service.cancelOrRefund(1L, "TK-1", "CANCEL", null));
        assertSame(refund, service.cancelOrRefund(1L, "TK-1", "REFUND", null));
    }

    @Test
    void queryAndTimeoutShouldDelegate() {
        OrderQueryDTO query = new OrderQueryDTO();
        service.pageList(1L, query);
        service.detail(1L, "TK-1");
        service.closeTimeoutOrders();

        verify(orderQueryUseCase).page(1L, query);
        verify(orderQueryUseCase).detail(1L, "TK-1");
        verify(timeoutOrderUseCase).execute();
    }
}
