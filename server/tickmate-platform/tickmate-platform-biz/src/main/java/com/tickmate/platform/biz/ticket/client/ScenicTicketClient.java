package com.tickmate.platform.biz.ticket.client;

import com.tickmate.platform.api.ticket.dto.ComboCompareResult;
import com.tickmate.platform.api.ticket.dto.ScenicTicketResult;
import com.tickmate.platform.api.ticket.dto.VisitorInput;
import java.util.List;

/**
 * 景区票仓客户端：查询类工具的数据入口（Mock 票仓适配器模式）
 *
 * <p>通俗说明：把"查景区票种余票、算最优组合"包装成稳定接口。
 * M1 的实现走本地 Mock 票仓库；未来若接真实票仓（如商业 OTA 接口），只需替换实现类，
 * 上层工具与 Agent 无需改动。政策问答不属票仓职责，M2 起由 RAG 检索服务承担。</p>
 *
 * <p>在系统里的角色：{@code ScenicTicketTools} 调用本接口；M3 的 MCP Server 复用同一实现。</p>
 *
 * @author hguanchao
 */
public interface ScenicTicketClient {

    /**
     * 查询景区门票：票种/价格/余票/预约要求
     *
     * @param scenicName 景区名称（支持模糊匹配）
     * @param visitDate  游玩日期 yyyy-MM-dd
     * @param visitors   游客构成
     * @return 查询结果（含适用性过滤后的报价列表）
     */
    ScenicTicketResult searchScenicTickets(String scenicName, String visitDate, List<VisitorInput> visitors);

    /**
     * 比价与组合推荐（规则引擎计算，ADR-005）
     *
     * @param scenicName 景区名称
     * @param visitors   游客构成
     * @return 最优组合与备选方案
     */
    ComboCompareResult compareTicketCombos(String scenicName, List<VisitorInput> visitors);
}
