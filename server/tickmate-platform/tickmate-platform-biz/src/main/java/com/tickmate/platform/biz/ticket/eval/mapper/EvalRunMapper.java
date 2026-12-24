package com.tickmate.platform.biz.ticket.eval.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.tickmate.platform.api.ticket.entity.EvalRun;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;

/**
 * 评测跑次 Mapper
 *
 * @author hguanchao
 */
@Mapper
public interface EvalRunMapper extends BaseMapper<EvalRun> {

    @Insert("""
            INSERT INTO ts_eval_run (
                id, tenant_id, run_no, total, passed, answer_rate,
                citation_total, citation_hit, citation_rate,
                prompt_tokens, completion_tokens, cost, duration_ms,
                model, status, error,
                create_user, create_time, update_user, update_time, is_deleted
            ) VALUES (
                #{id}, #{tenantId}, #{runNo}, 0, 0, NULL,
                0, 0, NULL,
                0, 0, 0, 0,
                NULL, 'RUNNING', NULL,
                #{createUser}, now(), #{createUser}, now(), 0
            )
            ON CONFLICT (tenant_id) WHERE status = 'RUNNING' AND is_deleted = 0 DO NOTHING
            """)
    int insertIfNoRunning(EvalRun run);
}
