package com.tickmate.platform.biz.ticket.rule;

import java.time.LocalDate;
import java.util.HashSet;
import java.util.Set;

import static java.time.LocalDate.of;

/**
 * 节假日日历：内置 2026 法定节假日（Mock 用，M4 起管理端可配）
 *
 * <p>通俗说明：判断某个游玩日期是不是节假日，节假日用 price_holiday，否则用 price_normal。
 * 日期集合是虚构项目的内置数据，只需保证与种子数据的 holiday_flag 打标一致。</p>
 *
 * @author hguanchao
 */
public final class HolidayCalendar {

    /** 2026 元旦 */
    private static final Set<LocalDate> NEW_YEAR_2026 = Set.of(
            of(2026, 1, 1), of(2026, 1, 2), of(2026, 1, 3));

    /** 2026 春节（除夕 2/16 起） */
    private static final Set<LocalDate> SPRING_2026 = between(of(2026, 2, 15), of(2026, 2, 21));

    /** 2026 清明 */
    private static final Set<LocalDate> QINGMING_2026 = Set.of(
            of(2026, 4, 4), of(2026, 4, 5), of(2026, 4, 6));

    /** 2026 劳动节 */
    private static final Set<LocalDate> LABOR_2026 = between(of(2026, 5, 1), of(2026, 5, 5));

    /** 2026 端午 */
    private static final Set<LocalDate> DRAGON_2026 = Set.of(
            of(2026, 6, 19), of(2026, 6, 20), of(2026, 6, 21));

    /** 2026 中秋 */
    private static final Set<LocalDate> MOON_2026 = Set.of(
            of(2026, 9, 25), of(2026, 9, 26), of(2026, 9, 27));

    /** 2026 国庆 */
    private static final Set<LocalDate> NATIONAL_2026 = between(of(2026, 10, 1), of(2026, 10, 7));

    /** 2027 元旦（覆盖种子数据的未来 30 天窗口） */
    private static final Set<LocalDate> NEW_YEAR_2027 = Set.of(
            of(2027, 1, 1), of(2027, 1, 2), of(2027, 1, 3));

    private HolidayCalendar() {
    }

    /**
     * 判断日期是否为法定节假日
     *
     * @param date 游玩日期
     * @return true=节假日
     */
    public static boolean isHoliday(LocalDate date) {
        return NEW_YEAR_2026.contains(date) || SPRING_2026.contains(date) || QINGMING_2026.contains(date)
                || LABOR_2026.contains(date) || DRAGON_2026.contains(date) || MOON_2026.contains(date)
                || NATIONAL_2026.contains(date) || NEW_YEAR_2027.contains(date);
    }

    /**
     * 生成闭区间日期集合
     *
     * @param start 起始日（含）
     * @param end   结束日（含）
     * @return 日期集合
     */
    private static Set<LocalDate> between(LocalDate start, LocalDate end) {
        Set<LocalDate> dates = new HashSet<>();
        LocalDate cursor = start;
        while (!cursor.isAfter(end)) {
            dates.add(cursor);
            cursor = cursor.plusDays(1);
        }
        return Set.copyOf(dates);
    }
}
