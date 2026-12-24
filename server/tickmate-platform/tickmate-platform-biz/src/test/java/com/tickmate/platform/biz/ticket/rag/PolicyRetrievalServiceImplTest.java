package com.tickmate.platform.biz.ticket.rag;

import com.tickmate.platform.api.ticket.dto.PolicyResult;
import com.tickmate.platform.api.ticket.entity.PolicyIndexVersion;
import com.tickmate.platform.api.ticket.entity.ScenicArea;
import com.tickmate.platform.biz.ticket.config.AiProperties;
import com.tickmate.platform.biz.ticket.mapper.ScenicAreaMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class PolicyRetrievalServiceImplTest {

    @Mock
    private VectorStore vectorStore;
    @Mock
    private ScenicAreaMapper scenicAreaMapper;
    @Mock
    private PolicyIndexService policyIndexService;

    private AiProperties properties;
    private PolicyRetrievalServiceImpl service;

    @BeforeEach
    void setUp() {
        properties = new AiProperties();
        properties.getRag().setTopK(3);
        properties.getRag().setMinScore(0.3);
        service = new PolicyRetrievalServiceImpl(properties, vectorStore, scenicAreaMapper, policyIndexService);
        when(scenicAreaMapper.selectOne(any())).thenReturn(scenic(10L, "gugong", "故宫博物院"));
        when(policyIndexService.activeVersion()).thenReturn(activeVersion());
    }

    @Test
    void retrieveShouldQueryActiveIndexAndReturnCitation() {
        when(vectorStore.similaritySearch(any(SearchRequest.class)))
                .thenReturn(List.of(document("儿童免票需要登记证件信息", "v2026.1", "gugong",
                        "2026-01-01", "", 0.9)));

        PolicyResult result = service.retrieve("故宫博物院", "儿童免票需要登记证件信息吗");

        assertTrue(result.getMatched());
        assertEquals("https://www.dpm.org.cn/home/tickets", result.getChunks().get(0).getSourceUrl());
        ArgumentCaptor<SearchRequest> request = ArgumentCaptor.forClass(SearchRequest.class);
        verify(vectorStore).similaritySearch(request.capture());
        assertTrue(request.getValue().getFilterExpression().toString().contains("v-active"));
    }

    @Test
    void retrieveShouldNeverReturnExpiredVersion() {
        when(vectorStore.similaritySearch(any(SearchRequest.class)))
                .thenReturn(List.of(document("6岁以下儿童免票，无需登记", "v2025.1", "gugong",
                        "2025-01-01", "2025-12-31", 0.95)));

        PolicyResult result = service.retrieve("故宫博物院", "儿童免票需要登记吗");

        assertFalse(result.getMatched());
        assertTrue(result.getChunks().isEmpty());
    }

    @Test
    void retrieveShouldIsolateScenicDocuments() {
        when(vectorStore.similaritySearch(any(SearchRequest.class)))
                .thenReturn(List.of(document("家庭套票899元", "v2026.1", "chimelong-zoo",
                        "2026-01-01", "", 0.95)));

        PolicyResult result = service.retrieve("故宫博物院", "家庭套票多少钱");

        assertFalse(result.getMatched());
    }

    @Test
    void noActiveVersionShouldQueueBuildWithoutQueryingVectors() {
        when(policyIndexService.activeVersion()).thenReturn(null);

        PolicyResult result = service.retrieve("故宫博物院", "儿童免票政策");

        assertFalse(result.getMatched());
        verify(policyIndexService).ensureBuildQueued();
    }

    @Test
    void rebuildShouldOnlyEnqueueVersionedBuild() {
        assertEquals(0, service.rebuild());
        verify(policyIndexService).enqueueRebuild();
    }

    private PolicyIndexVersion activeVersion() {
        PolicyIndexVersion version = new PolicyIndexVersion();
        version.setId(99L);
        version.setVersionKey("v-active");
        version.setStatus(PolicyIndexVersion.STATUS_READY);
        return version;
    }

    private Document document(String text, String version, String scenicId,
                              String effectiveDate, String expireDate, double score) {
        return Document.builder()
                .text(text)
                .score(score)
                .metadata(Map.of(
                        "scenicId", scenicId,
                        "docTitle", "故宫购票政策",
                        "sourceUrl", "https://www.dpm.org.cn/home/tickets",
                        "effectiveDate", effectiveDate,
                        "expireDate", expireDate,
                        "version", version))
                .build();
    }

    private ScenicArea scenic(Long id, String code, String name) {
        ScenicArea scenic = new ScenicArea();
        scenic.setId(id);
        scenic.setCode(code);
        scenic.setName(name);
        scenic.setStatus(1);
        return scenic;
    }
}
