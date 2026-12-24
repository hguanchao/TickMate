package com.tickmate.platform.biz.ticket.rag;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.tickmate.common.core.exception.ServiceException;
import com.tickmate.platform.api.ticket.entity.PolicyDoc;
import com.tickmate.platform.api.ticket.entity.PolicyIndexVersion;
import com.tickmate.platform.api.ticket.entity.ScenicArea;
import com.tickmate.platform.biz.ticket.mapper.PolicyDocMapper;
import com.tickmate.platform.biz.ticket.mapper.ScenicAreaMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * 从数据库政策文档构建新版本向量索引，分批调用 Embedding，不修改当前活动索引。
 */
@Service
@RequiredArgsConstructor
public class PolicyIndexBuilder {

    private static final int BATCH_SIZE = 32;

    private final PolicyDocMapper policyDocMapper;
    private final ScenicAreaMapper scenicAreaMapper;
    private final PolicyDocumentLoader documentLoader;
    private final VectorStore vectorStore;
    private final PolicyIndexService indexService;

    public int build(PolicyIndexVersion version) {
        if (version == null) {
            throw new ServiceException("缺少政策索引构建版本");
        }
        indexService.markStarted(version.getId());
        try {
            List<PolicyDoc> docs = policyDocMapper.selectList(Wrappers.<PolicyDoc>lambdaQuery()
                    .eq(PolicyDoc::getStatus, 1));
            if (docs.isEmpty()) {
                throw new ServiceException("没有可发布的政策文档");
            }
            Map<Long, String> scenicCodes = scenicCodes(docs);
            List<Document> pending = new ArrayList<>(BATCH_SIZE);
            int total = 0;
            for (PolicyDoc doc : docs) {
                String scenicCode = scenicCodes.get(doc.getScenicId());
                if (scenicCode == null) {
                    continue;
                }
                for (PolicyDocument.Section section
                        : documentLoader.splitContent(doc.getContent(), doc.getTitle())) {
                    pending.add(toDocument(doc, section, scenicCode, version.getVersionKey()));
                    if (pending.size() >= BATCH_SIZE) {
                        vectorStore.add(pending);
                        total += pending.size();
                        pending = new ArrayList<>(BATCH_SIZE);
                    }
                }
            }
            if (!pending.isEmpty()) {
                vectorStore.add(pending);
                total += pending.size();
            }
            if (total == 0) {
                throw new ServiceException("政策文档未生成有效向量片段");
            }
            indexService.activate(version.getId(), total);
            return total;
        } catch (RuntimeException e) {
            indexService.markFailed(version.getId(), e);
            throw e;
        }
    }

    private Map<Long, String> scenicCodes(List<PolicyDoc> docs) {
        Set<Long> ids = docs.stream().map(PolicyDoc::getScenicId).collect(Collectors.toSet());
        Map<Long, String> result = new HashMap<>();
        if (ids.isEmpty()) {
            return result;
        }
        for (ScenicArea scenic : scenicAreaMapper.selectBatchIds(ids)) {
            result.put(scenic.getId(), scenic.getCode());
        }
        return result;
    }

    private Document toDocument(PolicyDoc doc, PolicyDocument.Section section,
                                String scenicCode, String versionKey) {
        String text = doc.getTitle() + "｜" + section.getSectionTitle() + "\n" + section.getContent();
        Map<String, Object> metadata = new HashMap<>();
        metadata.put("scenicId", scenicCode);
        metadata.put("docTitle", doc.getTitle());
        metadata.put("sourceUrl", doc.getSourceUrl() == null ? "" : doc.getSourceUrl());
        metadata.put("effectiveDate", doc.getEffectiveDate() == null ? "" : doc.getEffectiveDate().toString());
        metadata.put("expireDate", doc.getExpireDate() == null ? "" : doc.getExpireDate().toString());
        metadata.put("version", doc.getVersion() == null ? "" : String.valueOf(doc.getVersion()));
        metadata.put("indexVersion", versionKey);
        String stableId = versionKey + ":" + doc.getId() + ":" + section.getIndex();
        return Document.builder()
                .id(UUID.nameUUIDFromBytes(stableId.getBytes(StandardCharsets.UTF_8)).toString())
                .text(text)
                .metadata(metadata)
                .build();
    }
}
