package com.tickmate.platform.biz.ticket.order.application;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.tickmate.common.core.exception.ServiceException;
import com.tickmate.common.core.utils.StrUtil;
import com.tickmate.platform.api.ticket.dto.OrderQueryDTO;
import com.tickmate.platform.api.ticket.dto.OrderVO;
import com.tickmate.platform.api.ticket.entity.Order;
import com.tickmate.platform.api.ticket.entity.OrderItem;
import com.tickmate.platform.api.ticket.entity.OrderVisitor;
import com.tickmate.platform.biz.ticket.mapper.OrderItemMapper;
import com.tickmate.platform.biz.ticket.mapper.OrderMapper;
import com.tickmate.platform.biz.ticket.mapper.OrderVisitorMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 订单查询用例。
 */
@Service
@RequiredArgsConstructor
public class OrderQueryUseCase {

    private final OrderMapper orderMapper;
    private final OrderItemMapper orderItemMapper;
    private final OrderVisitorMapper orderVisitorMapper;

    public Order requireOwned(Long userId, String orderNo) {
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

    public IPage<OrderVO> page(Long userId, OrderQueryDTO query) {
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

    public OrderVO detail(Long userId, String orderNo) {
        Order order = requireOwned(userId, orderNo);
        return toVO(order, itemsOf(order.getId()));
    }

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

    private OrderVO toVO(Order order, List<OrderVO.PreviewItem> items) {
        List<OrderVisitor> visitors = orderVisitorMapper.selectList(Wrappers.<OrderVisitor>lambdaQuery()
                .eq(OrderVisitor::getOrderId, order.getId()));
        return toVO(order, items, visitors);
    }

    private OrderVO toVO(Order order, List<OrderVO.PreviewItem> items, List<OrderVisitor> visitors) {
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
        vo.setVisitors(visitors.stream().map(OrderVO::visitorDisplay).toList());
        return vo;
    }
}
