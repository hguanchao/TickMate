package com.tickmate.platform.biz.ticket.order.application;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.tickmate.common.core.exception.ServiceException;
import com.tickmate.platform.api.ticket.dto.OrderConfirmDTO;
import com.tickmate.platform.api.ticket.dto.OrderQueryDTO;
import com.tickmate.platform.api.ticket.dto.OrderVO;
import com.tickmate.platform.api.ticket.dto.RefundResultVO;
import com.tickmate.platform.api.ticket.entity.Order;
import com.tickmate.platform.biz.ticket.order.service.IOrderService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 订单应用服务：对 Controller、Agent Tool 和任务入口暴露稳定接口，内部转交给具体 UseCase。
 */
@Service
@RequiredArgsConstructor
public class OrderApplicationService implements IOrderService {

    private final ConfirmOrderUseCase confirmOrderUseCase;
    private final PayOrderUseCase payOrderUseCase;
    private final CancelOrderUseCase cancelOrderUseCase;
    private final RefundOrderUseCase refundOrderUseCase;
    private final OrderQueryUseCase orderQueryUseCase;
    private final TimeoutOrderUseCase timeoutOrderUseCase;

    @Override
    public OrderVO confirm(Long userId, OrderConfirmDTO dto) {
        Order order = confirmOrderUseCase.execute(userId, dto);
        return orderQueryUseCase.detail(userId, order.getOrderNo());
    }

    @Override
    public Order mockPay(Long userId, String orderNo, String payType) {
        return payOrderUseCase.execute(userId, orderNo, payType);
    }

    @Override
    public RefundResultVO cancelOrRefund(Long userId, String orderNo, String action, String reason) {
        if ("CANCEL".equalsIgnoreCase(action)) {
            return cancelOrderUseCase.execute(userId, orderNo);
        }
        if ("REFUND".equalsIgnoreCase(action)) {
            return refundOrderUseCase.execute(userId, orderNo);
        }
        throw new ServiceException("不支持的退改动作：" + action + "（仅 CANCEL/REFUND）");
    }

    @Override
    public IPage<OrderVO> pageList(Long userId, OrderQueryDTO query) {
        return orderQueryUseCase.page(userId, query);
    }

    @Override
    public OrderVO detail(Long userId, String orderNo) {
        return orderQueryUseCase.detail(userId, orderNo);
    }

    @Override
    public int closeTimeoutOrders() {
        return timeoutOrderUseCase.execute();
    }

    @Override
    public Order requireOwnedOrder(Long userId, String orderNo) {
        return orderQueryUseCase.requireOwned(userId, orderNo);
    }

    @Override
    public List<OrderVO.PreviewItem> itemsOf(Long orderId) {
        return orderQueryUseCase.itemsOf(orderId);
    }
}
