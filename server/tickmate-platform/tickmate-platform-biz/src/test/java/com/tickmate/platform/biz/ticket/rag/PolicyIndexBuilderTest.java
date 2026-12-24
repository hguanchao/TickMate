package com.tickmate.platform.biz.ticket.rag;

import com.tickmate.platform.api.ticket.entity.PolicyDoc;
import com.tickmate.platform.api.ticket.entity.PolicyIndexVersion;
import com.tickmate.platform.api.ticket.entity.ScenicArea;
import com.tickmate.platform.biz.ticket.mapper.PolicyDocMapper;
import com.tickmate.platform.biz.ticket.mapper.ScenicAreaMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.VectorStore;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PolicyIndexBuilderTest {

    @Mock
    private PolicyDocMapper policyDocMapper;
    @Mock
    private ScenicAreaMapper scenicAreaMapper;
    @Mock
    private PolicyDocumentLoader documentLoader;
    @Mock
    private VectorStore vectorStore;
    @Mock
    private PolicyIndexService indexService;

    @InjectMocks
    private PolicyIndexBuilder builder;

    @Test
    void buildShouldAddVersionedDocumentsAndActivate() {
        PolicyDoc doc = doc();
        when(policyDocMapper.selectList(any())).thenReturn(List.of(doc));
        when(scenicAreaMapper.selectBatchIds(any())).thenReturn(List.of(scenic()));
        PolicyDocument.Section first = section("儿童免票", 0);
        PolicyDocument.Section second = section("需要登记", 1);
        when(documentLoader.splitContent(doc.getContent(), doc.getTitle()))
                .thenReturn(List.of(first, second));

        int chunks = builder.build(version());

        assertEquals(2, chunks);
        ArgumentCaptor<List<Document>> captor = ArgumentCaptor.forClass(List.class);
        verify(vectorStore).add(captor.capture());
        List<Document> documents = captor.getValue();
        assertEquals(2, documents.size());
        assertEquals("v-test", documents.get(0).getMetadata().get("indexVersion"));
        assertDoesNotThrow(() -> UUID.fromString(documents.get(0).getId()));
        verify(indexService).activate(9L, 2);
    }

    @Test
    void failedBuildShouldNeverActivatePartialIndex() {
        when(policyDocMapper.selectList(any())).thenReturn(List.of(doc()));
        when(scenicAreaMapper.selectBatchIds(any())).thenReturn(List.of(scenic()));
        when(documentLoader.splitContent(any(), any()))
                .thenReturn(List.of(section("儿童免票", 0)));
        doThrow(new IllegalStateException("embedding unavailable")).when(vectorStore).add(any());

        assertThrows(IllegalStateException.class, () -> builder.build(version()));

        verify(indexService).markFailed(eq(9L), any(Throwable.class));
        verify(indexService, org.mockito.Mockito.never()).activate(any(), anyInt());
    }

    private PolicyIndexVersion version() {
        PolicyIndexVersion version = new PolicyIndexVersion();
        version.setId(9L);
        version.setVersionKey("v-test");
        return version;
    }

    private PolicyDoc doc() {
        PolicyDoc doc = new PolicyDoc();
        doc.setId(1L);
        doc.setScenicId(10L);
        doc.setTitle("故宫购票政策");
        doc.setContent("## 免票政策\n\n儿童免票。");
        doc.setSourceUrl("https://example.test");
        doc.setEffectiveDate(LocalDate.of(2026, 1, 1));
        doc.setVersion(1);
        doc.setStatus(1);
        return doc;
    }

    private ScenicArea scenic() {
        ScenicArea scenic = new ScenicArea();
        scenic.setId(10L);
        scenic.setCode("gugong");
        return scenic;
    }

    private PolicyDocument.Section section(String content, int index) {
        PolicyDocument.Section section = new PolicyDocument.Section();
        section.setSectionTitle("免票政策");
        section.setContent(content);
        section.setIndex(index);
        return section;
    }
}
