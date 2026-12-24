package com.tickmate.platform.biz.ticket.order;

import com.tickmate.common.core.exception.ServiceException;
import com.tickmate.common.core.utils.CryptoUtil;
import com.tickmate.common.core.utils.JsonUtil;
import com.tickmate.platform.api.ticket.dto.OrderConfirmDTO;
import com.tickmate.platform.api.ticket.dto.OrderPreviewVO;
import com.tickmate.platform.api.ticket.dto.VisitorInfo;
import com.tickmate.platform.api.ticket.entity.Order;
import com.tickmate.platform.api.ticket.entity.OrderItem;
import com.tickmate.platform.api.ticket.entity.OrderPreview;
import com.tickmate.platform.api.ticket.entity.OrderVisitor;
import com.tickmate.platform.api.ticket.entity.IdempotencyRecord;
import com.tickmate.platform.api.ticket.entity.StockReservation;
import com.tickmate.platform.api.ticket.entity.TicketSession;
import com.tickmate.platform.api.ticket.entity.TicketType;
import com.tickmate.platform.biz.ticket.mapper.OrderItemMapper;
import com.tickmate.platform.biz.ticket.mapper.OrderMapper;
import com.tickmate.platform.biz.ticket.mapper.OrderPreviewMapper;
import com.tickmate.platform.biz.ticket.mapper.OrderVisitorMapper;
import com.tickmate.platform.biz.ticket.mapper.TicketSessionMapper;
import com.tickmate.platform.biz.ticket.mapper.TicketTypeMapper;
import com.tickmate.platform.biz.ticket.idempotency.IdempotencyService;
import com.tickmate.platform.biz.ticket.inventory.InventoryReservationService;
import com.tickmate.platform.biz.ticket.order.service.IOrderPreviewService;
import com.tickmate.platform.biz.ticket.order.service.impl.OrderServiceImpl;
import com.tickmate.platform.biz.ticket.order.service.impl.OrderTimeoutProcessor;
import com.tickmate.platform.biz.ticket.rule.RefundRuleResolver;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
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
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 订单核心流单测：幂等重放 / 预览过期 / 重算防篡改 / 实名校验 / 库存行锁 / 退改分档
 *
 * <p>MP wrapper 反查不可行的坑（M2 已验证）：mock mapper 时一律 stub 返回值，
 * 不从 wrapper 反推参数。</p>
 *
 * @author hguanchao
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class OrderServiceImplTest {

    private static final String KEY = "TickMateDemo2026";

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
    private RefundRuleResolver refundRuleResolver;
    @Mock
    private IdempotencyService idempotencyService;
    @Mock
    private InventoryReservationService inventoryReservationService;
    @Mock
    private OrderTimeoutProcessor orderTimeoutProcessor;

    @InjectMocks
    private OrderServiceImpl service;

    /** 游玩日期（同价设计：无论节假日判定结果如何，重算结果恒定） */
    private final LocalDate visitDate = LocalDate.of(2027, 6, 15);

    @BeforeAll
    static void initJsonUtil() {
        // JsonUtil 的 ObjectMapper 由 Spring 构造器注入，单测环境手动初始化
        new JsonUtil(new ObjectMapper());
    }

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(service, "aesKey", KEY);
    }

    // ---------- 造数工具 ----------

    private TicketType ticketType(String price) {
        TicketType type = new TicketType();
        type.setId(1L);
        type.setName("成人票");
        type.setStatus(1);
        type.setRefundType(TicketType.REFUND_FEE);
        type.setPriceNormal(new BigDecimal(price));
        type.setPriceHoliday(new BigDecimal(price));
        return type;
    }

    private OrderPreviewVO snapshot(String price, int visitorCount) {
        OrderPreviewVO.PreviewItem item = new OrderPreviewVO.PreviewItem();
        item.setTicketTypeId(1L);
        item.setTicketName("成人票");
        item.setUnitPrice(new BigDecimal(price));
        item.setQuantity(2);
        item.setSubtotal(new BigDecimal(price).multiply(BigDecimal.valueOf(2)));
        OrderPreviewVO vo = new OrderPreviewVO();
        vo.setPreviewId("pv-1");
        vo.setScenicId(1L);
        vo.setScenicName("白云山");
        vo.setVisitDate(visitDate.toString());
        vo.setTimeSlot("全天");
        vo.setItems(List.of(item));
        vo.setTotalAmount(new BigDecimal(price).multiply(BigDecimal.valueOf(2)));
        vo.setRequiredVisitorCount(visitorCount);
        vo.setIdempotentKey("idem-001");
        return vo;
    }

    private OrderPreview validPreview(OrderPreviewVO vo) {
        OrderPreview preview = new OrderPreview();
        preview.setId(9L);
        preview.setPreviewId(vo.getPreviewId());
        preview.setUserId(1L);
        preview.setTenantId("000000");
        preview.setPayload(JsonUtil.toJson(vo));
        preview.setStatus(OrderPreview.STATUS_VALID);
        return preview;
    }

    private IdempotencyService.IdempotencyClaim idempotencyClaim(boolean acquired, String status, Long resourceId) {
        IdempotencyRecord record = new IdempotencyRecord();
        record.setId(88L);
        record.setStatus(status);
        record.setResourceId(resourceId);
        return new IdempotencyService.IdempotencyClaim(record, acquired);
    }

    private OrderConfirmDTO confirmDTO(int visitorCount) {
        OrderConfirmDTO dto = new OrderConfirmDTO();
        dto.setPreviewId("pv-1");
        dto.setIdempotentKey("idem-001");
        List<VisitorInfo> visitors = new java.util.ArrayList<>();
        for (int i = 0; i < visitorCount; i++) {
            VisitorInfo info = new VisitorInfo();
            info.setName("游客" + (i + 1));
            info.setIdCardType("ID_CARD");
            info.setIdCardNo("44010119900101" + (1000 + i));
            visitors.add(info);
        }
        dto.setVisitors(visitors);
        return dto;
    }

    private Order order(String status, LocalDate visit) {
        Order order = new Order();
        order.setId(100L);
        order.setOrderNo("TK2026122100000001");
        order.setUserId(1L);
        order.setScenicId(1L);
        order.setScenicName("白云山");
        order.setVisitDate(visit);
        order.setTotalAmount(new BigDecimal("160"));
        order.setStatus(status);
        return order;
    }

    private OrderItem orderItem() {
        OrderItem item = new OrderItem();
        item.setOrderId(100L);
        item.setTicketTypeId(1L);
        item.setTicketName("成人票");
        item.setQuantity(2);
        item.setSubtotal(new BigDecimal("160"));
        return item;
    }

    private TicketSession session() {
        TicketSession s = new TicketSession();
        s.setId(9L);
        s.setScenicId(1L);
        s.setVisitDate(visitDate);
        s.setTimeSlot("全天");
        s.setStatus(1);
        s.setRemainQty(10);
        return s;
    }

    // ---------- confirm ----------

    @Test
    @DisplayName("幂等重放：同 idempotentKey 直接返回原单，不重复建单扣库存")
    void confirmReplayByIdempotentKey() {
        Order exist = order(Order.STATUS_PENDING_PAYMENT, visitDate);
        when(orderPreviewMapper.selectOne(any())).thenReturn(validPreview(snapshot("80", 1)));
        when(idempotencyService.claim(any(), any(), any(), any(), any()))
                .thenReturn(idempotencyClaim(false, IdempotencyRecord.STATUS_DONE, 100L));
        when(orderMapper.selectById(100L)).thenReturn(exist);

        Order result = service.confirm(1L, confirmDTO(1));

        assertEquals(exist.getOrderNo(), result.getOrderNo());
        verify(orderMapper, never()).insert(any(Order.class));
        verify(orderPreviewService, never()).claimValidPreview(any(), any());
    }

    @Test
    @DisplayName("预览单过期/无效：loadValidPreview 抛错并透传")
    void confirmRejectWhenPreviewInvalid() {
        when(orderPreviewMapper.selectOne(any())).thenReturn(validPreview(snapshot("80", 1)));
        when(idempotencyService.claim(any(), any(), any(), any(), any()))
                .thenReturn(idempotencyClaim(true, IdempotencyRecord.STATUS_PROCESSING, null));
        when(orderMapper.selectOne(any())).thenReturn(null);
        when(orderPreviewService.claimValidPreview(eq("pv-1"), eq(1L)))
                .thenThrow(new ServiceException("预览单已过期，请重新生成预览"));

        ServiceException ex = assertThrows(ServiceException.class, () -> service.confirm(1L, confirmDTO(1)));
        assertTrue(ex.getMessage().contains("预览单已过期"));
    }

    @Test
    @DisplayName("重算防篡改：票种涨价后与快照金额不一致，拒绝建单")
    void confirmRejectWhenPriceChanged() {
        when(orderPreviewMapper.selectOne(any())).thenReturn(validPreview(snapshot("80", 1)));
        when(idempotencyService.claim(any(), any(), any(), any(), any()))
                .thenReturn(idempotencyClaim(true, IdempotencyRecord.STATUS_PROCESSING, null));
        when(orderMapper.selectOne(any())).thenReturn(null);
        when(orderPreviewService.claimValidPreview(any(), any()))
                .thenReturn(validPreview(snapshot("80", 1)));
        when(ticketSessionMapper.selectList(any())).thenReturn(List.of());
        when(ticketTypeMapper.selectById(1L)).thenReturn(ticketType("100"));

        ServiceException ex = assertThrows(ServiceException.class, () -> service.confirm(1L, confirmDTO(1)));
        assertTrue(ex.getMessage().contains("预览价格已变化"));
        verify(orderMapper, never()).insert(any(Order.class));
    }

    @Test
    @DisplayName("实名数量校验：需 2 位实名只给 1 位，拒绝")
    void confirmRejectWhenVisitorCountMismatch() {
        when(orderPreviewMapper.selectOne(any())).thenReturn(validPreview(snapshot("80", 2)));
        when(idempotencyService.claim(any(), any(), any(), any(), any()))
                .thenReturn(idempotencyClaim(true, IdempotencyRecord.STATUS_PROCESSING, null));
        when(orderMapper.selectOne(any())).thenReturn(null);
        when(orderPreviewService.claimValidPreview(any(), any()))
                .thenReturn(validPreview(snapshot("80", 2)));
        when(ticketSessionMapper.selectList(any())).thenReturn(List.of());
        when(ticketTypeMapper.selectById(1L)).thenReturn(ticketType("80"));

        ServiceException ex = assertThrows(ServiceException.class, () -> service.confirm(1L, confirmDTO(1)));
        assertTrue(ex.getMessage().contains("需提供 2 位游客实名信息"));
    }

    @Test
    @DisplayName("库存行锁扣减失败：update 受影响 0 行即抛库存不足")
    void confirmRejectWhenStockNotEnough() {
        when(orderPreviewMapper.selectOne(any())).thenReturn(validPreview(snapshot("80", 1)));
        when(idempotencyService.claim(any(), any(), any(), any(), any()))
                .thenReturn(idempotencyClaim(true, IdempotencyRecord.STATUS_PROCESSING, null));
        when(orderMapper.selectOne(any())).thenReturn(null);
        when(orderPreviewService.claimValidPreview(any(), any()))
                .thenReturn(validPreview(snapshot("80", 1)));
        when(ticketSessionMapper.selectList(any())).thenReturn(List.of());
        when(ticketTypeMapper.selectById(1L)).thenReturn(ticketType("80"));
        when(orderMapper.insert(any(Order.class))).thenAnswer(inv -> {
            inv.getArgument(0, Order.class).setId(100L);
            return 1;
        });
        when(orderItemMapper.insert(any(OrderItem.class))).thenReturn(1);
        when(orderVisitorMapper.insert(any(OrderVisitor.class))).thenReturn(1);
        org.mockito.Mockito.doThrow(new ServiceException("库存不足，下单已回滚"))
                .when(inventoryReservationService).reserve(any(), any());

        ServiceException ex = assertThrows(ServiceException.class, () -> service.confirm(1L, confirmDTO(1)));
        assertTrue(ex.getMessage().contains("库存不足"));
        verify(inventoryReservationService).reserve(any(), any());
    }

    @Test
    @DisplayName("正常下单：建单 + 明细 + 实名证件号加密落库 + 预览单置已确认")
    void confirmCreatesOrderWithEncryptedVisitors() {
        when(orderPreviewMapper.selectOne(any())).thenReturn(validPreview(snapshot("80", 1)));
        when(idempotencyService.claim(any(), any(), any(), any(), any()))
                .thenReturn(idempotencyClaim(true, IdempotencyRecord.STATUS_PROCESSING, null));
        when(orderMapper.selectOne(any())).thenReturn(null);
        when(orderPreviewService.claimValidPreview(any(), any()))
                .thenReturn(validPreview(snapshot("80", 1)));
        when(ticketSessionMapper.selectList(any())).thenReturn(List.of());
        when(ticketTypeMapper.selectById(1L)).thenReturn(ticketType("80"));
        when(orderMapper.insert(any(Order.class))).thenAnswer(inv -> {
            inv.getArgument(0, Order.class).setId(100L);
            return 1;
        });
        when(orderItemMapper.insert(any(OrderItem.class))).thenReturn(1);
        when(orderVisitorMapper.insert(any(OrderVisitor.class))).thenReturn(1);

        Order result = service.confirm(1L, confirmDTO(1));

        assertTrue(result.getOrderNo().startsWith("TK"));
        assertEquals(Order.STATUS_PENDING_PAYMENT, result.getStatus());
        assertEquals(0, new BigDecimal("160").compareTo(result.getTotalAmount()));
        ArgumentCaptor<OrderVisitor> visitorCaptor = ArgumentCaptor.forClass(OrderVisitor.class);
        verify(orderVisitorMapper).insert(visitorCaptor.capture());
        assertNotEquals("440101199001011000", visitorCaptor.getValue().getIdCardNo());
        assertEquals("440101199001011000",
                CryptoUtil.aesDecode(visitorCaptor.getValue().getIdCardNo(), KEY));
        verify(inventoryReservationService).reserve(any(Order.class), any());
        verify(idempotencyService).markDone(88L, 100L);
    }

    // ---------- mockPay / 退改 ----------

    @Test
    @DisplayName("重复支付拦截：非待支付订单 mockPay 抛错")
    void mockPayRejectWrongState() {
        when(orderMapper.selectOne(any())).thenReturn(order(Order.STATUS_PAID, visitDate));
        ServiceException ex = assertThrows(ServiceException.class,
                () -> service.mockPay(1L, "TK2026122100000001", null));
        assertTrue(ex.getMessage().contains("无法支付"));
    }

    @Test
    @DisplayName("已支付订单退款：按档位 50% 计算退款额与手续费，状态置 REFUNDED")
    void refundByTierHalf() {
        Order paid = order(Order.STATUS_PAID, LocalDate.of(2026, 12, 26));
        when(orderMapper.selectOne(any())).thenReturn(paid);
        when(orderItemMapper.selectList(any())).thenReturn(List.of(orderItem()));
        TicketType type = ticketType("80");
        when(ticketTypeMapper.selectById(1L)).thenReturn(type);
        when(refundRuleResolver.refundRate(eq(type), any(), any())).thenReturn(new BigDecimal("0.50"));
        when(orderMapper.selectById(100L)).thenReturn(paid);
        when(orderMapper.transitionStatus(eq(100L), eq(Order.STATUS_PAID),
                eq(Order.STATUS_REFUNDED), any(), any())).thenReturn(1);

        var result = service.cancelOrRefund(1L, "TK2026122100000001", "REFUND", "行程有变");

        assertEquals(Order.STATUS_REFUNDED, result.getOrderStatus());
        assertEquals(0, new BigDecimal("80.00").compareTo(result.getRefundAmount()));
        assertEquals(0, new BigDecimal("80.00").compareTo(result.getFeeAmount()));
        assertTrue(result.getRuleDesc().contains("50%"));
        verify(inventoryReservationService).release(100L, StockReservation.STATUS_CONFIRMED);
    }

    @Test
    @DisplayName("未支付订单取消：免手续费直接取消并释放库存")
    void cancelPendingOrderFree() {
        Order pending = order(Order.STATUS_PENDING_PAYMENT, visitDate);
        when(orderMapper.selectOne(any())).thenReturn(pending);
        when(orderMapper.selectById(100L)).thenReturn(pending);
        when(orderMapper.transitionStatus(eq(100L), eq(Order.STATUS_PENDING_PAYMENT),
                eq(Order.STATUS_CANCELLED), any(), any())).thenReturn(1);

        var result = service.cancelOrRefund(1L, "TK2026122100000001", "CANCEL", null);

        assertEquals(Order.STATUS_CANCELLED, result.getOrderStatus());
        assertEquals(0, BigDecimal.ZERO.compareTo(result.getFeeAmount()));
        assertEquals(0, BigDecimal.ZERO.compareTo(result.getRefundAmount()));
        verify(refundRuleResolver, never()).refundRate(any(), any(), any());
        verify(inventoryReservationService).release(100L, StockReservation.STATUS_HELD);
    }

    @Test
    @DisplayName("已检票订单不可退款")
    void refundRejectUsedOrder() {
        when(orderMapper.selectOne(any())).thenReturn(order(Order.STATUS_USED, visitDate));
        ServiceException ex = assertThrows(ServiceException.class,
                () -> service.cancelOrRefund(1L, "TK2026122100000001", "REFUND", null));
        assertTrue(ex.getMessage().contains("已检票订单不可退"));
    }
}
