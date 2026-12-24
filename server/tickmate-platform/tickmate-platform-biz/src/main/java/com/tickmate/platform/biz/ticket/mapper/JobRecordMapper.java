package com.tickmate.platform.biz.ticket.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.tickmate.platform.api.ticket.entity.JobRecord;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 持久化任务 Mapper。
 */
@Mapper
public interface JobRecordMapper extends BaseMapper<JobRecord> {

    @Insert("""
            INSERT INTO ts_job (
                id, tenant_id, job_type, payload, dedup_key, status, available_at,
                lease_until, lease_owner, attempts, max_attempts, last_error, finished_at,
                create_user, create_time, update_user, update_time, is_deleted
            ) VALUES (
                #{id}, #{tenantId}, #{jobType}, #{payload}, #{dedupKey}, 'PENDING', #{availableAt},
                NULL, NULL, 0, #{maxAttempts}, NULL, NULL,
                NULL, now(), NULL, now(), 0
            )
            ON CONFLICT (dedup_key) DO NOTHING
            """)
    int insertIfAbsent(JobRecord job);

    @Select("""
            SELECT *
            FROM ts_job
            WHERE (
                    (status = 'PENDING' AND available_at <= #{now})
                 OR (status = 'RUNNING' AND lease_until < #{now})
            )
              AND is_deleted = 0
            ORDER BY available_at, id
            LIMIT #{limit}
            FOR UPDATE SKIP LOCKED
            """)
    List<JobRecord> selectClaimable(@Param("now") LocalDateTime now, @Param("limit") int limit);

    @Update("""
            UPDATE ts_job
            SET status = 'RUNNING',
                lease_owner = #{owner},
                lease_until = #{leaseUntil},
                attempts = attempts + 1,
                update_time = now()
            WHERE id = #{id}
              AND is_deleted = 0
            """)
    int markRunning(@Param("id") Long id,
                    @Param("owner") String owner,
                    @Param("leaseUntil") LocalDateTime leaseUntil);

    @Update("""
            UPDATE ts_job
            SET lease_until = #{leaseUntil},
                update_time = now()
            WHERE id = #{id}
              AND lease_owner = #{owner}
              AND status = 'RUNNING'
              AND is_deleted = 0
            """)
    int renewLease(@Param("id") Long id,
                   @Param("owner") String owner,
                   @Param("leaseUntil") LocalDateTime leaseUntil);

    @Update("""
            UPDATE ts_job
            SET status = 'DONE',
                lease_owner = NULL,
                lease_until = NULL,
                finished_at = now(),
                last_error = NULL,
                update_time = now()
            WHERE id = #{id}
              AND lease_owner = #{owner}
              AND status = 'RUNNING'
              AND is_deleted = 0
            """)
    int markDone(@Param("id") Long id, @Param("owner") String owner);

    @Update("""
            UPDATE ts_job
            SET status = 'PENDING',
                available_at = #{availableAt},
                lease_owner = NULL,
                lease_until = NULL,
                last_error = #{lastError},
                update_time = now()
            WHERE id = #{id}
              AND lease_owner = #{owner}
              AND status = 'RUNNING'
              AND is_deleted = 0
            """)
    int markRetry(@Param("id") Long id,
                  @Param("owner") String owner,
                  @Param("availableAt") LocalDateTime availableAt,
                  @Param("lastError") String lastError);

    @Update("""
            UPDATE ts_job
            SET status = 'PENDING',
                available_at = #{availableAt},
                lease_owner = NULL,
                lease_until = NULL,
                attempts = GREATEST(attempts - 1, 0),
                last_error = #{reason},
                update_time = now()
            WHERE id = #{id}
              AND lease_owner = #{owner}
              AND status = 'RUNNING'
              AND is_deleted = 0
            """)
    int markDeferred(@Param("id") Long id,
                     @Param("owner") String owner,
                     @Param("availableAt") LocalDateTime availableAt,
                     @Param("reason") String reason);

    @Update("""
            UPDATE ts_job
            SET status = 'DEAD',
                lease_owner = NULL,
                lease_until = NULL,
                finished_at = now(),
                last_error = #{lastError},
                update_time = now()
            WHERE id = #{id}
              AND lease_owner = #{owner}
              AND status = 'RUNNING'
              AND is_deleted = 0
            """)
    int markDead(@Param("id") Long id, @Param("owner") String owner, @Param("lastError") String lastError);
}
