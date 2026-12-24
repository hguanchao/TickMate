package com.tickmate.platform.biz.ticket.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.tickmate.platform.api.ticket.entity.OrderPreview;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;

import java.util.Date;

/**
 * 订单预览单表 Mapper
 *
 * @author hguanchao
 */
@Mapper
public interface OrderPreviewMapper extends BaseMapper<OrderPreview> {

    /**
     * 原子占用有效预览单，防止同一预览单并发生成多笔订单。
     */
    @Update("""
            UPDATE ts_order_preview
            SET status = 'CONFIRMED',
                update_time = now()
            WHERE tenant_id = #{tenantId}
              AND preview_id = #{previewId}
              AND user_id = #{userId}
              AND status = 'VALID'
              AND expire_time > #{now}
              AND is_deleted = 0
            """)
    int claimValid(@Param("tenantId") String tenantId,
                   @Param("previewId") String previewId,
                   @Param("userId") Long userId,
                   @Param("now") Date now);
}
