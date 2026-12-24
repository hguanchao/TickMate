package com.tickmate.platform.biz.ticket.rag;

import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.tickmate.common.core.exception.ServiceException;
import com.tickmate.common.core.utils.StrUtil;
import com.tickmate.platform.api.ticket.entity.PolicyIndexVersion;
import com.tickmate.platform.api.ticket.constant.DomainKeys;
import com.tickmate.platform.biz.ticket.job.JobService;
import com.tickmate.platform.biz.ticket.mapper.PolicyIndexStateMapper;
import com.tickmate.platform.biz.ticket.mapper.PolicyIndexVersionMapper;
import com.tickmate.platform.biz.ticket.rag.job.PolicyIndexJobTypes;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * 政策索引版本生命周期：创建构建版本、记录结果、原子切换活动指针。
 */
@Service
@RequiredArgsConstructor
public class PolicyIndexService {

    private static final String SYSTEM_TENANT = "000000";
    private static final int ERROR_MAX_LENGTH = 1000;
    private static final DateTimeFormatter MINUTE_FORMAT = DateTimeFormatter.ofPattern("yyyyMMddHHmm");

    private final PolicyIndexVersionMapper versionMapper;
    private final PolicyIndexStateMapper stateMapper;
    private final JobService jobService;

    public PolicyIndexVersion createVersion() {
        long id = IdWorker.getId();
        PolicyIndexVersion version = new PolicyIndexVersion();
        version.setId(id);
        version.setTenantId(SYSTEM_TENANT);
        version.setVersionKey("v" + id);
        version.setStatus(PolicyIndexVersion.STATUS_BUILDING);
        version.setChunkCount(0);
        if (versionMapper.insert(version) != 1) {
            throw new ServiceException("政策索引版本创建失败");
        }
        return version;
    }

    public PolicyIndexVersion activeVersion() {
        Long activeId = stateMapper.selectActiveVersionId();
        if (activeId == null) {
            return null;
        }
        PolicyIndexVersion version = versionMapper.selectById(activeId);
        return version != null && PolicyIndexVersion.STATUS_READY.equals(version.getStatus())
                ? version : null;
    }

    public void enqueueRebuild() {
        PolicyIndexVersion version = createVersion();
        jobService.enqueue(PolicyIndexJobTypes.BUILD, String.valueOf(version.getId()),
                DomainKeys.POLICY_INDEX_BUILD_JOB + version.getId());
    }

    public void ensureBuildQueued() {
        if (activeVersion() != null) {
            return;
        }
        String minute = LocalDateTime.now(ZoneOffset.UTC).format(MINUTE_FORMAT);
        jobService.enqueue(PolicyIndexJobTypes.BUILD, "", DomainKeys.POLICY_INDEX_BOOTSTRAP_JOB + minute);
    }

    /**
     * 任务重试时复用尚未失败的构建版本；失败版本不复用，避免重复写入半成品向量。
     */
    public PolicyIndexVersion prepareVersionForJob(String payload) {
        if (StrUtil.isNotBlank(payload)) {
            try {
                PolicyIndexVersion existing = versionMapper.selectById(Long.parseLong(payload.trim()));
                if (existing != null
                        && PolicyIndexVersion.STATUS_BUILDING.equals(existing.getStatus())) {
                    return existing;
                }
            } catch (NumberFormatException ignored) {
                // 非法历史载荷按新版本处理
            }
        }
        return createVersion();
    }

    public void markStarted(Long versionId) {
        versionMapper.markStarted(versionId, LocalDateTime.now());
    }

    @Transactional(rollbackFor = Exception.class)
    public void activate(Long versionId, int chunkCount) {
        if (versionMapper.markReady(versionId, chunkCount) != 1) {
            throw new ServiceException("政策索引版本状态已变化，无法激活");
        }
        if (stateMapper.activate(versionId) != 1) {
            throw new ServiceException("政策索引活动指针切换失败");
        }
    }

    public void markFailed(Long versionId, Throwable error) {
        String message = error == null || error.getMessage() == null
                ? "政策索引构建失败" : error.getMessage();
        if (message.length() > ERROR_MAX_LENGTH) {
            message = message.substring(0, ERROR_MAX_LENGTH);
        }
        versionMapper.markFailed(versionId, message);
    }

    public List<PolicyIndexVersion> cleanupCandidates(int retentionHours, int limit) {
        return versionMapper.selectCleanupCandidates(
                LocalDateTime.now().minusHours(Math.max(1, retentionHours)), Math.max(1, limit));
    }

    public void markCleaned(Long versionId) {
        versionMapper.markCleaned(versionId);
    }
}
