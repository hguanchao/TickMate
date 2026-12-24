package com.tickmate.platform.biz.ticket.agent.tool;

import com.tickmate.common.core.exception.ServiceException;
import com.tickmate.common.core.utils.JsonUtil;
import com.tickmate.platform.api.ticket.dto.PolicyChunk;
import com.tickmate.platform.api.ticket.dto.PolicyResult;
import com.tickmate.platform.api.ticket.dto.ScenicTicketResult;
import com.tickmate.platform.api.ticket.dto.TicketOffer;
import com.tickmate.platform.api.ticket.dto.VisitorInput;
import com.tickmate.platform.biz.ticket.client.ScenicTicketClient;
import com.tickmate.platform.biz.ticket.rag.PolicyRetrievalService;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * 景区门票工具集单测：统一响应结构、降级模式与引用组装
 *
 * @author hguanchao
 */
class ScenicTicketToolsTest {

    private ScenicTicketClient client;

    private PolicyRetrievalService policyRetrievalService;

    private ScenicTicketTools tools;

    @BeforeAll
    static void initJsonUtil() {
        // JsonUtil 的 ObjectMapper 由 Spring 构造器注入，单测环境手动初始化
        new JsonUtil(new ObjectMapper());
    }

    @BeforeEach
    void setUp() {
        client = mock(ScenicTicketClient.class);
        policyRetrievalService = mock(PolicyRetrievalService.class);
        tools = new ScenicTicketTools(client, policyRetrievalService);
    }

    @Test
    void searchShouldReturnUnifiedPayload() {
        ScenicTicketResult result = new ScenicTicketResult();
        result.setScenicName("故宫博物院");
        result.setVisitDate("2027-01-02");
        TicketOffer offer = new TicketOffer();
        offer.setTicketName("成人票");
        offer.setPrice(new BigDecimal("60"));
        result.setOffers(List.of(offer));
        when(client.searchScenicTickets(anyString(), anyString(), anyList())).thenReturn(result);

        String json = tools.searchScenicTickets("故宫博物院", "2027-01-02", List.of(VisitorInput.adult(1)));
        JsonNode payload = JsonUtil.readTree(json);
        assertEquals("search_scenic_tickets", payload.path("tool").asString());
        assertEquals("mock", payload.path("dataSource").asString());
        assertFalse(payload.path("degraded").asBoolean());
        assertEquals("故宫博物院", payload.path("data").path("scenicName").asString());
        assertEquals(1, payload.path("data").path("offers").size());
    }

    @Test
    void searchShouldDegradeOnServiceException() {
        when(client.searchScenicTickets(anyString(), anyString(), anyList()))
                .thenThrow(new ServiceException("未找到景区：不存在的景区"));

        String json = tools.searchScenicTickets("不存在的景区", "2027-01-02", List.of(VisitorInput.adult(1)));
        JsonNode payload = JsonUtil.readTree(json);
        assertTrue(payload.path("degraded").asBoolean());
        assertTrue(payload.path("disclaimer").asString().contains("未找到景区"));
        assertTrue(payload.path("data").isEmpty());
    }

    @Test
    void policyShouldAttachCitations() {
        PolicyResult result = new PolicyResult();
        result.setScenicName("故宫博物院");
        result.setMatched(true);
        result.setMatchedCount(1);
        PolicyChunk chunk = new PolicyChunk();
        chunk.setDocTitle("故宫博物院门票预约须知");
        chunk.setContent("可提前 7 天预约");
        chunk.setSourceUrl("https://www.dpm.org.cn/");
        chunk.setEffectiveDate("2026-01-01");
        chunk.setScore(0.8);
        result.setChunks(List.of(chunk));
        when(policyRetrievalService.retrieve(anyString(), anyString())).thenReturn(result);

        String json = tools.getTicketPolicy("故宫博物院", "提前几天可以预约");
        JsonNode payload = JsonUtil.readTree(json);
        assertEquals("get_ticket_policy", payload.path("tool").asString());
        assertFalse(payload.path("degraded").asBoolean());
        // 政策回答必须带引用：citations 与 chunks 一一对应
        assertEquals(1, payload.path("citations").size());
        assertEquals("https://www.dpm.org.cn/", payload.path("citations").get(0).path("sourceUrl").asString());
    }

    @Test
    void policyShouldDegradeOnServiceException() {
        when(policyRetrievalService.retrieve(anyString(), anyString()))
                .thenThrow(new ServiceException("未找到景区：不存在的景区"));

        String json = tools.getTicketPolicy("不存在的景区", "免票政策");
        JsonNode payload = JsonUtil.readTree(json);
        assertTrue(payload.path("degraded").asBoolean());
        assertTrue(payload.path("disclaimer").asString().contains("未找到景区"));
    }

    @Test
    void compareShouldUseRuleEngineDisclaimer() {
        when(client.compareTicketCombos(anyString(), anyList()))
                .thenReturn(new com.tickmate.platform.api.ticket.dto.ComboCompareResult());

        String json = tools.compareTicketCombos("长隆野生动物世界", List.of(VisitorInput.adult(2)));
        JsonNode payload = JsonUtil.readTree(json);
        assertEquals("compare_ticket_combos", payload.path("tool").asString());
        assertTrue(payload.path("disclaimer").asString().contains("规则引擎"));
        Mockito.verify(client).compareTicketCombos(anyString(), anyList());
    }
}
