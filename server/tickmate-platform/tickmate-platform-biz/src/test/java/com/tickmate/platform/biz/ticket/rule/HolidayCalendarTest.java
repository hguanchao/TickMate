package com.tickmate.platform.biz.ticket.rule;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 节假日日历单测：覆盖种子数据窗口（2027 元旦）与 2026 主要假期
 *
 * @author hguanchao
 */
class HolidayCalendarTest {

    @Test
    void newYear2027ShouldBeHoliday() {
        assertTrue(HolidayCalendar.isHoliday(LocalDate.of(2027, 1, 1)));
        assertTrue(HolidayCalendar.isHoliday(LocalDate.of(2027, 1, 2)));
        assertTrue(HolidayCalendar.isHoliday(LocalDate.of(2027, 1, 3)));
    }

    @Test
    void springFestival2026ShouldBeHoliday() {
        assertTrue(HolidayCalendar.isHoliday(LocalDate.of(2026, 2, 17)));
        assertTrue(HolidayCalendar.isHoliday(LocalDate.of(2026, 2, 21)));
    }

    @Test
    void nationalDay2026ShouldBeHoliday() {
        assertTrue(HolidayCalendar.isHoliday(LocalDate.of(2026, 10, 1)));
        assertTrue(HolidayCalendar.isHoliday(LocalDate.of(2026, 10, 7)));
    }

    @Test
    void normalWorkdayShouldNotBeHoliday() {
        assertFalse(HolidayCalendar.isHoliday(LocalDate.of(2027, 1, 5)));
        assertFalse(HolidayCalendar.isHoliday(LocalDate.of(2026, 12, 25)));
    }
}
