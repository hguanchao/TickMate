package com.tickmate.platform.biz.ticket.mcp;

import com.tickmate.common.core.utils.JsonUtil;
import com.tickmate.platform.api.ticket.dto.OrderPreviewDTO;
import com.tickmate.platform.api.ticket.dto.OrderPreviewVO;
import com.tickmate.platform.api.ticket.dto.TicketComboInput;
import com.tickmate.platform.api.ticket.dto.VisitorInput;
import com.tickmate.platform.biz.ticket.client.ScenicTicketClient;
import com.tickmate.platform.biz.ticket.mcp.auth.McpChannelContext;
import com.tickmate.platform.biz.ticket.order.service.IOrderPreviewService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;

import java.util.ArrayList;
import java.util.List;

/**
 * MCP Server 工具集：面向 Matps 等外部智能体的票务能力（需求文档 4.4，M3 交付）
 *
 * <p>通俗说明：外部智能体经 MCP 协议调用本类工具。安全边界（HITL，ADR-004）：
 * 只暴露"只读查询 + 预览"两类能力——写操作止步于预览单，真正的确认下单必须由
 * 用户在 TickMate 前端完成；调用方身份由 API Key 鉴权 Filter 写入
 * {@link McpChannelContext}（含绑定的服务账号 userId 与渠道标识）。</p>
 *
 * @author hguanchao
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class McpTicketTools {

    private final ScenicTicketClient scenicTicketClient;
    private final IOrderPreviewService orderPreviewService;

    /**
     * 查询景区门票（只读）
     *
     * @param scenicName 景区名称
     * @param visitDate  游玩日期 yyyy-MM-dd
     * @param visitors   游客构成 JSON 数组
     * @return 查询结果 JSON
     */
    @Tool(name = "mcp_search_scenic_tickets",
            description = "查询景区门票：票种、当日价格、余票、预约要求（外部渠道只读查询）")
    public String searchScenicTickets(
            @ToolParam(description = "景区名称") String scenicName,
            @ToolParam(description = "游玩日期 yyyy-MM-dd") String visitDate,
            @ToolParam(description = "游客构成 JSON 数组，元素含 type/count") String visitors) {
        McpChannelContext.requireChannel();
        return JsonUtil.toJson(scenicTicketClient.searchScenicTickets(scenicName, visitDate, parseVisitors(visitors)));
    }

    /**
     * 比价组合（只读）
     *
     * @param scenicName 景区名称
     * @param visitors   游客构成 JSON 数组
     * @return 比价结果 JSON
     */
    @Tool(name = "mcp_compare_ticket_combos",
            description = "按游客构成计算门票最优组合与备选（规则引擎计价，供行程预算使用）")
    public String compareTicketCombos(
            @ToolParam(description = "景区名称") String scenicName,
            @ToolParam(description = "游客构成 JSON 数组，元素含 type/count") String visitors) {
        McpChannelContext.requireChannel();
        return JsonUtil.toJson(scenicTicketClient.compareTicketCombos(scenicName, parseVisitors(visitors)));
    }

    /**
     * 订单预览（写操作止步于预览，HITL：确认在 TickMate 前端完成）
     *
     * @param scenicId     景区id
     * @param visitDate    游玩日期
     * @param timeSlot     场次时段，可空
     * @param ticketCombos 票种组合 JSON 数组
     * @return 预览卡 JSON
     */
    @Tool(name = "mcp_preview_order",
            description = "生成订单预览卡（金额/退改/实名清单）。注意：MCP 通道仅到预览为止，"
                    + "确认下单需引导用户到 TickMate 前端完成")
    public String previewOrder(
            @ToolParam(description = "景区id") Long scenicId,
            @ToolParam(description = "游玩日期 yyyy-MM-dd") String visitDate,
            @ToolParam(description = "场次时段，可空") String timeSlot,
            @ToolParam(description = "票种组合 JSON 数组，元素含 ticketTypeId/quantity") String ticketCombos) {
        McpChannelContext.requireChannel();
        OrderPreviewDTO dto = new OrderPreviewDTO();
        dto.setScenicId(scenicId);
        dto.setVisitDate(visitDate);
        dto.setTimeSlot(timeSlot);
        dto.setTicketCombos(parseCombos(ticketCombos));
        OrderPreviewVO vo = orderPreviewService.preview(McpChannelContext.userId(), dto);
        return JsonUtil.toJson(vo);
    }

    /**
     * 游客构成 JSON → VisitorInput 列表（宽松解析，异常给空列表走默认校验）
     *
     * @param visitorsJson 游客构成 JSON
     * @return 游客构成列表
     */
    private List<VisitorInput> parseVisitors(String visitorsJson) {
        List<VisitorInput> result = new ArrayList<>();
        try {
            JsonNode root = JsonUtil.readTree(visitorsJson);
            if (root.isArray()) {
                for (JsonNode node : root) {
                    String json = JsonUtil.toJson(node);
                    VisitorInput visitor = new VisitorInput();
                    try {
                        visitor.setType(com.tickmate.platform.api.ticket.enums.VisitorType
                                .valueOf(JsonUtil.getStr(json, "type")));
                    } catch (Exception typeError) {
                        visitor.setType(com.tickmate.platform.api.ticket.enums.VisitorType.ADULT);
                    }
                    visitor.setCount(JsonUtil.getInt(json, "count"));
                    result.add(visitor);
                }
            }
        } catch (Exception e) {
            log.warn("MCP 游客构成解析失败，按空列表处理：{}", visitorsJson);
        }
        return result;
    }

    /**
     * 票种组合 JSON → TicketComboInput 列表
     *
     * @param combosJson 组合 JSON
     * @return 组合列表
     */
    private List<TicketComboInput> parseCombos(String combosJson) {
        List<TicketComboInput> result = new ArrayList<>();
        try {
            JsonNode root = JsonUtil.readTree(combosJson);
            if (root.isArray()) {
                for (JsonNode node : root) {
                    TicketComboInput combo = new TicketComboInput();
                    combo.setTicketTypeId(JsonUtil.getLong(node.toString(), "ticketTypeId"));
                    combo.setQuantity(JsonUtil.getInt(node.toString(), "quantity"));
                    result.add(combo);
                }
            }
        } catch (Exception e) {
            log.warn("MCP 票种组合解析失败：{}", combosJson);
        }
        if (result.isEmpty()) {
            throw new IllegalArgumentException("票种组合 JSON 解析失败：" + combosJson);
        }
        return result;
    }
}
