package com.tickmate.platform.biz.ticket.rule;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.tickmate.platform.api.ticket.entity.RefundRule;
import com.tickmate.platform.api.ticket.entity.TicketType;
import com.tickmate.platform.biz.ticket.mapper.RefundRuleMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.Comparator;
import java.util.List;

/**
 * 退改档位解析器（ADR-005：手续费计算的唯一入口，LLM 只转述）
 *
 * <p>通俗说明：给定票种与游玩日期，按"距游玩日还剩几天"匹配 ts_refund_rule 的
 * 提前天数档位（days_before ≤ 剩余天数中取最大档），得到退款比例与手续费说明。
 * 不可退票种直接判 0；无档位配置时保守按 0 处理。已检票（USED）状态在订单层拒绝，不进入本类。</p>
 *
 * @author hguanchao
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class RefundRuleResolver {

    private final RefundRuleMapper refundRuleMapper;

    /**
     * 计算某票种在剩余天数下的退款比例
     *
     * @param ticketType 票种
     * @param visitDate  游玩日期
     * @param today      今天
     * @return 退款比例（0.00-1.00）
     */
    public BigDecimal refundRate(TicketType ticketType, LocalDate visitDate, LocalDate today) {
        if (TicketTypeRefund.noRefund(ticketType)) {
            return BigDecimal.ZERO;
        }
        long daysBefore = ChronoUnit.DAYS.between(today, visitDate);
        RefundRule rule = matchRule(ticketType.getId(), daysBefore);
        return rule == null ? BigDecimal.ZERO : rule.getRefundRate();
    }

    /**
     * 生成退改规则摘要（预览卡展示用）
     *
     * @param ticketType 票种
     * @param visitDate  游玩日期
     * @return 摘要文本
     */
    public String describe(TicketType ticketType, LocalDate visitDate) {
        if (TicketTypeRefund.noRefund(ticketType)) {
            return "不可退改";
        }
        long daysBefore = ChronoUnit.DAYS.between(LocalDate.now(), visitDate);
        RefundRule rule = matchRule(ticketType.getId(), daysBefore);
        if (rule == null) {
            return "未配置该日期档位的退改规则，按不可退处理";
        }
        long daysBeforeValue = rule.getDaysBefore() == null ? 0 : rule.getDaysBefore();
        String prefix = daysBeforeValue <= 0 ? "当天" : "提前≥" + daysBeforeValue + "天";
        return prefix + "退款 " + ratePercent(rule.getRefundRate())
                + (rule.getFeeDesc() == null ? "" : "（" + rule.getFeeDesc() + "）");
    }

    /**
     * 匹配退改档位：days_before ≤ 剩余天数的档位中取最大
     *
     * @param ticketTypeId 票种id
     * @param daysBefore   剩余天数
     * @return 档位规则，无匹配返回 null
     */
    private RefundRule matchRule(Long ticketTypeId, long daysBefore) {
        List<RefundRule> rules = refundRuleMapper.selectList(Wrappers.<RefundRule>lambdaQuery()
                .eq(RefundRule::getTicketTypeId, ticketTypeId)
                .le(RefundRule::getDaysBefore, (int) daysBefore));
        return rules.stream()
                .max(Comparator.comparing(RefundRule::getDaysBefore))
                .orElse(null);
    }

    /**
     * 比例转百分比文本
     *
     * @param rate 退款比例
     * @return 如 "100%"
     */
    private String ratePercent(BigDecimal rate) {
        return rate.multiply(BigDecimal.valueOf(100)).stripTrailingZeros().toPlainString() + "%";
    }

    /**
     * 票种退改类型工具
     */
    private static final class TicketTypeRefund {

        /**
         * 是否不可退票种
         *
         * @param ticketType 票种
         * @return true=不可退
         */
        private static boolean noRefund(TicketType ticketType) {
            return TicketType.REFUND_NO.equals(ticketType.getRefundType());
        }
    }
}
