package com.tickmate.platform.biz.ticket.agent.tool;

import com.tickmate.common.core.utils.JsonUtil;
import com.tickmate.common.security.utils.AuthUtil;
import com.tickmate.platform.api.ticket.dto.ReleaseSubscriptionVO;
import com.tickmate.platform.biz.ticket.subscription.service.IReleaseSubscriptionService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 放票订阅工具集：暴露给智能票务 Agent（需求文档 5.2 subscribe_release，M4 上线）
 *
 * <p>通俗说明：用户说"故宫 7 月 1 日有票了提醒我"，Agent 调本工具登记订阅；
 * 重复订阅返回幂等提示（已有生效中订阅）。只提醒不代抢（第 15 章合规边界）。</p>
 *
 * @author hguanchao
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ReleaseSubscriptionTools {

    /** 工具名：放票订阅 */
    public static final String TOOL_SUBSCRIBE = "subscribe_release";

    private final IReleaseSubscriptionService subscriptionService;

    /**
     * 订阅放票提醒
     *
     * @param scenicId  景区id（来自查询工具返回）
     * @param visitDate 游玩日期 yyyy-MM-dd
     * @param timeSlot  场次时段，可空（空=不限场次）
     * @return 统一响应 JSON（data 为订阅信息）
     */
    @Tool(name = "subscribe_release",
            description = "订阅某景区某日期（可选场次）的放票提醒，放票且有票时站内通知。"
                    + "重复订阅会返回已有订阅（幂等）；本工具只做提醒，不代抢不自动下单")
    public String subscribeRelease(
            @ToolParam(description = "景区id") Long scenicId,
            @ToolParam(description = "游玩日期，格式 yyyy-MM-dd") String visitDate,
            @ToolParam(description = "场次时段（上午/下午等），不限场次时传空") String timeSlot) {
        Long userId = AuthUtil.getUserId();
        if (userId == null) {
            return degraded("请先登录后再订阅放票提醒");
        }
        try {
            ReleaseSubscriptionVO vo = subscriptionService.subscribe(userId, scenicId, visitDate, timeSlot, null);
            String message = "TRIGGERED".equals(vo.getStatus())
                    ? "您已订阅过该场次，当前处于已提醒状态，无需重复订阅"
                    : "订阅成功，放票且有余票时会站内提醒您（只提醒不代抢）";
            return JsonUtil.toJson(payload(vo, message));
        } catch (Exception e) {
            return degraded(e.getMessage() == null ? "订阅失败，请稍后重试" : e.getMessage());
        }
    }

    /**
     * 组装统一响应结构
     *
     * @param data    订阅数据
     * @param message 结果说明
     * @return 有序 Map
     */
    private Map<String, Object> payload(ReleaseSubscriptionVO data, String message) {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("tool", TOOL_SUBSCRIBE);
        payload.put("dataSource", "mock");
        payload.put("disclaimer", message);
        payload.put("degraded", false);
        payload.put("data", data);
        return payload;
    }

    /**
     * 构造降级响应
     *
     * @param reason 原因
     * @return 降级响应 JSON
     */
    private String degraded(String reason) {
        log.warn("放票订阅工具降级：{}", reason);
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("tool", TOOL_SUBSCRIBE);
        payload.put("dataSource", "mock");
        payload.put("disclaimer", "订阅已降级：" + reason);
        payload.put("degraded", true);
        payload.put("data", Map.of());
        return JsonUtil.toJson(payload);
    }
}
