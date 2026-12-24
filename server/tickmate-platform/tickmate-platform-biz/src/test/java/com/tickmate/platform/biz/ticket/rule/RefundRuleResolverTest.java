package com.tickmate.platform.biz.ticket.rule;

import com.tickmate.platform.api.ticket.entity.RefundRule;
import com.tickmate.platform.api.ticket.entity.TicketType;
import com.tickmate.platform.biz.ticket.mapper.RefundRuleMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentMatchers;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 退改档位解析器单测（需求文档 7.2：≥1 天 100%、当天 50%、不可退 0%、无档位保守 0）
 *
 * @author hguanchao
 */
@ExtendWith(MockitoExtension.class)
class RefundRuleResolverTest {

    @Mock
    private RefundRuleMapper refundRuleMapper;

    private RefundRuleResolver resolver;

    /** 票种工厂：可退票种 */
    private TicketType refundableType() {
        TicketType type = new TicketType();
        type.setId(1L);
        type.setName("成人票");
        type.setRefundType(TicketType.REFUND_FEE);
        return type;
    }

    /** 档位工厂 */
    private RefundRule rule(int daysBefore, String rate, String feeDesc) {
        RefundRule r = new RefundRule();
        r.setTicketTypeId(1L);
        r.setDaysBefore(daysBefore);
        r.setRefundRate(new BigDecimal(rate));
        r.setFeeDesc(feeDesc);
        return r;
    }

    @BeforeEach
    void setUp() {
        resolver = new RefundRuleResolver(refundRuleMapper);
    }

    @Test
    @DisplayName("不可退票种直接判 0，且不查档位表")
    void noRefundTicketRateZero() {
        TicketType type = refundableType();
        type.setRefundType(TicketType.REFUND_NO);
        BigDecimal rate = resolver.refundRate(type, LocalDate.of(2027, 6, 15), LocalDate.of(2026, 12, 21));
        assertEquals(0, BigDecimal.ZERO.compareTo(rate));
        verify(refundRuleMapper, never()).selectList(ArgumentMatchers.any());
    }

    @Test
    @DisplayName("剩余 5 天命中最大提前档：1 天档 100% 优于当天档 50%")
    void highestTierWins() {
        when(refundRuleMapper.selectList(any())).thenReturn(List.of(
                rule(0, "0.50", "当天退半价"), rule(1, "1.00", null)));
        BigDecimal rate = resolver.refundRate(refundableType(), LocalDate.of(2026, 12, 26),
                LocalDate.of(2026, 12, 21));
        assertEquals(0, new BigDecimal("1.00").compareTo(rate));
    }

    @Test
    @DisplayName("当天退款命中当天档 50%")
    void sameDayHalfRefund() {
        when(refundRuleMapper.selectList(any())).thenReturn(List.of(rule(0, "0.50", "当天退半价")));
        LocalDate today = LocalDate.of(2026, 12, 21);
        BigDecimal rate = resolver.refundRate(refundableType(), today, today);
        assertEquals(0, new BigDecimal("0.50").compareTo(rate));
    }

    @Test
    @DisplayName("无档位配置保守按 0 处理")
    void noTierRateZero() {
        when(refundRuleMapper.selectList(any())).thenReturn(List.of());
        BigDecimal rate = resolver.refundRate(refundableType(), LocalDate.of(2027, 6, 15),
                LocalDate.of(2026, 12, 21));
        assertEquals(0, BigDecimal.ZERO.compareTo(rate));
    }

    @Test
    @DisplayName("摘要文本：不可退票种")
    void describeNoRefund() {
        TicketType type = refundableType();
        type.setRefundType(TicketType.REFUND_NO);
        assertEquals("不可退改", resolver.describe(type, LocalDate.of(2027, 6, 15)));
    }

    @Test
    @DisplayName("摘要文本：当天档 50%")
    void describeSameDay() {
        when(refundRuleMapper.selectList(any())).thenReturn(List.of(rule(0, "0.50", "当天退半价")));
        String text = resolver.describe(refundableType(), LocalDate.now());
        assertEquals("当天退款 50%（当天退半价）", text);
    }

    @Test
    @DisplayName("摘要文本：无档位配置提示")
    void describeNoTier() {
        when(refundRuleMapper.selectList(any())).thenReturn(List.of());
        assertEquals("未配置该日期档位的退改规则，按不可退处理",
                resolver.describe(refundableType(), LocalDate.of(2027, 6, 15)));
    }
}
