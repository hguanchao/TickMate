package com.tickmate.platform.biz.ticket.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.tickmate.platform.api.ticket.entity.TicketSession;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;

/**
 * 分时场次与库存表 Mapper
 *
 * @author hguanchao
 */
public interface TicketSessionMapper extends BaseMapper<TicketSession> {

    /**
     * 精确扣减指定场次库存。
     */
    @Update("""
            UPDATE ts_session
            SET remain_qty = remain_qty - #{quantity},
                update_time = now()
            WHERE id = #{sessionId}
              AND status = 1
              AND remain_qty >= #{quantity}
              AND is_deleted = 0
            """)
    int deductExact(@Param("sessionId") Long sessionId, @Param("quantity") Integer quantity);

    /**
     * 精确回滚指定场次库存，并保留总库存上限保护。
     */
    @Update("""
            UPDATE ts_session
            SET remain_qty = remain_qty + #{quantity},
                update_time = now()
            WHERE id = #{sessionId}
              AND remain_qty + #{quantity} <= total_qty
              AND is_deleted = 0
            """)
    int restoreExact(@Param("sessionId") Long sessionId, @Param("quantity") Integer quantity);
}
