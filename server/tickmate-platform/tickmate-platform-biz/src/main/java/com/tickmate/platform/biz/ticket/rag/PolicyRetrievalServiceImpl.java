package com.tickmate.platform.biz.ticket.rag;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.tickmate.common.core.exception.ServiceException;
import com.tickmate.common.core.utils.StrUtil;
import com.tickmate.platform.api.ticket.dto.PolicyChunk;
import com.tickmate.platform.api.ticket.dto.PolicyResult;
import com.tickmate.platform.api.ticket.entity.PolicyIndexVersion;
import com.tickmate.platform.api.ticket.entity.ScenicArea;
import com.tickmate.platform.biz.ticket.config.AiProperties;
import com.tickmate.platform.biz.ticket.mapper.ScenicAreaMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * 政策检索服务：只读取已激活索引版本，构建中的新版本不会影响线上查询。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class PolicyRetrievalServiceImpl implements PolicyRetrievalService {

    private static final String META_SCENIC_ID = "scenicId";
    private static final String META_TITLE = "docTitle";
    private static final String META_SOURCE_URL = "sourceUrl";
    private static final String META_EFFECTIVE_DATE = "effectiveDate";
    private static final String META_EXPIRE_DATE = "expireDate";
    private static final String META_VERSION = "version";
    private static final int RECALL_MULTIPLIER = 4;

    private final AiProperties aiProperties;
    private final VectorStore vectorStore;
    private final ScenicAreaMapper scenicAreaMapper;
    private final PolicyIndexService policyIndexService;

    @Override
    public PolicyResult retrieve(String scenicName, String question) {
        ScenicArea scenic = findScenic(scenicName);
        PolicyResult result = new PolicyResult();
        result.setScenicId(scenic.getId());
        result.setScenicName(scenic.getName());
        result.setQuestion(question);

        PolicyIndexVersion active = policyIndexService.activeVersion();
        if (active == null) {
            policyIndexService.ensureBuildQueued();
            result.setMatched(false);
            result.setMatchedCount(0);
            result.setChunks(List.of());
            return result;
        }

        List<Document> candidates = vectorStore.similaritySearch(SearchRequest.builder()
                .query(question)
                .topK(Math.max(aiProperties.getRag().getTopK() * RECALL_MULTIPLIER, 1))
                .similarityThresholdAll()
                .filterExpression("indexVersion == '" + escapeFilter(active.getVersionKey()) + "'")
                .build());
        if (candidates == null || candidates.isEmpty()) {
            result.setMatched(false);
            result.setMatchedCount(0);
            result.setChunks(List.of());
            return result;
        }
        List<PolicyChunk> chunks = filterAndConvert(candidates, scenic.getCode());
        result.setMatched(!chunks.isEmpty());
        result.setMatchedCount(chunks.size());
        result.setChunks(chunks);
        return result;
    }

    /**
     * 提交异步重建。接口保留原返回类型，异步构建完成前返回 0。
     */
    @Override
    public int rebuild() {
        policyIndexService.enqueueRebuild();
        return 0;
    }

    @Override
    public boolean isStale() {
        return policyIndexService.activeVersion() == null;
    }

    private ScenicArea findScenic(String scenicName) {
        if (StrUtil.isBlank(scenicName)) {
            throw new ServiceException("景区名称不能为空");
        }
        ScenicArea exact = scenicAreaMapper.selectOne(Wrappers.<ScenicArea>lambdaQuery()
                .eq(ScenicArea::getName, scenicName.trim())
                .eq(ScenicArea::getStatus, 1)
                .last("limit 1"));
        if (exact != null) {
            return exact;
        }
        ScenicArea fuzzy = scenicAreaMapper.selectOne(Wrappers.<ScenicArea>lambdaQuery()
                .like(ScenicArea::getName, scenicName.trim())
                .eq(ScenicArea::getStatus, 1)
                .last("limit 1"));
        if (fuzzy == null) {
            throw new ServiceException("未找到景区：" + scenicName + "，请确认名称后重试");
        }
        return fuzzy;
    }

    private List<PolicyChunk> filterAndConvert(List<Document> candidates, String scenicCode) {
        AiProperties.Rag rag = aiProperties.getRag();
        LocalDate today = LocalDate.now();
        List<PolicyChunk> matched = new ArrayList<>();
        for (Document document : candidates) {
            Map<String, Object> metadata = document.getMetadata();
            if (!scenicCode.equals(String.valueOf(metadata.get(META_SCENIC_ID)))) {
                continue;
            }
            if (!isEffective(metadata, today)) {
                continue;
            }
            double score = document.getScore() == null ? 0 : document.getScore();
            if (score < rag.getMinScore()) {
                continue;
            }
            PolicyChunk chunk = new PolicyChunk();
            chunk.setDocTitle(String.valueOf(metadata.getOrDefault(META_TITLE, "")));
            chunk.setContent(document.getText());
            chunk.setSourceUrl(String.valueOf(metadata.getOrDefault(META_SOURCE_URL, "")));
            chunk.setEffectiveDate(String.valueOf(metadata.getOrDefault(META_EFFECTIVE_DATE, "")));
            chunk.setVersion(String.valueOf(metadata.getOrDefault(META_VERSION, "")));
            chunk.setScore(score);
            matched.add(chunk);
            if (matched.size() >= rag.getTopK()) {
                break;
            }
        }
        return matched;
    }

    private boolean isEffective(Map<String, Object> metadata, LocalDate today) {
        String effectiveDate = String.valueOf(metadata.getOrDefault(META_EFFECTIVE_DATE, ""));
        String expireDate = String.valueOf(metadata.getOrDefault(META_EXPIRE_DATE, ""));
        if (StrUtil.isNotBlank(effectiveDate)) {
            try {
                if (LocalDate.parse(effectiveDate).isAfter(today)) {
                    return false;
                }
            } catch (RuntimeException e) {
                log.warn("政策生效日期格式非法，按可检索处理：{}", effectiveDate);
            }
        }
        if (StrUtil.isNotBlank(expireDate)) {
            try {
                return !LocalDate.parse(expireDate).isBefore(today);
            } catch (RuntimeException e) {
                log.warn("政策失效日期格式非法，按长期有效处理：{}", expireDate);
            }
        }
        return true;
    }

    private String escapeFilter(String value) {
        return value == null ? "" : value.replace("'", "\\'");
    }
}
