package com.tickmate.platform.biz.ticket.rule;

import tools.jackson.databind.JsonNode;
import com.tickmate.common.core.utils.JsonUtil;
import com.tickmate.platform.api.ticket.dto.VisitorInput;
import com.tickmate.platform.api.ticket.entity.TicketType;
import lombok.extern.slf4j.Slf4j;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/**
 * 票种适用条件校验器：解析 apply_condition_json 并对游客逐条校验
 *
 * <p>通俗说明：票种上挂着结构化购买条件，如儿童票要求身高 ≤1.5m、老人票要求年龄 ≥65、
 * 学生票要求学生证件。游客属性不满足时该票种对其不可买，组合中直接剔除。</p>
 *
 * <p>条件 JSON 示例：[{"type":"HEIGHT","op":"<=","value":1.5}]
 * type 取值 HEIGHT（身高，单位米）/ AGE（年龄）/ CERT（证件类型编码）；op 支持 <=、>=、<、>、==。</p>
 *
 * @author hguanchao
 */
@Slf4j
public final class ConditionMatcher {

    private ConditionMatcher() {
    }

    /**
     * 判断游客是否可购买该票种
     *
     * @param ticketType 票种
     * @param visitor    游客输入
     * @return true=适用；条件不满足或缺少必需属性时 false
     */
    public static boolean matches(TicketType ticketType, VisitorInput visitor) {
        List<ApplyCondition> conditions = parse(ticketType.getApplyConditionJson());
        if (conditions.isEmpty()) {
            // 无条件 = 通用票种（如成人票）
            return true;
        }
        for (ApplyCondition condition : conditions) {
            if (!matchOne(condition, visitor)) {
                return false;
            }
        }
        return true;
    }

    /**
     * 单条条件校验
     *
     * @param condition 条件
     * @param visitor   游客输入
     * @return 是否满足
     */
    private static boolean matchOne(ApplyCondition condition, VisitorInput visitor) {
        return switch (condition.type()) {
            case "HEIGHT" -> compare(visitor.getHeightM(), condition, "身高");
            case "AGE" -> compare(visitor.getAge() == null ? null : BigDecimal.valueOf(visitor.getAge()),
                    condition, "年龄");
            case "CERT" -> condition.value() != null && condition.value().equalsIgnoreCase(visitor.getCertType());
            default -> {
                log.warn("未知的适用条件类型：{}", condition.type());
                yield false;
            }
        };
    }

    /**
     * 数值比较：游客属性缺失时视为不满足
     *
     * @param actual    游客属性值
     * @param condition 条件
     * @param label     属性名（日志用）
     * @return 是否满足
     */
    private static boolean compare(BigDecimal actual, ApplyCondition condition, String label) {
        if (actual == null || condition.value() == null) {
            return false;
        }
        int cmp = actual.compareTo(new BigDecimal(condition.value()));
        return switch (condition.op() == null ? "" : condition.op()) {
            case "<=" -> cmp <= 0;
            case ">=" -> cmp >= 0;
            case "<" -> cmp < 0;
            case ">" -> cmp > 0;
            case "==", "=" -> cmp == 0;
            default -> {
                log.warn("未知的比较操作符：{}（{}）", condition.op(), label);
                yield false;
            }
        };
    }

    /**
     * 解析票种的条件 JSON，空串/非法 JSON 返回空列表
     *
     * @param json 条件 JSON
     * @return 条件列表
     */
    private static List<ApplyCondition> parse(String json) {
        if (json == null || json.isBlank()) {
            return List.of();
        }
        try {
            JsonNode root = JsonUtil.readTree(json);
            List<ApplyCondition> conditions = new ArrayList<>();
            for (JsonNode node : root) {
                JsonNode typeNode = node.path("type");
                JsonNode opNode = node.path("op");
                JsonNode valueNode = node.path("value");
                conditions.add(new ApplyCondition(
                        typeNode.isMissingNode() ? null : typeNode.asString(),
                        opNode.isMissingNode() ? null : opNode.asString(),
                        valueNode.isMissingNode() ? null : valueNode.asString()));
            }
            return conditions;
        } catch (Exception e) {
            log.warn("适用条件 JSON 解析失败，按无条件处理：{}", json, e);
            return List.of();
        }
    }

    /**
     * 适用条件记录
     *
     * @param type  条件类型 HEIGHT/AGE/CERT
     * @param op    比较操作符
     * @param value 比较值
     */
    private record ApplyCondition(String type, String op, String value) {
    }
}
