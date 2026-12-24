package com.tickmate.platform.biz.ticket.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.tickmate.platform.api.ticket.entity.PolicyDoc;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

/**
 * 政策文档表 Mapper
 *
 * @author hguanchao
 */
public interface PolicyDocMapper extends BaseMapper<PolicyDoc> {

    @Select("""
            SELECT *
            FROM ts_policy_doc
            WHERE tenant_id = #{tenantId}
              AND scenic_id = #{scenicId}
              AND doc_type = #{docType}
              AND title = #{title}
              AND is_deleted = 0
            FOR UPDATE
            """)
    PolicyDoc selectForUpdate(@Param("tenantId") String tenantId,
                              @Param("scenicId") Long scenicId,
                              @Param("docType") String docType,
                              @Param("title") String title);
}
