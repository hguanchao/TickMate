package com.tickmate.platform.biz.ticket.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.tickmate.platform.api.ticket.entity.StockReservation;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;

/**
 * 库存预占流水 Mapper。
 */
@Mapper
public interface StockReservationMapper extends BaseMapper<StockReservation> {

    @Select("""
            SELECT *
            FROM ts_stock_reservation
            WHERE order_id = #{orderId}
              AND status = #{status}
              AND is_deleted = 0
            ORDER BY session_id, id
            FOR UPDATE
            """)
    List<StockReservation> lockByOrderAndStatus(@Param("orderId") Long orderId,
                                                 @Param("status") String status);

    @Update("""
            UPDATE ts_stock_reservation
            SET status = 'RELEASED',
                released_at = now(),
                update_time = now()
            WHERE id = #{id}
              AND status = #{expectedStatus}
              AND is_deleted = 0
            """)
    int markReleased(@Param("id") Long id, @Param("expectedStatus") String expectedStatus);

    @Update("""
            UPDATE ts_stock_reservation
            SET status = 'CONFIRMED',
                update_time = now()
            WHERE order_id = #{orderId}
              AND status = 'HELD'
              AND is_deleted = 0
            """)
    int markConfirmedByOrderId(@Param("orderId") Long orderId);
}
