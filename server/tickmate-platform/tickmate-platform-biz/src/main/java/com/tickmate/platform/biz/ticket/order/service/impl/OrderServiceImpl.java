package com.tickmate.platform.biz.ticket.order.service.impl;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.tickmate.common.core.exception.ServiceException;
import com.tickmate.common.core.utils.CryptoUtil;
import com.tickmate.common.core.utils.JsonUtil;
import com.tickmate.common.core.utils.StrUtil;
import com.tickmate.platform.api.ticket.dto.OrderConfirmDTO;
import com.tickmate.platform.api.ticket.dto.OrderPreviewVO;
import com.tickmate.platform.api.ticket.dto.OrderQueryDTO;
import com.tickmate.platform.api.ticket.dto.OrderVO;
import com.tickmate.platform.api.ticket.dto.RefundResultVO;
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
import com.tickmate.platform.biz.ticket.order.service.IOrderService;
import com.tickmate.platform.biz.ticket.rule.PricingRuleEngine;
import com.tickmate.platform.biz.ticket.rule.RefundRuleResolver;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 订单服务实现（数据库幂等 + 预览单原子占用 + 精确库存预占 + 状态机 CAS + 退改规则）
 *
 * <p>confirm 在一个数据库事务内完成幂等抢占、预览单原子占用、价格重算、订单创建和精确场次预占。
 * 支付、取消、退款和超时全部使用带旧状态条件的原子更新；库存释放只按预占流水回滚原场次。</p>
 *
 * @author hguanchao
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class OrderServiceImpl implements IOrderService {

    /** 订单号前缀 */
    private static final String ORDER_NO_PREFIX = "TK";

    /** 退款动作：取消未支付订单 */
    private static final String ACTION_CANCEL = "CANCEL";

    /** 退款动作：退已支付订单 */
    private static final String ACTION_REFUND = "REFUND";

    private final OrderMapper orderMapper;
    private final OrderItemMapper orderItemMapper;
    private final OrderVisitorMapper orderVisitorMapper;
    private final OrderPreviewMapper orderPreviewMapper;
    private final TicketTypeMapper ticketTypeMapper;
    private final TicketSessionMapper ticketSessionMapper;
    private final IOrderPreviewService orderPreviewService;
    private final RefundRuleResolver refundRuleResolver;
    private final IdempotencyService idempotencyService;
    private final InventoryReservationService inventoryReservationService;
    private final OrderTimeoutProcessor orderTimeoutProcessor;

    /** 证件号 AES 加密密钥（16 字符，演示环境默认值，生产经环境变量注入） */
    @Value("${tickmate.crypto.aes-key:TickMateDemo2026}")
    private String aesKey;

    /**
     * 确认下单
     *
     * @param userId 用户id
     * @param dto    确认入参
     * @return 订单
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public Order confirm(Long userId, OrderConfirmDTO dto) {
        if (dto == null || StrUtil.isBlank(dto.getIdempotentKey())) {
            throw new ServiceException("缺少幂等键，请从前端确认卡发起下单");
        }
        OrderPreview previewRef = orderPreviewMapper.selectOne(Wrappers.<OrderPreview>lambdaQuery()
                .eq(OrderPreview::getPreviewId, dto.getPreviewId()));
        if (previewRef == null) {
            throw new ServiceException("预览单不存在：" + dto.getPreviewId());
        }
        if (!previewRef.getUserId().equals(userId)) {
            throw new ServiceException("无权使用该预览单");
        }
        if (StrUtil.isBlank(previewRef.getTenantId())) {
            throw new ServiceException("预览单缺少租户信息");
        }

        // 1. 数据库幂等抢占：同键并发只有一个事务获得执行权。
        String requestHash = CryptoUtil.sha256Encode(JsonUtil.toJson(dto));
        IdempotencyService.IdempotencyClaim claim = idempotencyService.claim(
                previewRef.getTenantId(), userId, "ORDER_CONFIRM", dto.getIdempotentKey(), requestHash);
        if (!claim.acquired()) {
            IdempotencyRecord record = claim.record();
            if (IdempotencyRecord.STATUS_DONE.equals(record.getStatus()) && record.getResourceId() != null) {
                Order replayed = orderMapper.selectById(record.getResourceId());
                if (replayed != null && userId.equals(replayed.getUserId())) {
                    log.info("订单幂等命中：idempotentKey={}, orderNo={}",
                            dto.getIdempotentKey(), replayed.getOrderNo());
                    return replayed;
                }
            }
            throw new ServiceException("相同幂等请求正在处理中，请稍后重试");
        }

        // 2. 兼容迁移前的历史订单：没有幂等记录时按用户和幂等键找回原单。
        Order legacy = findByIdempotentKey(userId, dto.getIdempotentKey());
        if (legacy != null) {
            idempotencyService.markDone(claim.record().getId(), legacy.getId());
            return legacy;
        }

        // 3. 原子占用预览单，保证同一预览单最多生成一笔订单。
        OrderPreview preview = orderPreviewService.claimValidPreview(dto.getPreviewId(), userId);
        OrderPreviewVO snapshot = JsonUtil.toBean(preview.getPayload(), OrderPreviewVO.class);
        if (snapshot == null || snapshot.getItems() == null || snapshot.getItems().isEmpty()) {
            throw new ServiceException("预览单快照异常，请重新生成预览");
        }

        // 4. 服务端重算比对（防预览后价格变动或参数篡改，ADR-004）
        BigDecimal recalculated = recalculate(snapshot, userId);
        if (snapshot.getTotalAmount() == null || recalculated.compareTo(snapshot.getTotalAmount()) != 0) {
            throw new ServiceException("预览价格已变化（原 " + snapshot.getTotalAmount() + "，现 " + recalculated
                    + "），请重新生成预览后下单");
        }

        // 5. 实名信息校验：数量与预览卡要求一致、证件号非空
        int required = snapshot.getRequiredVisitorCount() == null ? 0 : snapshot.getRequiredVisitorCount();
        List<VisitorInfo> visitors = dto.getVisitors() == null ? List.of() : dto.getVisitors();
        if (required > 0 && visitors.size() != required) {
            throw new ServiceException("需提供 " + required + " 位游客实名信息，当前 " + visitors.size() + " 位");
        }
        for (VisitorInfo visitor : visitors) {
            if (StrUtil.isBlank(visitor.getName()) || StrUtil.isBlank(visitor.getIdCardNo())) {
                throw new ServiceException("游客姓名与证件号不能为空");
            }
        }

        // 6. 建订单 + 明细 + 实名游客
        Order order = new Order();
        order.setOrderNo(ORDER_NO_PREFIX + IdWorker.getIdStr());
        order.setUserId(userId);
        order.setScenicId(snapshot.getScenicId());
        order.setScenicName(snapshot.getScenicName());
        order.setVisitDate(LocalDate.parse(snapshot.getVisitDate()));
        order.setTimeSlot(snapshot.getTimeSlot());
        order.setTotalAmount(recalculated);
        order.setStatus(Order.STATUS_PENDING_PAYMENT);
        order.setChannel(Order.CHANNEL_WEB_CHAT);
        order.setPayType(StrUtil.isBlank(dto.getPayType()) ? "MOCK" : dto.getPayType());
        order.setIdempotentKey(dto.getIdempotentKey());
        order.setPreviewId(dto.getPreviewId());
        if (orderMapper.insert(order) != 1) {
            throw new ServiceException("订单创建失败");
        }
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
        for (int i = 0; i < visitors.size(); i++) {
            VisitorInfo info = visitors.get(i);
            OrderVisitor visitor = new OrderVisitor();
            visitor.setOrderId(order.getId());
            visitor.setName(info.getName());
            visitor.setIdCardType(StrUtil.isBlank(info.getIdCardType()) ? OrderVisitor.ID_CARD : info.getIdCardType());
            visitor.setIdCardNo(CryptoUtil.aesEncode(info.getIdCardNo(), aesKey));
            visitor.setVisitorType(info.getVisitorType());
            if (orderVisitorMapper.insert(visitor) != 1) {
                throw new ServiceException("订单实名游客信息创建失败");
            }
        }

        // 7. 精确扣减库存并记录每个订单明细对应的场次预占。
        inventoryReservationService.reserve(order, createdItems);

        // 8. 幂等记录指向已创建订单，提交后并发重放可直接返回原单。
        idempotencyService.markDone(claim.record().getId(), order.getId());
        log.info("订单创建：orderNo={}, user={}, amount={}", order.getOrderNo(), userId, order.getTotalAmount());
        return order;
    }

    /**
     * 模拟支付
     *
     * @param userId  用户id
     * @param orderNo 订单号
     * @param payType 模拟支付方式
     * @return 订单
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public Order mockPay(Long userId, String orderNo, String payType) {
        Order order = requireOwnedOrder(userId, orderNo);
        if (!Order.STATUS_PENDING_PAYMENT.equals(order.getStatus())) {
            throw new ServiceException("订单状态为 " + order.getStatus() + "，无法支付");
        }
        String actualPayType = StrUtil.isBlank(payType) ? "MOCK" : payType;
        if (orderMapper.transitionStatus(order.getId(), Order.STATUS_PENDING_PAYMENT,
                Order.STATUS_PAID, actualPayType, new Date()) != 1) {
            Order latest = orderMapper.selectById(order.getId());
            throw new ServiceException("订单状态已变化（当前 " + (latest == null ? "不存在" : latest.getStatus())
                    + "），无法支付");
        }
        inventoryReservationService.confirmReservations(order.getId());
        order.setStatus(Order.STATUS_PAID);
        order.setPayType(actualPayType);
        log.info("订单模拟支付完成：orderNo={}", orderNo);
        return order;
    }

    /**
     * 退改
     *
     * @param userId  用户id
     * @param orderNo 订单号
     * @param action  动作
     * @param reason  原因
     * @return 退改明细
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public RefundResultVO cancelOrRefund(Long userId, String orderNo, String action, String reason) {
        Order order = requireOwnedOrder(userId, orderNo);
        if (ACTION_CANCEL.equalsIgnoreCase(action)) {
            return doCancel(order);
        }
        if (ACTION_REFUND.equalsIgnoreCase(action)) {
            return doRefund(order);
        }
        throw new ServiceException("不支持的退改动作：" + action + "（仅 CANCEL/REFUND）");
    }

    /**
     * 取消未支付订单：免手续费，直接回滚库存
     *
     * @param order 订单
     * @return 退改明细
     */
    private RefundResultVO doCancel(Order order) {
        if (!Order.STATUS_PENDING_PAYMENT.equals(order.getStatus())) {
            throw new ServiceException("仅待支付订单可取消，当前状态 " + order.getStatus());
        }
        if (orderMapper.transitionStatus(order.getId(), Order.STATUS_PENDING_PAYMENT,
                Order.STATUS_CANCELLED, null, null) != 1) {
            Order latest = orderMapper.selectById(order.getId());
            throw new ServiceException("订单状态已变化（当前 " + (latest == null ? "不存在" : latest.getStatus())
                    + "），无法取消");
        }
        inventoryReservationService.release(order.getId(), StockReservation.STATUS_HELD);
        order.setStatus(Order.STATUS_CANCELLED);
        RefundResultVO result = new RefundResultVO();
        result.setOrderNo(order.getOrderNo());
        result.setAction(ACTION_CANCEL);
        result.setOrderStatus(Order.STATUS_CANCELLED);
        result.setOriginAmount(order.getTotalAmount());
        result.setFeeAmount(BigDecimal.ZERO);
        result.setRefundAmount(BigDecimal.ZERO);
        result.setRuleDesc("未支付订单取消，不产生费用，库存已释放");
        return result;
    }

    /**
     * 退已支付订单：按 ts_refund_rule 档位逐明细计算手续费
     *
     * @param order 订单
     * @return 退改明细
     */
    private RefundResultVO doRefund(Order order) {
        if (!Order.STATUS_PAID.equals(order.getStatus())) {
            throw new ServiceException("仅已支付订单可退款，当前状态 " + order.getStatus()
                    + (Order.STATUS_USED.equals(order.getStatus()) ? "（已检票订单不可退）" : ""));
        }
        LocalDate today = LocalDate.now();
        BigDecimal origin = BigDecimal.ZERO;
        BigDecimal refund = BigDecimal.ZERO;
        List<String> rules = new ArrayList<>();
        List<OrderItem> items = orderItemMapper.selectList(Wrappers.<OrderItem>lambdaQuery()
                .eq(OrderItem::getOrderId, order.getId()));
        for (OrderItem item : items) {
            TicketType ticketType = ticketTypeMapper.selectById(item.getTicketTypeId());
            BigDecimal itemOrigin = item.getSubtotal();
            BigDecimal rate = ticketType == null ? BigDecimal.ZERO
                    : refundRuleResolver.refundRate(ticketType, order.getVisitDate(), today);
            origin = origin.add(itemOrigin);
            refund = refund.add(itemOrigin.multiply(rate));
            rules.add(item.getTicketName() + "：退 " + rate.multiply(BigDecimal.valueOf(100))
                    .stripTrailingZeros().toPlainString() + "%");
        }
        refund = refund.setScale(2, java.math.RoundingMode.HALF_UP);
        if (orderMapper.transitionStatus(order.getId(), Order.STATUS_PAID,
                Order.STATUS_REFUNDED, null, null) != 1) {
            Order latest = orderMapper.selectById(order.getId());
            throw new ServiceException("订单状态已变化（当前 " + (latest == null ? "不存在" : latest.getStatus())
                    + "），无法退款");
        }
        inventoryReservationService.release(order.getId(), StockReservation.STATUS_CONFIRMED);
        order.setStatus(Order.STATUS_REFUNDED);
        RefundResultVO result = new RefundResultVO();
        result.setOrderNo(order.getOrderNo());
        result.setAction(ACTION_REFUND);
        result.setOrderStatus(Order.STATUS_REFUNDED);
        result.setOriginAmount(origin);
        result.setFeeAmount(origin.subtract(refund));
        result.setRefundAmount(refund);
        result.setRuleDesc(String.join("；", rules) + "；库存已释放");
        log.info("订单退款完成：orderNo={}, refund={}", order.getOrderNo(), refund);
        return result;
    }

    /**
     * 本人订单分页
     *
     * @param userId 用户id
     * @param query  查询条件
     * @return 订单分页
     */
    @Override
    public IPage<OrderVO> pageList(Long userId, OrderQueryDTO query) {
        int current = query.getPage() == null || query.getPage() < 1 ? 1 : query.getPage();
        int size = query.getSize() == null || query.getSize() < 1 ? 10 : query.getSize();
        IPage<Order> page = orderMapper.selectPage(new Page<>(current, size),
                Wrappers.<Order>lambdaQuery()
                        .eq(Order::getUserId, userId)
                        .eq(StrUtil.isNotBlank(query.getStatus()), Order::getStatus, query.getStatus())
                        .orderByDesc(Order::getCreateTime));
        List<Order> orders = page.getRecords();
        if (orders.isEmpty()) {
            return new Page<>(page.getCurrent(), page.getSize(), page.getTotal());
        }
        List<Long> orderIds = orders.stream().map(Order::getId).toList();
        Map<Long, List<OrderItem>> itemsByOrder = orderItemMapper.selectList(
                        Wrappers.<OrderItem>lambdaQuery().in(OrderItem::getOrderId, orderIds))
                .stream()
                .collect(Collectors.groupingBy(OrderItem::getOrderId));
        Map<Long, List<OrderVisitor>> visitorsByOrder = orderVisitorMapper.selectList(
                        Wrappers.<OrderVisitor>lambdaQuery().in(OrderVisitor::getOrderId, orderIds))
                .stream()
                .collect(Collectors.groupingBy(OrderVisitor::getOrderId));
        List<OrderVO> records = orders.stream()
                .map(order -> toVO(order,
                        toItemVOs(itemsByOrder.getOrDefault(order.getId(), List.of())),
                        visitorsByOrder.getOrDefault(order.getId(), List.of())))
                .toList();
        Page<OrderVO> result = new Page<>(page.getCurrent(), page.getSize(), page.getTotal());
        result.setRecords(records);
        return result;
    }

    /**
     * 订单详情
     *
     * @param userId  用户id
     * @param orderNo 订单号
     * @return 订单详情
     */
    @Override
    public OrderVO detail(Long userId, String orderNo) {
        Order order = requireOwnedOrder(userId, orderNo);
        return toVO(order, itemsOf(order.getId()));
    }

    /**
     * 关闭超时未支付订单：置 TIMEOUT 并释放库存
     *
     * @return 关闭的订单数
     */
    @Override
    public int closeTimeoutOrders() {
        Date deadline = Date.from(LocalDateTime.now().minusMinutes(PAYMENT_TIMEOUT_MINUTES)
                .atZone(ZoneId.systemDefault()).toInstant());
        List<Order> timeout = orderMapper.selectList(Wrappers.<Order>lambdaQuery()
                .eq(Order::getStatus, Order.STATUS_PENDING_PAYMENT)
                .lt(Order::getCreateTime, deadline)
                .last("limit 100"));
        int closed = 0;
        for (Order order : timeout) {
            if (orderTimeoutProcessor.timeoutOrder(order.getId())) {
                closed++;
                log.info("订单支付超时关闭：orderNo={}", order.getOrderNo());
            }
        }
        return closed;
    }

    /**
     * 按订单号取本人订单
     *
     * @param userId  用户id
     * @param orderNo 订单号
     * @return 订单实体
     */
    @Override
    public Order requireOwnedOrder(Long userId, String orderNo) {
        if (StrUtil.isBlank(orderNo)) {
            throw new ServiceException("订单号不能为空");
        }
        Order order = orderMapper.selectOne(Wrappers.<Order>lambdaQuery()
                .eq(Order::getOrderNo, orderNo));
        if (order == null) {
            throw new ServiceException("订单不存在：" + orderNo);
        }
        if (!order.getUserId().equals(userId)) {
            throw new ServiceException("无权操作该订单");
        }
        return order;
    }

    /**
     * 查询订单明细
     *
     * @param orderId 订单id
     * @return 明细列表
     */
    @Override
    public List<OrderVO.PreviewItem> itemsOf(Long orderId) {
        List<OrderItem> items = orderItemMapper.selectList(Wrappers.<OrderItem>lambdaQuery()
                .eq(OrderItem::getOrderId, orderId));
        return toItemVOs(items);
    }

    private List<OrderVO.PreviewItem> toItemVOs(List<OrderItem> items) {
        List<OrderVO.PreviewItem> result = new ArrayList<>(items.size());
        for (OrderItem item : items) {
            OrderVO.PreviewItem vo = new OrderVO.PreviewItem();
            vo.setTicketTypeId(item.getTicketTypeId());
            vo.setTicketName(item.getTicketName());
            vo.setUnitPrice(item.getUnitPrice());
            vo.setQuantity(item.getQuantity());
            vo.setSubtotal(item.getSubtotal());
            result.add(vo);
        }
        return result;
    }

    /**
     * 按幂等键查订单（同租户）
     *
     * @param idempotentKey 幂等键
     * @return 命中的订单或 null
     */
    private Order findByIdempotentKey(Long userId, String idempotentKey) {
        return orderMapper.selectOne(Wrappers.<Order>lambdaQuery()
                .eq(Order::getUserId, userId)
                .eq(Order::getIdempotentKey, idempotentKey));
    }

    /**
     * 按预览快照重算总额（价格唯一来源：规则引擎；节假日档位按场次打标/日历重新判定）
     *
     * @param snapshot 预览快照
     * @param userId   用户id
     * @return 重算总额
     */
    private BigDecimal recalculate(OrderPreviewVO snapshot, Long userId) {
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

    /**
     * 实体转 VO（证件号脱敏）
     *
     * @param order 订单
     * @param items 明细
     * @return VO
     */
    private OrderVO toVO(Order order, List<OrderVO.PreviewItem> items) {
        List<OrderVisitor> visitorList = orderVisitorMapper.selectList(Wrappers.<OrderVisitor>lambdaQuery()
                .eq(OrderVisitor::getOrderId, order.getId()));
        return toVO(order, items, visitorList);
    }

    private OrderVO toVO(Order order, List<OrderVO.PreviewItem> items, List<OrderVisitor> visitorList) {
        OrderVO vo = new OrderVO();
        vo.setOrderNo(order.getOrderNo());
        vo.setScenicName(order.getScenicName());
        vo.setVisitDate(order.getVisitDate());
        vo.setTimeSlot(order.getTimeSlot());
        vo.setTotalAmount(order.getTotalAmount());
        vo.setStatus(order.getStatus());
        vo.setChannel(order.getChannel());
        vo.setPayTime(order.getPayTime());
        vo.setCreateTime(order.getCreateTime());
        vo.setItems(items);
        List<String> visitors = new ArrayList<>(visitorList.size());
        for (OrderVisitor visitor : visitorList) {
            visitors.add(OrderVO.visitorDisplay(visitor));
        }
        vo.setVisitors(visitors);
        return vo;
    }
}
