package com.tickmate.platform.biz.ticket.agent.tool;

import com.tickmate.common.core.exception.ServiceException;
import com.tickmate.common.core.utils.JsonUtil;
import com.tickmate.common.security.utils.AuthUtil;
import com.tickmate.platform.api.ticket.dto.OrderPreviewDTO;
import com.tickmate.platform.api.ticket.dto.OrderPreviewVO;
import com.tickmate.platform.api.ticket.dto.OrderQueryDTO;
import com.tickmate.platform.api.ticket.dto.OrderVO;
import com.tickmate.platform.api.ticket.dto.RefundResultVO;
import com.tickmate.platform.api.ticket.dto.TicketComboInput;
import com.tickmate.platform.biz.ticket.order.service.IOrderPreviewService;
import com.tickmate.platform.biz.ticket.order.service.IOrderService;
import com.tickmate.platform.biz.ticket.trace.ChatTraceContext;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 订单工具集：暴露给智能票务 Agent 的下单预览/退改/订单查询能力（需求文档 5.2，M3 上线）
 *
 * <p>通俗说明：HITL 三段式的模型侧只有 preview_order（生成预览卡）——真正的确认下单
 * 由用户在前端点按钮直调 REST（服务端重算校验），模型永远无法自行扣款（ADR-004）。
 * 预览卡在工具层记录进会话上下文，由会话服务通过 SSE card 事件下发前端。</p>
 *
 * @author hguanchao
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class OrderTools {

    /** 工具名：订单预览 */
    public static final String TOOL_PREVIEW = "preview_order";

    /** 工具名：退改 */
    public static final String TOOL_REFUND = "cancel_or_refund";

    /** 工具名：本人订单查询 */
    public static final String TOOL_MY_ORDERS = "get_my_orders";

    /** 卡片类型：订单预览卡 */
    public static final String CARD_PREVIEW_ORDER = "PREVIEW_ORDER";

    private final IOrderPreviewService orderPreviewService;
    private final IOrderService orderService;

    /**
     * 订单预览：生成预览卡（金额明细 + 退改摘要 + 所需实名数量）
     *
     * @param scenicId     景区id（来自查询工具返回）
     * @param visitDate    游玩日期 yyyy-MM-dd
     * @param timeSlot     场次时段，可空
     * @param ticketCombos 票种组合（票种id × 数量）
     * @return 统一响应 JSON（data 为预览卡）
     */
    @Tool(name = "preview_order",
            description = "生成订单预览卡（票种明细、总价、退改规则、所需实名游客数量）。"
                    + "金额以此返回为准；生成后告知用户在前端确认下单，不得替用户确认")
    public String previewOrder(
            @ToolParam(description = "景区id") Long scenicId,
            @ToolParam(description = "游玩日期，格式 yyyy-MM-dd") String visitDate,
            @ToolParam(description = "场次时段（上午/下午/全天/具体时段），不确定时传空") String timeSlot,
            @ToolParam(description = "票种组合列表，每项含 ticketTypeId 与 quantity") List<TicketComboInput> ticketCombos) {
        Long userId = AuthUtil.getUserId();
        if (userId == null) {
            return degraded(TOOL_PREVIEW, "请先登录后再下单");
        }
        try {
            OrderPreviewDTO dto = new OrderPreviewDTO();
            dto.setScenicId(scenicId);
            dto.setVisitDate(visitDate);
            dto.setTimeSlot(timeSlot);
            dto.setTicketCombos(ticketCombos);
            OrderPreviewVO vo = orderPreviewService.preview(userId, dto);
            // 记录会话卡片：回答结束后由会话服务经 SSE card 事件下发前端
            ChatTraceContext.recordCard(CARD_PREVIEW_ORDER, vo);
            return JsonUtil.toJson(payload(TOOL_PREVIEW, "预览卡由服务端生成，确认下单请用户在前端点击确认按钮",
                    false, vo, List.of()));
        } catch (ServiceException e) {
            return degraded(TOOL_PREVIEW, e.getMessage() == null ? "预览失败" : e.getMessage());
        }
    }

    /**
     * 退改：未支付取消（免手续费）或已支付退款（按规则档位计手续费）
     *
     * @param orderNo 订单号
     * @param action  动作 CANCEL/REFUND
     * @param reason  原因，可空
     * @return 统一响应 JSON（data 为退款明细）
     */
    @Tool(name = "cancel_or_refund",
            description = "对本人订单发起取消（未支付，免手续费）或退款（已支付，手续费由规则引擎按档位计算）。"
                    + "退款金额以此返回为准，执行前先向用户复述明细并确认")
    public String cancelOrRefund(
            @ToolParam(description = "订单号，如 TK2026122112345678") String orderNo,
            @ToolParam(description = "动作：CANCEL=取消未支付订单 REFUND=退已支付订单") String action,
            @ToolParam(description = "退改原因，可空") String reason) {
        Long userId = AuthUtil.getUserId();
        if (userId == null) {
            return degraded(TOOL_REFUND, "请先登录后再操作订单");
        }
        try {
            RefundResultVO vo = orderService.cancelOrRefund(userId, orderNo, action, reason);
            return JsonUtil.toJson(payload(TOOL_REFUND, "退改金额由规则引擎按档位计算（ADR-005）",
                    false, vo, List.of()));
        } catch (ServiceException e) {
            return degraded(TOOL_REFUND, e.getMessage() == null ? "退改失败" : e.getMessage());
        }
    }

    /**
     * 查询本人订单
     *
     * @param status 状态筛选，可空
     * @param page   页码
     * @param size   每页数量
     * @return 统一响应 JSON（data 为订单列表）
     */
    @Tool(name = "get_my_orders",
            description = "查询当前用户的订单列表（仅本人），可按状态筛选。订单状态以返回为准")
    public String getMyOrders(
            @ToolParam(description = "订单状态筛选（PENDING_PAYMENT/PAID/USED/CANCELLED/REFUNDED/TIMEOUT），可空") String status,
            @ToolParam(description = "页码，默认 1") Integer page,
            @ToolParam(description = "每页数量，默认 10") Integer size) {
        Long userId = AuthUtil.getUserId();
        if (userId == null) {
            return degraded(TOOL_MY_ORDERS, "请先登录后再查询订单");
        }
        try {
            OrderQueryDTO query = new OrderQueryDTO();
            query.setStatus(status);
            query.setPage(page);
            query.setSize(size);
            List<OrderVO> orders = orderService.pageList(userId, query).getRecords();
            return JsonUtil.toJson(payload(TOOL_MY_ORDERS, "仅返回当前登录用户本人的订单",
                    false, orders, List.of()));
        } catch (ServiceException e) {
            return degraded(TOOL_MY_ORDERS, e.getMessage() == null ? "订单查询失败" : e.getMessage());
        }
    }

    /**
     * 组装统一响应结构（与 ScenicTicketTools 同构）
     *
     * @param tool       工具名
     * @param disclaimer 数据说明
     * @param degraded   是否降级
     * @param data       业务数据
     * @param citations  引用
     * @return 有序 Map
     */
    private Map<String, Object> payload(String tool, String disclaimer, boolean degraded,
                                        Object data, List<Map<String, String>> citations) {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("tool", tool);
        payload.put("dataSource", "mock");
        payload.put("disclaimer", disclaimer);
        payload.put("degraded", degraded);
        payload.put("data", data);
        payload.put("citations", citations);
        return payload;
    }

    /**
     * 降级响应
     *
     * @param tool   工具名
     * @param reason 原因
     * @return 降级 JSON
     */
    private String degraded(String tool, String reason) {
        log.warn("订单工具降级：tool={}, reason={}", tool, reason);
        return JsonUtil.toJson(payload(tool, reason, true, Map.of(), List.of()));
    }

    /**
     * 汇总工具名列表（MCP 注册用）
     *
     * @return 工具名
     */
    public static List<String> toolNames() {
        List<String> names = new ArrayList<>();
        names.add(TOOL_PREVIEW);
        names.add(TOOL_REFUND);
        names.add(TOOL_MY_ORDERS);
        return names;
    }
}
