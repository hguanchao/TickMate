package com.tickmate.platform.biz.ticket.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.tickmate.platform.api.ticket.entity.PolicyIndexVersion;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 政策索引版本 Mapper。
 */
@Mapper
public interface PolicyIndexVersionMapper extends BaseMapper<PolicyIndexVersion> {

    @Update("""
            UPDATE ts_policy_index_version
            SET status = 'READY',
                chunk_count = #{chunkCount},
                finished_at = now(),
                error = NULL,
                update_time = now()
            WHERE id = #{id}
              AND status = 'BUILDING'
              AND is_deleted = 0
            """)
    int markReady(@Param("id") Long id, @Param("chunkCount") int chunkCount);

    @Update("""
            UPDATE ts_policy_index_version
            SET status = 'FAILED',
                error = #{error},
                finished_at = now(),
                update_time = now()
            WHERE id = #{id}
              AND status = 'BUILDING'
              AND is_deleted = 0
            """)
    int markFailed(@Param("id") Long id, @Param("error") String error);

    @Update("""
            UPDATE ts_policy_index_version
            SET started_at = #{startedAt},
                update_time = now()
            WHERE id = #{id}
              AND status = 'BUILDING'
              AND is_deleted = 0
            """)
    int markStarted(@Param("id") Long id, @Param("startedAt") LocalDateTime startedAt);

    @Select("""
            SELECT v.*
            FROM ts_policy_index_version v
            WHERE v.status IN ('READY', 'FAILED')
              AND v.finished_at < #{cutoff}
              AND v.id <> COALESCE(
                  (SELECT active_version_id FROM ts_policy_index_state WHERE id = 1), -1
              )
              AND v.is_deleted = 0
            ORDER BY v.finished_at
            LIMIT #{limit}
            """)
    List<PolicyIndexVersion> selectCleanupCandidates(@Param("cutoff") LocalDateTime cutoff,
                                                       @Param("limit") int limit);

    @Update("""
            UPDATE ts_policy_index_version
            SET status = 'CLEANED',
                update_time = now()
            WHERE id = #{id}
              AND status IN ('READY', 'FAILED')
              AND is_deleted = 0
            """)
    int markCleaned(@Param("id") Long id);
}
