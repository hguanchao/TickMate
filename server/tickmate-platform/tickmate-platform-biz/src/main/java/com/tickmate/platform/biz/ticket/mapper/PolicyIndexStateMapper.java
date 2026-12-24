package com.tickmate.platform.biz.ticket.mapper;

import com.tickmate.platform.api.ticket.entity.PolicyIndexState;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

/**
 * 政策索引活动版本指针 Mapper。
 */
@Mapper
public interface PolicyIndexStateMapper {

    @Select("SELECT active_version_id FROM ts_policy_index_state WHERE id = 1")
    Long selectActiveVersionId();

    @Insert("""
            INSERT INTO ts_policy_index_state (id, active_version_id, update_time)
            VALUES (1, #{versionId}, now())
            ON CONFLICT (id) DO UPDATE
            SET active_version_id = EXCLUDED.active_version_id,
                update_time = now()
            """)
    int activate(Long versionId);
}
