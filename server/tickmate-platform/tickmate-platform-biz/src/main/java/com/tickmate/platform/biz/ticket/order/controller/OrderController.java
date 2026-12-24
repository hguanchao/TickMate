package com.tickmate.platform.biz.ticket.order.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.tickmate.common.core.http.R;
import com.tickmate.common.security.utils.AuthUtil;
import com.tickmate.platform.api.ticket.dto.OrderConfirmDTO;
import com.tickmate.platform.api.ticket.dto.OrderPreviewDTO;
import com.tickmate.platform.api.ticket.dto.OrderPreviewVO;
import com.tickmate.platform.api.ticket.dto.OrderQueryDTO;
import com.tickmate.platform.api.ticket.dto.OrderVO;
import com.tickmate.platform.api.ticket.dto.RefundResultVO;
import com.tickmate.platform.api.ticket.entity.Order;
import com.tickmate.platform.biz.ticket.order.service.IOrderPreviewService;
import com.tickmate.platform.biz.ticket.order.service.IOrderService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 订单接口（C 端：前端确认按钮直调，需求文档 9.2）
 *
 * <p>confirm 是 HITL 第二段：用户在前端预览卡点击"确认下单"后直调本接口，
 * 不经过模型（ADR-004）；mockPay/refund 同为 REST 直调。</p>
 *
 * @author hguanchao
 */
@RestController
@RequestMapping("/api/order")
@RequiredArgsConstructor
public class OrderController {

    private final IOrderPreviewService orderPreviewService;
    private final IOrderService orderService;

    /**
     * 生成订单预览卡（HITL 第一段，前端在对话侧引导后也可直调）
     *
     * @param dto 预览入参
     * @return 预览卡
     */
    @PostMapping("/preview")
    public R<OrderPreviewVO> preview(@RequestBody OrderPreviewDTO dto) {
        Long userId = AuthUtil.getUserId();
        return R.data(orderPreviewService.preview(userId, dto));
    }

    /**
     * 确认下单（幂等：同 idempotentKey 重放返回原单）
     *
     * @param dto 确认入参
     * @return 订单 VO
     */
    @PostMapping("/confirm")
    public R<OrderVO> confirm(@RequestBody OrderConfirmDTO dto) {
        Long userId = AuthUtil.getUserId();
        Order order = orderService.confirm(userId, dto);
        return R.data(orderService.detail(userId, order.getOrderNo()));
    }

    /**
     * 模拟支付（PENDING_PAYMENT → PAID）
     *
     * @param orderNo 订单号
     * @param payType 模拟支付方式，可空
     * @return 订单 VO
     */
    @PostMapping("/mockPay")
    public R<OrderVO> mockPay(@RequestParam String orderNo,
                              @RequestParam(required = false) String payType) {
        Long userId = AuthUtil.getUserId();
        orderService.mockPay(userId, orderNo, payType);
        return R.data(orderService.detail(userId, orderNo));
    }

    /**
     * 本人订单分页
     *
     * @param query 查询条件
     * @return 分页
     */
    @PostMapping("/pageList")
    public R<IPage<OrderVO>> pageList(@RequestBody OrderQueryDTO query) {
        Long userId = AuthUtil.getUserId();
        return R.data(orderService.pageList(userId, query));
    }

    /**
     * 退改（CANCEL/REFUND，走规则引擎）
     *
     * @param orderNo 订单号
     * @param action  动作
     * @param reason  原因，可空
     * @return 退改明细
     */
    @PostMapping("/{orderNo}/refund")
    public R<RefundResultVO> refund(@PathVariable String orderNo,
                                    @RequestParam String action,
                                    @RequestParam(required = false) String reason) {
        Long userId = AuthUtil.getUserId();
        return R.data(orderService.cancelOrRefund(userId, orderNo, action, reason));
    }

    /**
     * 订单详情
     *
     * @param orderNo 订单号
     * @return 订单 VO
     */
    @GetMapping("/{orderNo}")
    public R<OrderVO> detail(@PathVariable String orderNo) {
        Long userId = AuthUtil.getUserId();
        return R.data(orderService.detail(userId, orderNo));
    }
}
