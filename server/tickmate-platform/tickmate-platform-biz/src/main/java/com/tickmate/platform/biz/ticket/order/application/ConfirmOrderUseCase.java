package com.tickmate.platform.biz.ticket.order.application;

import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.tickmate.common.core.exception.ServiceException;
import com.tickmate.common.core.utils.CryptoUtil;
import com.tickmate.common.core.utils.JsonUtil;
import com.tickmate.common.core.utils.StrUtil;
import com.tickmate.platform.api.ticket.dto.OrderConfirmDTO;
import com.tickmate.platform.api.ticket.dto.OrderPreviewVO;
import com.tickmate.platform.api.ticket.dto.VisitorInfo;
import com.tickmate.platform.api.ticket.entity.IdempotencyRecord;
import com.tickmate.platform.api.ticket.entity.Order;
import com.tickmate.platform.api.ticket.entity.OrderItem;
import com.tickmate.platform.api.ticket.entity.OrderPreview;
import com.tickmate.platform.api.ticket.entity.OrderVisitor;
import com.tickmate.platform.api.ticket.entity.TicketSession;
import com.tickmate.platform.api.ticket.entity.TicketType;
import com.tickmate.platform.biz.ticket.idempotency.IdempotencyService;
import com.tickmate.platform.biz.ticket.inventory.InventoryReservationService;
import com.tickmate.platform.biz.ticket.mapper.OrderItemMapper;
import com.tickmate.platform.biz.ticket.mapper.OrderMapper;
import com.tickmate.platform.biz.ticket.mapper.OrderPreviewMapper;
import com.tickmate.platform.biz.ticket.mapper.OrderVisitorMapper;
import com.tickmate.platform.biz.ticket.mapper.TicketSessionMapper;
import com.tickmate.platform.biz.ticket.mapper.TicketTypeMapper;
import com.tickmate.platform.biz.ticket.order.service.IOrderPreviewService;
import com.tickmate.platform.biz.ticket.rule.PricingRuleEngine;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * 确认下单用例：完整流程集中在一个事务方法中，按编号步骤从上到下执行。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ConfirmOrderUseCase {

    private static final String ORDER_NO_PREFIX = "TK";
    private static final String IDEMPOTENCY_SCOPE = "ORDER_CONFIRM";

    private final OrderMapper orderMapper;
    private final OrderItemMapper orderItemMapper;
    private final OrderVisitorMapper orderVisitorMapper;
    private final OrderPreviewMapper orderPreviewMapper;
    private final TicketTypeMapper ticketTypeMapper;
    private final TicketSessionMapper ticketSessionMapper;
    private final IOrderPreviewService orderPreviewService;
    private final IdempotencyService idempotencyService;
    private final InventoryReservationService inventoryReservationService;

    @Value("${tickmate.crypto.aes-key:TickMateDemo2026}")
    private String aesKey;

    @Transactional(rollbackFor = Exception.class)
    public Order execute(Long userId, OrderConfirmDTO dto) {
        validateCommand(dto);

        // 1. 读取预览归属信息，为数据库幂等记录确定租户。
        OrderPreview previewRef = loadPreviewReference(userId, dto.getPreviewId());

        // 2. 原子抢占数据库幂等记录，并处理已完成请求的重放。
        IdempotencyService.IdempotencyClaim claim = claimIdempotency(previewRef, userId, dto);
        if (!claim.acquired()) {
            return replayCompletedOrder(claim.record(), userId, dto.getIdempotentKey());
        }

        // 3. 兼容迁移前没有幂等记录的历史订单。
        Order legacyOrder = findLegacyOrder(userId, dto.getIdempotentKey());
        if (legacyOrder != null) {
            idempotencyService.markDone(claim.record().getId(), legacyOrder.getId());
            return legacyOrder;
        }

        // 4. 原子占用预览单，并校验价格快照。
        OrderPreview preview = orderPreviewService.claimValidPreview(dto.getPreviewId(), userId);
        OrderPreviewVO snapshot = parseSnapshot(preview);
        BigDecimal totalAmount = recalculate(snapshot);
        validateSnapshotPrice(snapshot, totalAmount);

        // 5. 校验实名游客信息。
        List<VisitorInfo> visitors = validateVisitors(snapshot, dto.getVisitors());

        // 6. 创建订单、订单明细和实名游客。
        Order order = createOrder(userId, dto, snapshot, totalAmount);
        List<OrderItem> orderItems = createOrderItems(order, snapshot);
        createVisitors(order, visitors);

        // 7. 精确预占库存，每个订单明细都记录实际扣减场次。
        inventoryReservationService.reserve(order, orderItems);

        // 8. 幂等记录指向新订单，事务提交后并发重放可直接返回。
        idempotencyService.markDone(claim.record().getId(), order.getId());
        log.info("订单创建：orderNo={}, user={}, amount={}", order.getOrderNo(), userId, order.getTotalAmount());
        return order;
    }

    private void validateCommand(OrderConfirmDTO dto) {
        if (dto == null || StrUtil.isBlank(dto.getIdempotentKey())) {
            throw new ServiceException("缺少幂等键，请从前端确认卡发起下单");
        }
    }

    private OrderPreview loadPreviewReference(Long userId, String previewId) {
        OrderPreview preview = orderPreviewMapper.selectOne(Wrappers.<OrderPreview>lambdaQuery()
                .eq(OrderPreview::getPreviewId, previewId));
        if (preview == null) {
            throw new ServiceException("预览单不存在：" + previewId);
        }
        if (!preview.getUserId().equals(userId)) {
            throw new ServiceException("无权使用该预览单");
        }
        if (StrUtil.isBlank(preview.getTenantId())) {
            throw new ServiceException("预览单缺少租户信息");
        }
        return preview;
    }

    private IdempotencyService.IdempotencyClaim claimIdempotency(
            OrderPreview preview, Long userId, OrderConfirmDTO dto) {
        String requestHash = CryptoUtil.sha256Encode(JsonUtil.toJson(dto));
        return idempotencyService.claim(
                preview.getTenantId(), userId, IDEMPOTENCY_SCOPE, dto.getIdempotentKey(), requestHash);
    }

    private Order replayCompletedOrder(IdempotencyRecord record, Long userId, String idempotentKey) {
        if (IdempotencyRecord.STATUS_DONE.equals(record.getStatus()) && record.getResourceId() != null) {
            Order replayed = orderMapper.selectById(record.getResourceId());
            if (replayed != null && userId.equals(replayed.getUserId())) {
                log.info("订单幂等命中：idempotentKey={}, orderNo={}",
                        idempotentKey, replayed.getOrderNo());
                return replayed;
            }
        }
        throw new ServiceException("相同幂等请求正在处理中，请稍后重试");
    }

    private Order findLegacyOrder(Long userId, String idempotentKey) {
        return orderMapper.selectOne(Wrappers.<Order>lambdaQuery()
                .eq(Order::getUserId, userId)
                .eq(Order::getIdempotentKey, idempotentKey));
    }

    private OrderPreviewVO parseSnapshot(OrderPreview preview) {
        OrderPreviewVO snapshot = JsonUtil.toBean(preview.getPayload(), OrderPreviewVO.class);
        if (snapshot == null || snapshot.getItems() == null || snapshot.getItems().isEmpty()) {
            throw new ServiceException("预览单快照异常，请重新生成预览");
        }
        return snapshot;
    }

    private void validateSnapshotPrice(OrderPreviewVO snapshot, BigDecimal totalAmount) {
        if (snapshot.getTotalAmount() == null || totalAmount.compareTo(snapshot.getTotalAmount()) != 0) {
            throw new ServiceException("预览价格已变化（原 " + snapshot.getTotalAmount()
                    + "，现 " + totalAmount + "），请重新生成预览后下单");
        }
    }

    private List<VisitorInfo> validateVisitors(OrderPreviewVO snapshot, List<VisitorInfo> input) {
        int required = snapshot.getRequiredVisitorCount() == null ? 0 : snapshot.getRequiredVisitorCount();
        List<VisitorInfo> visitors = input == null ? List.of() : input;
        if (required > 0 && visitors.size() != required) {
            throw new ServiceException("需提供 " + required + " 位游客实名信息，当前 " + visitors.size() + " 位");
        }
        for (VisitorInfo visitor : visitors) {
            if (StrUtil.isBlank(visitor.getName()) || StrUtil.isBlank(visitor.getIdCardNo())) {
                throw new ServiceException("游客姓名与证件号不能为空");
            }
        }
        return visitors;
    }

    private Order createOrder(Long userId, OrderConfirmDTO dto, OrderPreviewVO snapshot, BigDecimal totalAmount) {
        Order order = new Order();
        order.setOrderNo(ORDER_NO_PREFIX + IdWorker.getIdStr());
        order.setUserId(userId);
        order.setScenicId(snapshot.getScenicId());
        order.setScenicName(snapshot.getScenicName());
        order.setVisitDate(LocalDate.parse(snapshot.getVisitDate()));
        order.setTimeSlot(snapshot.getTimeSlot());
        order.setTotalAmount(totalAmount);
        order.setStatus(Order.STATUS_PENDING_PAYMENT);
        order.setChannel(Order.CHANNEL_WEB_CHAT);
        order.setPayType(StrUtil.isBlank(dto.getPayType()) ? "MOCK" : dto.getPayType());
        order.setIdempotentKey(dto.getIdempotentKey());
        order.setPreviewId(dto.getPreviewId());
        if (orderMapper.insert(order) != 1) {
            throw new ServiceException("订单创建失败");
        }
        return order;
    }

    private List<OrderItem> createOrderItems(Order order, OrderPreviewVO snapshot) {
        List<OrderItem> createdItems = new ArrayList<>(snapshot.getItems().size());
        for (OrderPreviewVO.PreviewItem item : snapshot.getItems()) {
            OrderItem orderItem = new OrderItem();
            orderItem.setOrderId(order.getId());
            orderItem.setTicketTypeId(item.getTicketTypeId());
            orderItem.setTicketName(item.getTicketName());
            orderItem.setUnitPrice(item.getUnitPrice());
            orderItem.setQuantity(item.getQuantity());
            orderItem.setSubtotal(item.getSubtotal());
            if (orderItemMapper.insert(orderItem) != 1) {
                throw new ServiceException("订单明细创建失败");
            }
            createdItems.add(orderItem);
        }
        return createdItems;
    }

    private void createVisitors(Order order, List<VisitorInfo> visitors) {
        for (VisitorInfo info : visitors) {
            OrderVisitor visitor = new OrderVisitor();
            visitor.setOrderId(order.getId());
            visitor.setName(info.getName());
            visitor.setIdCardType(StrUtil.isBlank(info.getIdCardType())
                    ? OrderVisitor.ID_CARD : info.getIdCardType());
            visitor.setIdCardNo(CryptoUtil.aesEncode(info.getIdCardNo(), aesKey));
            visitor.setVisitorType(info.getVisitorType());
            if (orderVisitorMapper.insert(visitor) != 1) {
                throw new ServiceException("订单实名游客信息创建失败");
            }
        }
    }

    private BigDecimal recalculate(OrderPreviewVO snapshot) {
        LocalDate visitDate = LocalDate.parse(snapshot.getVisitDate());
        List<TicketSession> sessions = ticketSessionMapper.selectList(Wrappers.<TicketSession>lambdaQuery()
                .eq(TicketSession::getScenicId, snapshot.getScenicId())
                .eq(TicketSession::getVisitDate, visitDate)
                .eq(TicketSession::getStatus, 1));
        boolean holiday = PricingRuleEngine.isHolidayPrice(sessions, visitDate);
        BigDecimal total = BigDecimal.ZERO;
        for (OrderPreviewVO.PreviewItem item : snapshot.getItems()) {
            TicketType ticketType = ticketTypeMapper.selectById(item.getTicketTypeId());
            if (ticketType == null || !Integer.valueOf(1).equals(ticketType.getStatus())) {
                throw new ServiceException("票种[" + item.getTicketName() + "]已下架，请重新生成预览");
            }
            BigDecimal unitPrice = PricingRuleEngine.resolveDailyPrice(ticketType, holiday);
            total = total.add(unitPrice.multiply(BigDecimal.valueOf(item.getQuantity())));
        }
        return total;
    }
}
