package com.tickmate.platform.biz.ticket.rule;

import com.tickmate.platform.api.ticket.entity.TicketSession;
import com.tickmate.platform.api.ticket.entity.TicketType;
import lombok.extern.slf4j.Slf4j;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * 计价规则引擎（ADR-005）：金额计算的唯一入口，LLM 只转述不计算
 *
 * <p>通俗说明：决定"某天某票种卖多少钱"。规则：场次已打节假日标（holiday_flag）时用节假日价，
 * 否则按内置节假日日历兜底判定；两档价格取票种配置 price_normal / price_holiday。
 * 需求文档 7.1 的适用条件校验由 {@link ConditionMatcher} 承担，组合优化由 {@link ComboOptimizer} 承担。</p>
 *
 * <p>在系统里的角色：Mock 票仓查询与组合比价共同调用；后续订单计价（M3）同样引用本类。</p>
 *
 * @author hguanchao
 */
@Slf4j
public final class PricingRuleEngine {

    private PricingRuleEngine() {
    }

    /**
     * 解析某票种在指定日期档位的售价
     *
     * @param ticketType 票种
     * @param holiday    是否节假日
     * @return 当日价（配置缺失时回退另一档位价）
     */
    public static BigDecimal resolveDailyPrice(TicketType ticketType, boolean holiday) {
        BigDecimal price = holiday ? ticketType.getPriceHoliday() : ticketType.getPriceNormal();
        if (price == null) {
            // 配置缺失时回退另一档位价，避免空价格流入下游
            price = holiday ? ticketType.getPriceNormal() : ticketType.getPriceHoliday();
            log.warn("票种[{}]{}价格缺失，回退另一档位：{}", ticketType.getName(),
                    holiday ? "节假日" : "平日", price);
        }
        return price;
    }

    /**
     * 判定游玩日期是否按节假日价：场次已打标（holiday_flag=1）直接采信，
     * 无场次数据时回退内置节假日日历兜底
     *
     * @param sessions  该景区该日期的场次列表（可空）
     * @param visitDate 游玩日期
     * @return true=节假日价
     */
    public static boolean isHolidayPrice(List<TicketSession> sessions, LocalDate visitDate) {
        boolean bySession = sessions != null && sessions.stream()
                .anyMatch(session -> Integer.valueOf(1).equals(session.getHolidayFlag()));
        return bySession || HolidayCalendar.isHoliday(visitDate);
    }
}
