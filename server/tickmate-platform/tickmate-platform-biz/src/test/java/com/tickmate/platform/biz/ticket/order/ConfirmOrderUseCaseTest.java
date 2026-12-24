package com.tickmate.platform.biz.ticket.order;

import com.tickmate.common.core.exception.ServiceException;
import com.tickmate.common.core.utils.CryptoUtil;
import com.tickmate.common.core.utils.JsonUtil;
import com.tickmate.platform.api.ticket.dto.OrderConfirmDTO;
import com.tickmate.platform.api.ticket.dto.OrderPreviewVO;
import com.tickmate.platform.api.ticket.dto.VisitorInfo;
import com.tickmate.platform.api.ticket.entity.IdempotencyRecord;
import com.tickmate.platform.api.ticket.entity.Order;
import com.tickmate.platform.api.ticket.entity.OrderItem;
import com.tickmate.platform.api.ticket.entity.OrderPreview;
import com.tickmate.platform.api.ticket.entity.OrderVisitor;
import com.tickmate.platform.api.ticket.entity.TicketType;
import com.tickmate.platform.biz.ticket.idempotency.IdempotencyService;
import com.tickmate.platform.biz.ticket.inventory.InventoryReservationService;
import com.tickmate.platform.biz.ticket.mapper.OrderItemMapper;
import com.tickmate.platform.biz.ticket.mapper.OrderMapper;
import com.tickmate.platform.biz.ticket.mapper.OrderPreviewMapper;
import com.tickmate.platform.biz.ticket.mapper.OrderVisitorMapper;
import com.tickmate.platform.biz.ticket.mapper.TicketSessionMapper;
import com.tickmate.platform.biz.ticket.mapper.TicketTypeMapper;
import com.tickmate.platform.biz.ticket.order.application.ConfirmOrderUseCase;
import com.tickmate.platform.biz.ticket.order.service.IOrderPreviewService;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.test.util.ReflectionTestUtils;
import tools.jackson.databind.ObjectMapper;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class ConfirmOrderUseCaseTest {

    private static final String AES_KEY = "TickMateTestKey!";

    @Mock
    private OrderMapper orderMapper;
    @Mock
    private OrderItemMapper orderItemMapper;
    @Mock
    private OrderVisitorMapper orderVisitorMapper;
    @Mock
    private OrderPreviewMapper orderPreviewMapper;
    @Mock
    private TicketTypeMapper ticketTypeMapper;
    @Mock
    private TicketSessionMapper ticketSessionMapper;
    @Mock
    private IOrderPreviewService orderPreviewService;
    @Mock
    private IdempotencyService idempotencyService;
    @Mock
    private InventoryReservationService inventoryReservationService;

    @InjectMocks
    private ConfirmOrderUseCase useCase;

    private final LocalDate visitDate = LocalDate.of(2027, 6, 15);

    @BeforeAll
    static void initJson() {
        new JsonUtil(new ObjectMapper());
    }

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(useCase, "aesKey", AES_KEY);
    }

    @Test
    void completedIdempotencyKeyShouldReplayOrder() {
        Order existing = order();
        when(orderPreviewMapper.selectOne(any())).thenReturn(preview("80"));
        when(idempotencyService.claim(any(), any(), any(), any(), any()))
                .thenReturn(claim(false, IdempotencyRecord.STATUS_DONE, 100L));
        when(orderMapper.selectById(100L)).thenReturn(existing);

        Order result = useCase.execute(1L, confirmDto(1));

        assertEquals(existing.getOrderNo(), result.getOrderNo());
        verify(orderMapper, never()).insert(any(Order.class));
    }

    @Test
    void changedPriceShouldRejectBeforeCreatingOrder() {
        when(orderPreviewMapper.selectOne(any())).thenReturn(preview("80"));
        when(idempotencyService.claim(any(), any(), any(), any(), any()))
                .thenReturn(claim(true, IdempotencyRecord.STATUS_PROCESSING, null));
        when(orderMapper.selectOne(any())).thenReturn(null);
        when(orderPreviewService.claimValidPreview(any(), any())).thenReturn(preview("80"));
        when(ticketSessionMapper.selectList(any())).thenReturn(List.of());
        when(ticketTypeMapper.selectById(1L)).thenReturn(ticketType("100"));

        ServiceException error = assertThrows(ServiceException.class,
                () -> useCase.execute(1L, confirmDto(1)));

        assertTrue(error.getMessage().contains("预览价格已变化"));
        verify(orderMapper, never()).insert(any(Order.class));
    }

    @Test
    void validRequestShouldCreateOrderReserveStockAndCompleteIdempotency() {
        when(orderPreviewMapper.selectOne(any())).thenReturn(preview("80"));
        when(idempotencyService.claim(any(), any(), any(), any(), any()))
                .thenReturn(claim(true, IdempotencyRecord.STATUS_PROCESSING, null));
        when(orderMapper.selectOne(any())).thenReturn(null);
        when(orderPreviewService.claimValidPreview(any(), any())).thenReturn(preview("80"));
        when(ticketSessionMapper.selectList(any())).thenReturn(List.of());
        when(ticketTypeMapper.selectById(1L)).thenReturn(ticketType("80"));
        when(orderMapper.insert(any(Order.class))).thenAnswer(invocation -> {
            invocation.getArgument(0, Order.class).setId(100L);
            return 1;
        });
        when(orderItemMapper.insert(any(OrderItem.class))).thenReturn(1);
        when(orderVisitorMapper.insert(any(OrderVisitor.class))).thenReturn(1);

        Order result = useCase.execute(1L, confirmDto(1));

        assertEquals(Order.STATUS_PENDING_PAYMENT, result.getStatus());
        assertEquals(0, new BigDecimal("160").compareTo(result.getTotalAmount()));
        ArgumentCaptor<OrderVisitor> visitor = ArgumentCaptor.forClass(OrderVisitor.class);
        verify(orderVisitorMapper).insert(visitor.capture());
        assertNotEquals("440101199001011000", visitor.getValue().getIdCardNo());
        assertEquals("440101199001011000",
                CryptoUtil.aesDecode(visitor.getValue().getIdCardNo(), AES_KEY));
        verify(inventoryReservationService).reserve(any(Order.class), any());
        verify(idempotencyService).markDone(88L, 100L);
    }

    @Test
    void stockFailureShouldRollBackThroughTransactionalUseCase() {
        when(orderPreviewMapper.selectOne(any())).thenReturn(preview("80"));
        when(idempotencyService.claim(any(), any(), any(), any(), any()))
                .thenReturn(claim(true, IdempotencyRecord.STATUS_PROCESSING, null));
        when(orderMapper.selectOne(any())).thenReturn(null);
        when(orderPreviewService.claimValidPreview(any(), any())).thenReturn(preview("80"));
        when(ticketSessionMapper.selectList(any())).thenReturn(List.of());
        when(ticketTypeMapper.selectById(1L)).thenReturn(ticketType("80"));
        when(orderMapper.insert(any(Order.class))).thenAnswer(invocation -> {
            invocation.getArgument(0, Order.class).setId(100L);
            return 1;
        });
        when(orderItemMapper.insert(any(OrderItem.class))).thenReturn(1);
        when(orderVisitorMapper.insert(any(OrderVisitor.class))).thenReturn(1);
        doThrow(new ServiceException("库存不足")).when(inventoryReservationService).reserve(any(), any());

        assertThrows(ServiceException.class, () -> useCase.execute(1L, confirmDto(1)));
    }

    private OrderConfirmDTO confirmDto(int visitorCount) {
        OrderConfirmDTO dto = new OrderConfirmDTO();
        dto.setPreviewId("pv-1");
        dto.setIdempotentKey("idem-1");
        List<VisitorInfo> visitors = new java.util.ArrayList<>();
        for (int index = 0; index < visitorCount; index++) {
            VisitorInfo visitor = new VisitorInfo();
            visitor.setName("游客" + index);
            visitor.setIdCardType("ID_CARD");
            visitor.setIdCardNo("44010119900101" + (1000 + index));
            visitors.add(visitor);
        }
        dto.setVisitors(visitors);
        return dto;
    }

    private OrderPreview preview(String price) {
        OrderPreviewVO snapshot = new OrderPreviewVO();
        OrderPreviewVO.PreviewItem item = new OrderPreviewVO.PreviewItem();
        item.setTicketTypeId(1L);
        item.setTicketName("成人票");
        item.setUnitPrice(new BigDecimal(price));
        item.setQuantity(2);
        item.setSubtotal(new BigDecimal(price).multiply(BigDecimal.valueOf(2)));
        snapshot.setPreviewId("pv-1");
        snapshot.setScenicId(1L);
        snapshot.setScenicName("测试景区");
        snapshot.setVisitDate(visitDate.toString());
        snapshot.setTimeSlot("全天");
        snapshot.setItems(List.of(item));
        snapshot.setTotalAmount(item.getSubtotal());
        snapshot.setRequiredVisitorCount(1);

        OrderPreview preview = new OrderPreview();
        preview.setId(9L);
        preview.setTenantId("000000");
        preview.setPreviewId("pv-1");
        preview.setUserId(1L);
        preview.setPayload(JsonUtil.toJson(snapshot));
        return preview;
    }

    private IdempotencyService.IdempotencyClaim claim(boolean acquired, String status, Long resourceId) {
        IdempotencyRecord record = new IdempotencyRecord();
        record.setId(88L);
        record.setStatus(status);
        record.setResourceId(resourceId);
        return new IdempotencyService.IdempotencyClaim(record, acquired);
    }

    private Order order() {
        Order order = new Order();
        order.setId(100L);
        order.setUserId(1L);
        order.setOrderNo("TK-1");
        return order;
    }

    private TicketType ticketType(String price) {
        TicketType type = new TicketType();
        type.setId(1L);
        type.setName("成人票");
        type.setStatus(1);
        type.setPriceNormal(new BigDecimal(price));
        type.setPriceHoliday(new BigDecimal(price));
        return type;
    }
}
