package com.tickmate.platform.biz.ticket.order.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.tickmate.platform.api.ticket.dto.OrderConfirmDTO;
import com.tickmate.platform.api.ticket.dto.OrderQueryDTO;
import com.tickmate.platform.api.ticket.dto.OrderVO;
import com.tickmate.platform.api.ticket.dto.RefundResultVO;
import com.tickmate.platform.api.ticket.entity.Order;

import java.util.List;

/**
 * 订单服务（HITL 第二/三段：确认下单 + 支付 + 退改，ADR-004）
 *
 * <p>通俗说明：confirm 由前端确认按钮直调（不经模型），事务内完成"幂等校验 →
 * 预览快照重算比对 → 行锁扣库存 → 建单"；支付为模拟接口；退改按规则引擎算费；
 * 15 分钟未支付由定时任务自动关闭并释放库存。</p>
 *
 * @author hguanchao
 */
public interface IOrderService {

    /** 未支付订单自动关闭时长（分钟） */
    int PAYMENT_TIMEOUT_MINUTES = 15;

    /**
     * 确认下单：幂等键重放返回原单；服务端按预览快照重算金额一致后才扣库存建单
     *
     * @param userId 用户id
     * @param dto    确认入参（previewId + idempotentKey + 实名游客）
     * @return 订单详情 VO
     */
    OrderVO confirm(Long userId, OrderConfirmDTO dto);

    /**
     * 模拟支付：PENDING_PAYMENT → PAID
     *
     * @param userId  用户id
     * @param orderNo 订单号
     * @param payType 模拟支付方式
     * @return 订单
     */
    Order mockPay(Long userId, String orderNo, String payType);

    /**
     * 退改：CANCEL（未支付取消，免手续费）/ REFUND（按规则引擎算手续费）
     *
     * @param userId  用户id
     * @param orderNo 订单号
     * @param action  动作 CANCEL/REFUND
     * @param reason  原因（可空）
     * @return 退改明细
     */
    RefundResultVO cancelOrRefund(Long userId, String orderNo, String action, String reason);

    /**
     * 本人订单分页（证件号脱敏）
     *
     * @param userId 用户id
     * @param query  查询条件
     * @return 订单分页
     */
    IPage<OrderVO> pageList(Long userId, OrderQueryDTO query);

    /**
     * 订单详情（本人，证件号脱敏）
     *
     * @param userId  用户id
     * @param orderNo 订单号
     * @return 订单详情
     */
    OrderVO detail(Long userId, String orderNo);

    /**
     * 关闭超时未支付订单并释放库存（定时任务调用）
     *
     * @return 关闭的订单数
     */
    int closeTimeoutOrders();

    /**
     * 按 id 取本人订单
     *
     * @param userId  用户id
     * @param orderNo 订单号
     * @return 订单实体
     */
    Order requireOwnedOrder(Long userId, String orderNo);

    /**
     * 查询订单明细与实名游客（内部用）
     *
     * @param orderId 订单id
     * @return 明细列表
     */
    List<OrderVO.PreviewItem> itemsOf(Long orderId);
}
