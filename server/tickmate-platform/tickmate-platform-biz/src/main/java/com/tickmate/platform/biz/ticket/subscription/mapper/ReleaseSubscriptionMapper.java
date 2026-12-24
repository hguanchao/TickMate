package com.tickmate.platform.biz.ticket.subscription.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.tickmate.platform.api.ticket.entity.ReleaseSubscription;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.time.LocalDateTime;

/**
 * 放票订阅 Mapper
 *
 * @author hguanchao
 */
@Mapper
public interface ReleaseSubscriptionMapper extends BaseMapper<ReleaseSubscription> {

    @Insert("""
            INSERT INTO ts_release_subscription (
                id, tenant_id, user_id, scenic_id, visit_date, time_slot, channel,
                status, active_key, last_check_time,
                create_user, create_time, update_user, update_time, is_deleted
            ) VALUES (
                #{id}, #{tenantId}, #{userId}, #{scenicId}, #{visitDate}, #{timeSlot}, #{channel},
                'ACTIVE', #{activeKey}, NULL,
                #{userId}, now(), #{userId}, now(), 0
            )
            ON CONFLICT (tenant_id, active_key) WHERE active_key IS NOT NULL DO NOTHING
            """)
    int insertIfAbsent(ReleaseSubscription subscription);

    @Select("""
            SELECT *
            FROM ts_release_subscription
            WHERE tenant_id = #{tenantId}
              AND active_key = #{activeKey}
              AND is_deleted = 0
            LIMIT 1
            """)
    ReleaseSubscription selectByActiveKey(@Param("tenantId") String tenantId,
                                          @Param("activeKey") String activeKey);

    @Update("""
            UPDATE ts_release_subscription
            SET status = 'TRIGGERED',
                active_key = NULL,
                last_check_time = #{now},
                update_time = now()
            WHERE id = #{id}
              AND status = 'ACTIVE'
              AND is_deleted = 0
            """)
    int markTriggered(@Param("id") Long id, @Param("now") LocalDateTime now);

    @Update("""
            UPDATE ts_release_subscription
            SET last_check_time = #{now},
                update_time = now()
            WHERE id = #{id}
              AND status = 'ACTIVE'
              AND is_deleted = 0
            """)
    int touchCheck(@Param("id") Long id, @Param("now") LocalDateTime now);

    @Update("""
            UPDATE ts_release_subscription
            SET status = 'CANCELLED',
                active_key = NULL,
                update_time = now()
            WHERE id = #{id}
              AND user_id = #{userId}
              AND status IN ('ACTIVE', 'TRIGGERED')
              AND is_deleted = 0
            """)
    int cancelOwned(@Param("id") Long id, @Param("userId") Long userId);
}
