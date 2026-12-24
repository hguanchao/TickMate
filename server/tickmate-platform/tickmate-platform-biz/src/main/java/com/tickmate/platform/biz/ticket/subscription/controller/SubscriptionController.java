package com.tickmate.platform.biz.ticket.subscription.controller;

import com.tickmate.common.core.http.R;
import com.tickmate.common.security.utils.AuthUtil;
import com.tickmate.platform.api.ticket.dto.ReleaseSubscriptionVO;
import com.tickmate.platform.biz.ticket.subscription.service.IReleaseSubscriptionService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 放票订阅接口（C 端：订阅/取消/我的订阅，M4）
 *
 * @author hguanchao
 */
@RestController
@RequestMapping("/api/subscription")
@RequiredArgsConstructor
public class SubscriptionController {

    private final IReleaseSubscriptionService subscriptionService;

    /**
     * 订阅放票提醒（幂等：重复订阅返回已有订阅）
     *
     * @param scenicId  景区id
     * @param visitDate 游玩日期 yyyy-MM-dd
     * @param timeSlot  场次时段，可空
     * @param channel   提醒渠道，可空默认 SSE_PUSH
     * @return 订阅 VO
     */
    @PostMapping("/subscribe")
    public R<ReleaseSubscriptionVO> subscribe(@RequestParam Long scenicId,
                                              @RequestParam String visitDate,
                                              @RequestParam(required = false) String timeSlot,
                                              @RequestParam(required = false) String channel) {
        return R.data(subscriptionService.subscribe(AuthUtil.getUserId(), scenicId, visitDate, timeSlot, channel));
    }

    /**
     * 取消订阅
     *
     * @param id 订阅id
     * @return 取消后的订阅 VO
     */
    @PostMapping("/{id}/cancel")
    public R<ReleaseSubscriptionVO> cancel(@PathVariable Long id) {
        return R.data(subscriptionService.cancel(AuthUtil.getUserId(), id));
    }

    /**
     * 我的订阅列表（轮询呈现放票提醒）
     *
     * @return 订阅列表
     */
    @GetMapping("/my")
    public R<List<ReleaseSubscriptionVO>> my() {
        return R.data(subscriptionService.myList(AuthUtil.getUserId()));
    }
}
