package com.tickmate.platform.biz.ticket.client;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.tickmate.common.core.exception.ServiceException;
import com.tickmate.common.core.utils.CollUtil;
import com.tickmate.common.core.utils.StrUtil;
import com.tickmate.platform.api.ticket.dto.ComboCompareResult;
import com.tickmate.platform.api.ticket.dto.ScenicTicketResult;
import com.tickmate.platform.api.ticket.dto.TicketOffer;
import com.tickmate.platform.api.ticket.dto.VisitorInput;
import com.tickmate.platform.api.ticket.entity.ScenicArea;
import com.tickmate.platform.api.ticket.entity.TicketSession;
import com.tickmate.platform.api.ticket.entity.TicketType;
import com.tickmate.platform.biz.ticket.mapper.ScenicAreaMapper;
import com.tickmate.platform.biz.ticket.mapper.TicketSessionMapper;
import com.tickmate.platform.biz.ticket.mapper.TicketTypeMapper;
import com.tickmate.platform.biz.ticket.rule.ComboOptimizer;
import com.tickmate.platform.biz.ticket.rule.ConditionMatcher;
import com.tickmate.platform.biz.ticket.rule.PricingRuleEngine;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Mock 票仓客户端实现：查询走本地 tickmate 库（ts_* 业务表）
 *
 * <p>通俗说明：真实票仓对接前的替代实现。景区、票种、场次库存、退改规则
 * 全部来自种子数据，价格与库存判定复用规则引擎，保证与未来真实接口的结构一致。
 * 政策问答不属票仓职责，M2 起由 RAG 检索服务（PolicyRetrievalService）承担。</p>
 *
 * <p>在系统里的角色：查询类工具（search/compare）经 {@link ScenicTicketClient}
 * 接口调用本实现；替换真实票仓时仅替换本类。</p>
 *
 * @author hguanchao
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class MockScenicTicketClient implements ScenicTicketClient {

    private final ScenicAreaMapper scenicAreaMapper;
    private final TicketTypeMapper ticketTypeMapper;
    private final TicketSessionMapper ticketSessionMapper;

    /**
     * 查询景区门票：按游客构成过滤适用票种，返回当日价与余票
     *
     * @param scenicName 景区名称（支持模糊匹配）
     * @param visitDate  游玩日期 yyyy-MM-dd
     * @param visitors   游客构成
     * @return 查询结果
     */
    @Override
    public ScenicTicketResult searchScenicTickets(String scenicName, String visitDate, List<VisitorInput> visitors) {
        ScenicArea scenic = findScenic(scenicName);
        LocalDate date = parseDate(visitDate);

        List<TicketSession> sessions = listSessions(scenic.getId(), date);
        boolean holiday = PricingRuleEngine.isHolidayPrice(sessions, date);

        ScenicTicketResult result = new ScenicTicketResult();
        fillScenic(result, scenic);
        result.setVisitDate(visitDate);
        result.setHoliday(holiday);
        result.setOffers(buildOffers(scenic.getId(), visitors, holiday, sessions, result));

        // 预约与放票提示
        if (Integer.valueOf(1).equals(scenic.getReservationRequired())) {
            result.getNotices().add("该景区实行实名预约制，需提前 " + scenic.getBookingLeadDays() + " 天放票预约");
        }
        result.getNotices().add(holiday ? "游玩日期为节假日，按节假日价计价" : "游玩日期为平日，按平日价计价");
        return result;
    }

    /**
     * 比价与组合推荐：规则引擎枚举单票组合与套票替代
     *
     * @param scenicName 景区名称
     * @param visitors   游客构成
     * @return 最优组合与备选
     */
    @Override
    public ComboCompareResult compareTicketCombos(String scenicName, List<VisitorInput> visitors) {
        ScenicArea scenic = findScenic(scenicName);
        List<TicketType> ticketTypes = listTicketTypes(scenic.getId());
        if (CollUtil.isEmpty(ticketTypes)) {
            throw new ServiceException("景区[" + scenic.getName() + "]暂无可售票种");
        }

        // 比价不绑定具体日期时，按平日价口径（节假日价由场次/日历判定后与平日价同构）
        boolean holiday = isHolidayForCompare(scenic.getId());
        List<String> notes = new ArrayList<>();
        ComboCompareResult result = ComboOptimizer.optimize(ticketTypes, visitors, holiday, notes);
        result.setScenicId(scenic.getId());
        result.setScenicName(scenic.getName());
        result.setHoliday(holiday);
        result.setNotes(notes);
        return result;
    }

    /**
     * 按名称查上架景区：精确优先，模糊兜底
     *
     * @param scenicName 景区名称
     * @return 景区实体
     */
    private ScenicArea findScenic(String scenicName) {
        if (StrUtil.isBlank(scenicName)) {
            throw new ServiceException("景区名称不能为空");
        }
        ScenicArea exact = scenicAreaMapper.selectOne(Wrappers.<ScenicArea>lambdaQuery()
                .eq(ScenicArea::getName, scenicName.trim())
                .eq(ScenicArea::getStatus, 1)
                .last("limit 1"));
        if (exact != null) {
            return exact;
        }
        ScenicArea fuzzy = scenicAreaMapper.selectOne(Wrappers.<ScenicArea>lambdaQuery()
                .like(ScenicArea::getName, scenicName.trim())
                .eq(ScenicArea::getStatus, 1)
                .last("limit 1"));
        if (fuzzy == null) {
            throw new ServiceException("未找到景区：" + scenicName + "，请确认名称后重试");
        }
        return fuzzy;
    }

    /**
     * 查询某景区某日期的可售场次
     *
     * @param scenicId  景区id
     * @param visitDate 游玩日期
     * @return 场次列表
     */
    private List<TicketSession> listSessions(Long scenicId, LocalDate visitDate) {
        return ticketSessionMapper.selectList(Wrappers.<TicketSession>lambdaQuery()
                .eq(TicketSession::getScenicId, scenicId)
                .eq(TicketSession::getVisitDate, visitDate)
                .eq(TicketSession::getStatus, 1));
    }

    /**
     * 查询某景区的全部上架票种（SINGLE + COMBO）
     *
     * @param scenicId 景区id
     * @return 票种列表
     */
    private List<TicketType> listTicketTypes(Long scenicId) {
        return ticketTypeMapper.selectList(Wrappers.<TicketType>lambdaQuery()
                .eq(TicketType::getScenicId, scenicId)
                .eq(TicketType::getStatus, 1));
    }

    /**
     * 组装票种报价列表（含适用性过滤与余票）
     *
     * @param scenicId 景区id
     * @param visitors 游客构成
     * @param holiday  是否节假日价
     * @param sessions 当日场次
     * @param result   查询结果（回填 timeSlot）
     * @return 报价列表
     */
    private List<TicketOffer> buildOffers(Long scenicId, List<VisitorInput> visitors, boolean holiday,
                                          List<TicketSession> sessions, ScenicTicketResult result) {
        List<TicketType> ticketTypes = listTicketTypes(scenicId);
        List<TicketOffer> offers = new ArrayList<>();
        for (TicketType ticketType : ticketTypes) {
            TicketOffer offer = new TicketOffer();
            offer.setTicketTypeId(ticketType.getId());
            offer.setTicketName(ticketType.getName());
            offer.setTicketKind(ticketType.getTicketKind());
            offer.setPrice(PricingRuleEngine.resolveDailyPrice(ticketType, holiday));
            offer.setPriceNormal(ticketType.getPriceNormal());
            offer.setPriceHoliday(ticketType.getPriceHoliday());
            offer.setApplyRule(ticketType.getApplyRule());
            offer.setRefundType(ticketType.getRefundType());
            offer.setValidType(ticketType.getValidType());
            offer.setPerOrderLimit(ticketType.getPerOrderLimit());
            offer.setPreSaleDays(ticketType.getPreSaleDays());

            // 适用性：至少一位游客可买该票种
            boolean applicable = CollUtil.isNotEmpty(visitors) && visitors.stream()
                    .anyMatch(visitor -> ConditionMatcher.matches(ticketType, visitor));
            offer.setApplicable(applicable);

            // 余票：票种专属场次优先，其次通用场次；均无则不展示余票
            Integer remain = remainQtyOf(sessions, ticketType.getId());
            offer.setRemainQty(remain);
            String timeSlot = timeSlotOf(sessions, ticketType.getId());
            offer.setTimeSlot(timeSlot);
            if (timeSlot != null && result.getTimeSlot() == null) {
                result.setTimeSlot(timeSlot);
            }

            offers.add(offer);
        }
        return offers;
    }

    /**
     * 计算票种余票：票种专属场次与通用场次取最小可售
     *
     * @param sessions     当日场次
     * @param ticketTypeId 票种id
     * @return 余票（无场次信息返回 null）
     */
    private Integer remainQtyOf(List<TicketSession> sessions, Long ticketTypeId) {
        List<Integer> remains = sessions.stream()
                .filter(session -> matchSession(session, ticketTypeId))
                .map(TicketSession::getRemainQty)
                .filter(remain -> remain != null)
                .toList();
        return remains.isEmpty() ? null : remains.stream().min(Integer::compareTo).orElse(null);
    }

    /**
     * 取票种关联场次的时段描述
     *
     * @param sessions     当日场次
     * @param ticketTypeId 票种id
     * @return 时段（无关联场次返回 null）
     */
    private String timeSlotOf(List<TicketSession> sessions, Long ticketTypeId) {
        return sessions.stream()
                .filter(session -> matchSession(session, ticketTypeId))
                .map(TicketSession::getTimeSlot)
                .filter(slot -> StrUtil.isNotBlank(slot) && !"全天".equals(slot))
                .findFirst()
                .orElse(null);
    }

    /**
     * 场次与票种匹配：票种专属场次或通用场次
     *
     * @param session      场次
     * @param ticketTypeId 票种id
     * @return 是否匹配
     */
    private boolean matchSession(TicketSession session, Long ticketTypeId) {
        return TicketSession.COMMON_TICKET_TYPE_ID.equals(session.getTicketTypeId())
                || ticketTypeId.equals(session.getTicketTypeId());
    }

    /**
     * 比价的节假日判定：取景区任一场次打标，无场次数据回退节假日日历
     *
     * @param scenicId 景区id
     * @return true=节假日价
     */
    private boolean isHolidayForCompare(Long scenicId) {
        List<TicketSession> nearest = ticketSessionMapper.selectList(Wrappers.<TicketSession>lambdaQuery()
                .eq(TicketSession::getScenicId, scenicId)
                .ge(TicketSession::getVisitDate, LocalDate.now())
                .eq(TicketSession::getStatus, 1)
                .orderByAsc(TicketSession::getVisitDate)
                .last("limit 1"));
        return PricingRuleEngine.isHolidayPrice(nearest, nearest.isEmpty() ? LocalDate.now() : nearest.get(0).getVisitDate());
    }

    /**
     * 回填景区基础信息
     *
     * @param result 查询结果
     * @param scenic 景区实体
     */
    private void fillScenic(ScenicTicketResult result, ScenicArea scenic) {
        result.setScenicId(scenic.getId());
        result.setScenicCode(scenic.getCode());
        result.setScenicName(scenic.getName());
        result.setCity(scenic.getCity());
        result.setLevel(scenic.getLevel());
        result.setAddress(scenic.getAddress());
        result.setOpenTimeDesc(scenic.getOpenTimeDesc());
        result.setReservationRequired(scenic.getReservationRequired());
        result.setBookingLeadDays(scenic.getBookingLeadDays());
    }

    /**
     * 日期解析
     *
     * @param visitDate 日期字符串 yyyy-MM-dd
     * @return 本地日期
     */
    private LocalDate parseDate(String visitDate) {
        try {
            return LocalDate.parse(visitDate);
        } catch (Exception e) {
            throw new ServiceException("游玩日期格式应为 yyyy-MM-dd：" + visitDate);
        }
    }
}

