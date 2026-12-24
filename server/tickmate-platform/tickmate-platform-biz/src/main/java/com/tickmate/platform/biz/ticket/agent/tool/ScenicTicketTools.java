package com.tickmate.platform.biz.ticket.agent.tool;

import com.tickmate.common.core.exception.ServiceException;
import com.tickmate.common.core.utils.JsonUtil;
import com.tickmate.platform.api.ticket.dto.ComboCompareResult;
import com.tickmate.platform.api.ticket.dto.PolicyChunk;
import com.tickmate.platform.api.ticket.dto.PolicyResult;
import com.tickmate.platform.api.ticket.dto.ScenicTicketResult;
import com.tickmate.platform.api.ticket.dto.VisitorInput;
import com.tickmate.platform.biz.ticket.client.ScenicTicketClient;
import com.tickmate.platform.biz.ticket.rag.PolicyRetrievalService;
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
 * 景区门票工具集：暴露给智能票务 Agent 的查询能力（需求文档 5.2，M1 先上查询类 3 工具）
 *
 * <p>通俗说明：把查票、查政策、比价三个能力包装成带 {@code @Tool} 注解的方法供 Agent 调用。
 * 统一返回结构 {tool, dataSource, disclaimer, degraded, data, citations}：金额与政策结论只能来自
 * 本工具返回（ADR-005），政策回答必须带 citations；查询异常不抛出而是降级返回。</p>
 *
 * <p>在系统里的角色：M2 的 ScenicTicketAgent 经 ReactAgent.methodTools 注册本类；
 * M1 阶段可直接在单测/接口层调用验证。</p>
 *
 * @author hguanchao
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ScenicTicketTools {

    /** 数据源标识：本地 Mock 票仓 */
    private static final String DATA_SOURCE = "mock";

    /** 工具名：门票查询 */
    private static final String TOOL_SEARCH = "search_scenic_tickets";

    /** 工具名：政策问答 */
    private static final String TOOL_POLICY = "get_ticket_policy";

    /** 工具名：比价组合 */
    private static final String TOOL_COMPARE = "compare_ticket_combos";

    /** Mock 票仓客户端 */
    private final ScenicTicketClient scenicTicketClient;

    /** 政策知识检索服务（RAG） */
    private final PolicyRetrievalService policyRetrievalService;

    /**
     * 查询景区门票：票种/价格/余票/预约要求
     *
     * @param scenicName 景区名称，如 故宫博物院
     * @param visitDate  游玩日期，格式 yyyy-MM-dd
     * @param visitors   游客构成
     * @return 统一响应 JSON（data 为 ScenicTicketResult）
     */
    @Tool(name = "search_scenic_tickets",
            description = "查询景区门票：返回票种、当日价格（平日价/节假日价）、余票、适用条件与实名预约要求。"
                    + "金额与余票以此返回为准，禁止自行估算")
    public String searchScenicTickets(
            @ToolParam(description = "景区名称，如 故宫博物院") String scenicName,
            @ToolParam(description = "游玩日期，格式 yyyy-MM-dd") String visitDate,
            @ToolParam(description = "游客构成列表，type 取 ADULT/CHILD/STUDENT/SENIOR") List<VisitorInput> visitors) {
        try {
            ScenicTicketResult data = scenicTicketClient.searchScenicTickets(scenicName, visitDate, visitors);
            return JsonUtil.toJson(payload(TOOL_SEARCH, "门票数据来自 Mock 票仓（本地演示库），价格为演示数据",
                    false, data, List.of()));
        } catch (ServiceException e) {
            return degraded(TOOL_SEARCH, "门票查询已降级：" + resolveReason(e));
        }
    }

    /**
     * 政策问答：返回命中的政策条款与引用来源
     *
     * @param scenicName 景区名称
     * @param question   政策问题，如 儿童票身高要求
     * @return 统一响应 JSON（data 为 PolicyResult，citations 为引用来源）
     */
    @Tool(name = "get_ticket_policy",
            description = "查询景区门票政策（预约要求、免票政策、退改规则等），返回政策原文片段与来源链接。"
                    + "回答政策问题时必须引用 citations，无命中时如实告知未收录")
    public String getTicketPolicy(
            @ToolParam(description = "景区名称") String scenicName,
            @ToolParam(description = "政策问题，如 儿童票身高要求是什么") String question) {
        try {
            PolicyResult data = policyRetrievalService.retrieve(scenicName, question);
            List<Map<String, String>> citations = new ArrayList<>();
            if (Boolean.TRUE.equals(data.getMatched())) {
                for (PolicyChunk chunk : data.getChunks()) {
                    Map<String, String> citation = new LinkedHashMap<>();
                    citation.put("title", chunk.getDocTitle());
                    citation.put("sourceUrl", chunk.getSourceUrl());
                    citation.put("effectiveDate", chunk.getEffectiveDate());
                    citations.add(citation);
                }
            }
            // 引用进 trace 上下文：评测引擎判引用命中率（M4），SSE 侧可透出
            ChatTraceContext.recordCitations(citations);
            return JsonUtil.toJson(payload(TOOL_POLICY, "政策内容为公开条款摘要（仅用于学习研究），回答需附引用",
                    false, data, citations));
        } catch (ServiceException e) {
            return degraded(TOOL_POLICY, "政策查询已降级：" + resolveReason(e));
        }
    }

    /**
     * 比价与组合推荐：规则引擎计算最优组合
     *
     * @param scenicName 景区名称
     * @param visitors   游客构成
     * @return 统一响应 JSON（data 为 ComboCompareResult）
     */
    @Tool(name = "compare_ticket_combos",
            description = "按游客构成计算门票最优组合与备选方案（含家庭套票、联票的比较），"
                    + "金额由规则引擎计算，结果以此为准")
    public String compareTicketCombos(
            @ToolParam(description = "景区名称") String scenicName,
            @ToolParam(description = "游客构成列表，type 取 ADULT/CHILD/STUDENT/SENIOR") List<VisitorInput> visitors) {
        try {
            ComboCompareResult data = scenicTicketClient.compareTicketCombos(scenicName, visitors);
            return JsonUtil.toJson(payload(TOOL_COMPARE, "比价结果由规则引擎计算（ADR-005），金额以此为准",
                    false, data, List.of()));
        } catch (ServiceException e) {
            return degraded(TOOL_COMPARE, "比价查询已降级：" + resolveReason(e));
        }
    }

    /**
     * 组装统一响应结构 {tool, dataSource, disclaimer, degraded, data, citations}
     *
     * @param tool       工具名
     * @param disclaimer 数据说明
     * @param degraded   是否降级
     * @param data       业务数据
     * @param citations  引用来源
     * @return 有序 Map
     */
    private Map<String, Object> payload(String tool, String disclaimer, boolean degraded,
                                        Object data, List<Map<String, String>> citations) {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("tool", tool);
        payload.put("dataSource", DATA_SOURCE);
        payload.put("disclaimer", disclaimer);
        payload.put("degraded", degraded);
        payload.put("data", data);
        payload.put("citations", citations);
        return payload;
    }

    /**
     * 构造降级响应：不抛异常，返回 degraded=true 的空数据结构
     *
     * @param tool   工具名
     * @param reason 降级原因
     * @return 降级响应 JSON
     */
    private String degraded(String tool, String reason) {
        log.warn("门票工具降级：tool={}, reason={}", tool, reason);
        return JsonUtil.toJson(payload(tool, reason, true, Map.of(), List.of()));
    }

    /**
     * 提取降级原因，空消息回退默认文案
     *
     * @param error 业务异常
     * @return 降级原因
     */
    private String resolveReason(ServiceException error) {
        return error.getMessage() == null ? "票仓服务不可用" : error.getMessage();
    }
}
