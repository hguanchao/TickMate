package com.tickmate.platform.biz.ticket.trace;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Map;

/**
 * LLM 调用成本计算器（按模型静态单价表估算）
 *
 * <p>通俗说明：token 单价随厂商调价变化，这里内置常用模型的公开价目（单位：元/百万 token），
 * 未收录模型走兜底单价。金额仅用于会话成本报表参考，不做计费依据。</p>
 *
 * <p>在系统里的角色：ModelCallTraceInterceptor 记录用量时调用，成本累计进 ChatTraceContext。</p>
 *
 * @author hguanchao
 */
public final class LlmCostCalculator {

    /** 单价表：key=模型名（前缀匹配），value=[输入价, 输出价]（元/百万 token） */
    private static final Map<String, double[]> PRICE_TABLE = Map.of(
            "qwen-plus", new double[]{0.8, 2.0},
            "qwen-turbo", new double[]{0.3, 0.6},
            "qwen-max", new double[]{2.4, 9.6},
            "text-embedding", new double[]{0.5, 0.0});

    /** 兜底单价（元/百万 token） */
    private static final double[] DEFAULT_PRICE = {1.0, 4.0};

    /** 每百万 token 的换算基数 */
    private static final BigDecimal PER_MILLION = new BigDecimal("1000000");

    /** 工具类禁止外部实例化 */
    private LlmCostCalculator() {
    }

    /**
     * 估算一次模型调用的成本
     *
     * @param model            模型名
     * @param promptTokens     提示 tokens
     * @param completionTokens 补全 tokens
     * @return 成本（元，4 位小数），tokens 缺失时返回 0
     */
    public static BigDecimal calculate(String model, Integer promptTokens, Integer completionTokens) {
        if (promptTokens == null && completionTokens == null) {
            return BigDecimal.ZERO;
        }
        double[] price = resolvePrice(model);
        BigDecimal cost = BigDecimal.ZERO;
        if (promptTokens != null) {
            cost = cost.add(new BigDecimal(promptTokens)
                    .multiply(BigDecimal.valueOf(price[0]).divide(PER_MILLION, 12, RoundingMode.HALF_UP)));
        }
        if (completionTokens != null) {
            cost = cost.add(new BigDecimal(completionTokens)
                    .multiply(BigDecimal.valueOf(price[1]).divide(PER_MILLION, 12, RoundingMode.HALF_UP)));
        }
        return cost.setScale(4, RoundingMode.HALF_UP);
    }

    /**
     * 解析模型单价：精确匹配 → 前缀匹配 → 兜底
     *
     * @param model 模型名
     * @return [输入价, 输出价]
     */
    private static double[] resolvePrice(String model) {
        if (model == null || model.isBlank()) {
            return DEFAULT_PRICE;
        }
        double[] exact = PRICE_TABLE.get(model);
        if (exact != null) {
            return exact;
        }
        for (Map.Entry<String, double[]> entry : PRICE_TABLE.entrySet()) {
            if (model.startsWith(entry.getKey())) {
                return entry.getValue();
            }
        }
        return DEFAULT_PRICE;
    }
}
