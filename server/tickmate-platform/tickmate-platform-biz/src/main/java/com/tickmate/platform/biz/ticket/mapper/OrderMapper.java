package com.tickmate.platform.biz.ticket.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.tickmate.platform.api.ticket.entity.Order;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;

import java.util.Date;

/**
 * 订单表 Mapper
 *
 * @author hguanchao
 */
@Mapper
public interface OrderMapper extends BaseMapper<Order> {

    /**
     * 原子状态迁移：只有当前状态符合预期时才更新。
     */
    @Update("""
            UPDATE ts_order
            SET status = #{toStatus},
                pay_type = COALESCE(#{payType}, pay_type),
                pay_time = COALESCE(#{payTime}, pay_time),
                update_time = now()
            WHERE id = #{id}
              AND status = #{fromStatus}
              AND is_deleted = 0
            """)
    int transitionStatus(@Param("id") Long id,
                         @Param("fromStatus") String fromStatus,
                         @Param("toStatus") String toStatus,
                         @Param("payType") String payType,
                         @Param("payTime") Date payTime);
}
