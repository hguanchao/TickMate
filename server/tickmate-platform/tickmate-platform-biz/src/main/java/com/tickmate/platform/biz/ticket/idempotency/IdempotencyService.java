package com.tickmate.platform.biz.ticket.idempotency;

import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.tickmate.common.core.exception.ServiceException;
import com.tickmate.common.core.utils.StrUtil;
import com.tickmate.platform.api.ticket.entity.IdempotencyRecord;
import com.tickmate.platform.biz.ticket.mapper.IdempotencyRecordMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

/**
 * 基于数据库唯一约束的接口幂等服务。
 */
@Service
@RequiredArgsConstructor
public class IdempotencyService {

    private static final int KEY_MAX_LENGTH = 64;
    private static final int RECORD_TTL_HOURS = 24;

    private final IdempotencyRecordMapper recordMapper;

    public IdempotencyClaim claim(String tenantId, Long userId, String scope,
                                  String idempotencyKey, String requestHash) {
        if (StrUtil.isBlank(tenantId) || userId == null) {
            throw new ServiceException("幂等记录缺少用户或租户上下文");
        }
        if (StrUtil.isBlank(scope) || StrUtil.isBlank(idempotencyKey)) {
            throw new ServiceException("幂等范围与幂等键不能为空");
        }
        if (idempotencyKey.length() > KEY_MAX_LENGTH) {
            throw new ServiceException("幂等键长度不能超过 " + KEY_MAX_LENGTH + " 个字符");
        }

        IdempotencyRecord record = new IdempotencyRecord();
        record.setId(IdWorker.getId());
        record.setTenantId(tenantId);
        record.setUserId(userId);
        record.setScope(scope);
        record.setIdempotencyKey(idempotencyKey);
        record.setRequestHash(requestHash);
        record.setStatus(IdempotencyRecord.STATUS_PROCESSING);
        record.setExpiresAt(LocalDateTime.now().plusHours(RECORD_TTL_HOURS));

        if (recordMapper.insertIfAbsent(record) == 1) {
            return new IdempotencyClaim(record, true);
        }

        IdempotencyRecord existing = recordMapper.selectByKey(tenantId, userId, scope, idempotencyKey);
        if (existing == null) {
            throw new ServiceException("幂等记录读取失败，请重试");
        }
        String existingHash = StrUtil.toStr(existing.getRequestHash(), "");
        // 迁移前已存在订单的历史幂等记录没有请求摘要，按原键兼容重放。
        if (StrUtil.isNotBlank(existingHash)
                && !existingHash.equals(StrUtil.toStr(requestHash, ""))) {
            throw new ServiceException("该幂等键已被不同请求参数使用");
        }
        return new IdempotencyClaim(existing, false);
    }

    public void markDone(Long recordId, Long resourceId) {
        if (recordMapper.markDone(recordId, resourceId) != 1) {
            throw new ServiceException("幂等记录完成状态更新失败");
        }
    }

    /**
     * 幂等抢占结果。
     *
     * @param record   当前记录
     * @param acquired 本次请求是否抢到执行权
     */
    public record IdempotencyClaim(IdempotencyRecord record, boolean acquired) {
    }
}
