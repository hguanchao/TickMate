package com.tickmate.platform.biz.ticket.subscription.service;

import com.tickmate.platform.api.ticket.dto.ReleaseSubscriptionVO;
import com.tickmate.platform.api.ticket.entity.ReleaseSubscription;

import java.util.List;

/**
 * 放票订阅服务（M4：订阅 + 每分钟扫描放票提醒，只提醒不代抢）
 *
 * @author hguanchao
 */
public interface IReleaseSubscriptionService {

    /**
     * 订阅放票提醒（幂等：同用户同景区同日期同场次已有 ACTIVE 订阅时直接返回已有订阅）
     *
     * @param userId    用户id
     * @param scenicId  景区id
     * @param visitDate 游玩日期
     * @param timeSlot  场次时段，可空（空=不限场次）
     * @param channel   提醒渠道，空默认 SSE_PUSH
     * @return 订阅 VO
     */
    ReleaseSubscriptionVO subscribe(Long userId, Long scenicId, String visitDate, String timeSlot, String channel);

    /**
     * 取消订阅
     *
     * @param userId         用户id
     * @param subscriptionId 订阅id
     * @return 取消后的订阅 VO
     */
    ReleaseSubscriptionVO cancel(Long userId, Long subscriptionId);

    /**
     * 本人订阅列表（ACTIVE/TRIGGERED 在前，CANCELLED 不返回）
     *
     * @param userId 用户id
     * @return 订阅列表
     */
    List<ReleaseSubscriptionVO> myList(Long userId);

    /**
     * 扫描生效中的订阅：场次放票时间已到且有余票 → 置 TRIGGERED 并按渠道通知；
     * 无票只更新 last_check_time（不误报）
     *
     * @return 本轮提醒的订阅数
     */
    int scanAndNotify();
}
