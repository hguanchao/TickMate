package com.tickmate.platform.biz.ticket.subscription.service.impl;

import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.tickmate.common.core.exception.ServiceException;
import com.tickmate.common.core.utils.StrUtil;
import com.tickmate.common.security.utils.AuthUtil;
import com.tickmate.platform.api.ticket.dto.ReleaseSubscriptionVO;
import com.tickmate.platform.api.ticket.entity.ReleaseSubscription;
import com.tickmate.platform.api.ticket.entity.ScenicArea;
import com.tickmate.platform.api.ticket.entity.TicketSession;
import com.tickmate.platform.biz.ticket.mapper.ScenicAreaMapper;
import com.tickmate.platform.biz.ticket.mapper.TicketSessionMapper;
import com.tickmate.platform.biz.ticket.subscription.mapper.ReleaseSubscriptionMapper;
import com.tickmate.platform.biz.ticket.subscription.service.IReleaseSubscriptionService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 放票订阅服务实现（M4）：订阅幂等 + 每分钟扫描放票提醒
 *
 * <p>通俗说明：订阅就是"帮我盯着这个景区这个日期的票"；扫描任务每分钟把生效中的
 * 订阅对一遍场次表——放票时间（release_time）已到且有余票就置 TRIGGERED（已提醒），
 * 渠道是 Webhook 的模拟回调打日志；没票只更新检查时间，绝不误报。
 * 合规边界（第 15 章）：只做提醒与辅助，不做自动抢单——本服务没有任何下单动作。</p>
 *
 * @author hguanchao
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ReleaseSubscriptionServiceImpl implements IReleaseSubscriptionService {

    private final ReleaseSubscriptionMapper subscriptionMapper;
    private final TicketSessionMapper ticketSessionMapper;
    private final ScenicAreaMapper scenicAreaMapper;

    /**
     * 订阅放票提醒（幂等）
     *
     * @param userId    用户id
     * @param scenicId  景区id
     * @param visitDate 游玩日期
     * @param timeSlot  场次时段，可空
     * @param channel   提醒渠道，空默认 SSE_PUSH
     * @return 订阅 VO
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public ReleaseSubscriptionVO subscribe(Long userId, Long scenicId, String visitDate, String timeSlot, String channel) {
        if (userId == null) {
            throw new ServiceException("请先登录后再订阅放票提醒");
        }
        if (scenicId == null || StrUtil.isBlank(visitDate)) {
            throw new ServiceException("订阅需指定景区与游玩日期");
        }
        LocalDate date = LocalDate.parse(visitDate);
        String channelValue = StrUtil.isBlank(channel) ? ReleaseSubscription.CHANNEL_SSE_PUSH : channel;
        if (!ReleaseSubscription.CHANNEL_SSE_PUSH.equals(channelValue)
                && !ReleaseSubscription.CHANNEL_WEBHOOK.equals(channelValue)) {
            throw new ServiceException("不支持的提醒渠道：" + channelValue + "（仅 SSE_PUSH/WEBHOOK）");
        }
        String tenantId = AuthUtil.getTenantId();
        if (StrUtil.isBlank(tenantId)) {
            throw new ServiceException("缺少租户上下文，无法创建订阅");
        }

        String activeKey = userId + ":" + scenicId + ":" + date + ":" + StrUtil.toStr(timeSlot, "");
        ReleaseSubscription subscription = new ReleaseSubscription();
        subscription.setId(IdWorker.getId());
        subscription.setTenantId(tenantId);
        subscription.setUserId(userId);
        subscription.setScenicId(scenicId);
        subscription.setVisitDate(date);
        subscription.setTimeSlot(timeSlot);
        subscription.setChannel(channelValue);
        subscription.setStatus(ReleaseSubscription.STATUS_ACTIVE);
        subscription.setActiveKey(activeKey);
        if (subscriptionMapper.insertIfAbsent(subscription) != 1) {
            ReleaseSubscription existing = subscriptionMapper.selectByActiveKey(tenantId, activeKey);
            if (existing == null) {
                throw new ServiceException("订阅已存在但读取失败，请重试");
            }
            log.info("放票订阅幂等命中：userId={}, scenicId={}, visitDate={}", userId, scenicId, visitDate);
            return toVO(existing, scenicName(scenicId));
        }
        return toVO(subscription, scenicName(scenicId));
    }

    /**
     * 取消订阅
     *
     * @param userId         用户id
     * @param subscriptionId 订阅id
     * @return 取消后的订阅 VO
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public ReleaseSubscriptionVO cancel(Long userId, Long subscriptionId) {
        ReleaseSubscription subscription = requireOwned(userId, subscriptionId);
        if (ReleaseSubscription.STATUS_CANCELLED.equals(subscription.getStatus())) {
            return toVO(subscription, scenicName(subscription.getScenicId()));
        }
        if (subscriptionMapper.cancelOwned(subscription.getId(), userId) != 1) {
            ReleaseSubscription latest = requireOwned(userId, subscriptionId);
            if (!ReleaseSubscription.STATUS_CANCELLED.equals(latest.getStatus())) {
                throw new ServiceException("订阅状态已变化，无法取消");
            }
            return toVO(latest, scenicName(latest.getScenicId()));
        }
        subscription.setStatus(ReleaseSubscription.STATUS_CANCELLED);
        subscription.setActiveKey(null);
        return toVO(subscription, scenicName(subscription.getScenicId()));
    }

    /**
     * 本人订阅列表
     *
     * @param userId 用户id
     * @return 订阅列表
     */
    @Override
    public List<ReleaseSubscriptionVO> myList(Long userId) {
        List<ReleaseSubscription> list = subscriptionMapper.selectList(Wrappers.<ReleaseSubscription>lambdaQuery()
                .eq(ReleaseSubscription::getUserId, userId)
                .in(ReleaseSubscription::getStatus,
                        ReleaseSubscription.STATUS_ACTIVE, ReleaseSubscription.STATUS_TRIGGERED)
                .orderByDesc(ReleaseSubscription::getCreateTime));
        Map<Long, String> scenicNames = scenicNames(list);
        Map<String, List<TicketSession>> sessionsByKey = triggeredSessions(list);
        List<ReleaseSubscriptionVO> result = new ArrayList<>(list.size());
        for (ReleaseSubscription subscription : list) {
            ReleaseSubscriptionVO vo = toVO(subscription,
                    scenicNames.getOrDefault(subscription.getScenicId(), "未知景区"));
            if (ReleaseSubscription.STATUS_TRIGGERED.equals(subscription.getStatus())) {
                vo.setRemainQty(remainQty(subscription, sessionsByKey));
            }
            result.add(vo);
        }
        return result;
    }

    /**
     * 扫描生效中的订阅并提醒
     *
     * @return 本轮提醒的订阅数
     */
    @Override
    public int scanAndNotify() {
        List<ReleaseSubscription> actives = subscriptionMapper.selectList(Wrappers.<ReleaseSubscription>lambdaQuery()
                .eq(ReleaseSubscription::getStatus, ReleaseSubscription.STATUS_ACTIVE));
        int notified = 0;
        LocalDateTime now = LocalDateTime.now();
        for (ReleaseSubscription subscription : actives) {
            Integer remainQty = releaseRemainQty(subscription, now);
            if (remainQty != null) {
                if (subscriptionMapper.markTriggered(subscription.getId(), now) == 1) {
                    notified++;
                    notify(subscription, remainQty);
                }
            } else {
                subscriptionMapper.touchCheck(subscription.getId(), now);
            }
        }
        if (notified > 0) {
            log.info("放票扫描完成：生效订阅 {} 条，本轮提醒 {} 条", actives.size(), notified);
        }
        return notified;
    }

    /**
     * 按渠道发提醒：站内推送由订阅列表轮询呈现（TRIGGERED 状态）；Webhook 模拟回调打日志
     *
     * @param subscription 订阅
     * @param remainQty    命中场次余票
     */
    private void notify(ReleaseSubscription subscription, Integer remainQty) {
        String summary = "放票提醒：" + scenicName(subscription.getScenicId()) + " "
                + subscription.getVisitDate() + (subscription.getTimeSlot() == null ? "" : " " + subscription.getTimeSlot())
                + " 已放票，当前余票 " + remainQty + " 张，可到对话购票台下单";
        if (ReleaseSubscription.CHANNEL_WEBHOOK.equals(subscription.getChannel())) {
            // Mock 票仓环境无真实回调端点，模拟 Webhook 推送
            log.info("[MOCK WEBHOOK] 用户 {} -> {}", subscription.getUserId(), summary);
        } else {
            log.info("放票提醒（站内）：用户 {} -> {}", subscription.getUserId(), summary);
        }
    }

    /**
     * 放票命中判定：场次放票时间已到、在售、有余票且时段匹配；命中返回余票，否则 null
     *
     * @param subscription 订阅
     * @param now          当前时间
     * @return 余票（未命中返回 null）
     */
    private Integer releaseRemainQty(ReleaseSubscription subscription, LocalDateTime now) {
        List<TicketSession> sessions = ticketSessionMapper.selectList(Wrappers.<TicketSession>lambdaQuery()
                .eq(TicketSession::getScenicId, subscription.getScenicId())
                .eq(TicketSession::getVisitDate, subscription.getVisitDate())
                .eq(TicketSession::getStatus, 1)
                .le(TicketSession::getReleaseTime, now));
        for (TicketSession session : sessions) {
            boolean slotMatched = StrUtil.isBlank(subscription.getTimeSlot())
                    || subscription.getTimeSlot().equals(session.getTimeSlot());
            if (slotMatched && session.getRemainQty() != null && session.getRemainQty() > 0) {
                return session.getRemainQty();
            }
        }
        return null;
    }

    /**
     * 查当前余票（TRIGGERED 列表展示）
     *
     * @param subscription 订阅
     * @return 当前余票，无在售场次返回 0
     */
    private Integer remainQty(ReleaseSubscription subscription,
                              Map<String, List<TicketSession>> sessionsByKey) {
        List<TicketSession> sessions = sessionsByKey.getOrDefault(
                sessionKey(subscription.getScenicId(), subscription.getVisitDate()), List.of());
        return sessions.stream()
                .filter(session -> StrUtil.isBlank(subscription.getTimeSlot())
                        || subscription.getTimeSlot().equals(session.getTimeSlot()))
                .map(TicketSession::getRemainQty)
                .filter(Objects::nonNull)
                .reduce(Integer::sum)
                .orElse(0);
    }

    private Map<Long, String> scenicNames(List<ReleaseSubscription> subscriptions) {
        Set<Long> ids = subscriptions.stream()
                .map(ReleaseSubscription::getScenicId)
                .collect(Collectors.toSet());
        if (ids.isEmpty()) {
            return Map.of();
        }
        Map<Long, String> result = new HashMap<>();
        for (ScenicArea area : scenicAreaMapper.selectBatchIds(ids)) {
            result.put(area.getId(), area.getName());
        }
        return result;
    }

    private Map<String, List<TicketSession>> triggeredSessions(List<ReleaseSubscription> subscriptions) {
        Set<Long> scenicIds = subscriptions.stream()
                .filter(item -> ReleaseSubscription.STATUS_TRIGGERED.equals(item.getStatus()))
                .map(ReleaseSubscription::getScenicId)
                .collect(Collectors.toSet());
        if (scenicIds.isEmpty()) {
            return Map.of();
        }
        return ticketSessionMapper.selectList(Wrappers.<TicketSession>lambdaQuery()
                        .in(TicketSession::getScenicId, scenicIds)
                        .eq(TicketSession::getStatus, 1))
                .stream()
                .collect(Collectors.groupingBy(session ->
                        sessionKey(session.getScenicId(), session.getVisitDate())));
    }

    private String sessionKey(Long scenicId, LocalDate visitDate) {
        return scenicId + ":" + visitDate;
    }

    /**
     * 取本人订阅
     *
     * @param userId         用户id
     * @param subscriptionId 订阅id
     * @return 订阅实体
     */
    private ReleaseSubscription requireOwned(Long userId, Long subscriptionId) {
        ReleaseSubscription subscription = subscriptionMapper.selectById(subscriptionId);
        if (subscription == null) {
            throw new ServiceException("订阅不存在：" + subscriptionId);
        }
        if (!subscription.getUserId().equals(userId)) {
            throw new ServiceException("无权操作该订阅");
        }
        return subscription;
    }

    /**
     * 景区名称（无效景区给占位文案，不阻断）
     *
     * @param scenicId 景区id
     * @return 名称
     */
    private String scenicName(Long scenicId) {
        ScenicArea area = scenicId == null ? null : scenicAreaMapper.selectById(scenicId);
        return area == null ? "未知景区" : area.getName();
    }

    /**
     * 实体转 VO
     *
     * @param subscription 订阅实体
     * @param scenicName   景区名称
     * @return VO
     */
    private ReleaseSubscriptionVO toVO(ReleaseSubscription subscription, String scenicName) {
        ReleaseSubscriptionVO vo = new ReleaseSubscriptionVO();
        vo.setId(subscription.getId());
        vo.setScenicId(subscription.getScenicId());
        vo.setScenicName(scenicName);
        vo.setVisitDate(subscription.getVisitDate());
        vo.setTimeSlot(subscription.getTimeSlot());
        vo.setChannel(subscription.getChannel());
        vo.setStatus(subscription.getStatus());
        vo.setLastCheckTime(subscription.getLastCheckTime());
        vo.setCreateTime(subscription.getCreateTime());
        return vo;
    }
}
