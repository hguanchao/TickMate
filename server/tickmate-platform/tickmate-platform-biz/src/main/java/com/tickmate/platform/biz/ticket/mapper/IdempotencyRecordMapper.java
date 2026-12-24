package com.tickmate.platform.biz.ticket.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.tickmate.platform.api.ticket.entity.IdempotencyRecord;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

/**
 * 数据库幂等记录 Mapper。
 */
@Mapper
public interface IdempotencyRecordMapper extends BaseMapper<IdempotencyRecord> {

    @Insert("""
            INSERT INTO ts_idempotency_request (
                id, tenant_id, user_id, scope, idempotency_key, request_hash,
                status, resource_id, response_body, expires_at,
                create_user, create_time, update_user, update_time, is_deleted
            ) VALUES (
                #{id}, #{tenantId}, #{userId}, #{scope}, #{idempotencyKey}, #{requestHash},
                #{status}, NULL, NULL, #{expiresAt},
                #{userId}, now(), #{userId}, now(), 0
            )
            ON CONFLICT (tenant_id, user_id, scope, idempotency_key) DO NOTHING
            """)
    int insertIfAbsent(IdempotencyRecord record);

    @Select("""
            SELECT *
            FROM ts_idempotency_request
            WHERE tenant_id = #{tenantId}
              AND user_id = #{userId}
              AND scope = #{scope}
              AND idempotency_key = #{idempotencyKey}
              AND is_deleted = 0
            LIMIT 1
            """)
    IdempotencyRecord selectByKey(@Param("tenantId") String tenantId,
                                  @Param("userId") Long userId,
                                  @Param("scope") String scope,
                                  @Param("idempotencyKey") String idempotencyKey);

    @Update("""
            UPDATE ts_idempotency_request
            SET status = 'DONE',
                resource_id = #{resourceId},
                update_time = now()
            WHERE id = #{id}
              AND status = 'PROCESSING'
              AND is_deleted = 0
            """)
    int markDone(@Param("id") Long id, @Param("resourceId") Long resourceId);
}
