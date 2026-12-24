package com.tickmate.platform.biz.ticket.eval.application;

import com.tickmate.common.core.utils.StrUtil;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Map;

/**
 * 评测判分规则。
 */
@Component
public class EvalScorer {

    private static final String POINT_SEPARATOR = "[；;，,\\n]";

    public boolean matchAnswer(String expectedAnswer, String actualAnswer) {
        if (StrUtil.isBlank(expectedAnswer) || StrUtil.isBlank(actualAnswer)) {
            return false;
        }
        String normalized = normalize(actualAnswer);
        for (String point : expectedAnswer.split(POINT_SEPARATOR)) {
            if (StrUtil.isNotBlank(point) && !normalized.contains(normalize(point))) {
                return false;
            }
        }
        return true;
    }

    public boolean matchCitation(String expectedSourceUrl, List<Map<String, String>> citations) {
        if (StrUtil.isBlank(expectedSourceUrl)) {
            return true;
        }
        String expected = normalize(expectedSourceUrl);
        for (Map<String, String> citation : citations) {
            String actual = normalize(citation.get("sourceUrl"));
            if (StrUtil.isNotBlank(actual)
                    && (actual.contains(expected) || expected.contains(actual))) {
                return true;
            }
        }
        return false;
    }

    public BigDecimal rate(int part, int total) {
        if (total <= 0) {
            return null;
        }
        return BigDecimal.valueOf(part * 100.0 / total).setScale(2, RoundingMode.HALF_UP);
    }

    private String normalize(String text) {
        return text == null ? "" : text.replaceAll("\\s+", "").toLowerCase();
    }
}
