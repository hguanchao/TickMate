package com.tickmate.platform.biz.ticket.rule;

import com.tickmate.common.core.utils.JsonUtil;
import com.tickmate.platform.api.ticket.dto.ComboCompareResult;
import com.tickmate.platform.api.ticket.dto.ComboPlan;
import com.tickmate.platform.api.ticket.dto.VisitorInput;
import com.tickmate.platform.api.ticket.entity.TicketType;
import lombok.extern.slf4j.Slf4j;
import tools.jackson.databind.JsonNode;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 组合优化器：枚举"单票组合 + 套票替代"方案，按总价取最优（需求文档 7.1 组合优化）
 *
 * <p>通俗说明：给定游客构成（如 2 大 1 小）和景区全部票种，先算每人可买票种里的最低价单票组合，
 * 再逐个检查套票/联票能否替代其中若干游客，最后按总价升序给出最优与备选。
 * 并列时优先票种种类少的方案。所有金额出自规则引擎，禁止心算。</p>
 *
 * <p>套票有两种覆盖语义，由 combo_items_json 的 perVisitor 标记区分：</p>
 * <ul>
 *   <li>家庭套票（perVisitor=false，缺省）：不同游客各买各的票种（2 大 1 小各一张），
 *       1 套覆盖组合明细中的全部人次，要求构成项之间不复用同一游客；</li>
 *   <li>双园联票（perVisitor=true）：同一游客一人覆盖全部构成票种（一人游两园各一张），
 *       可售套数 = 能买齐全部构成票种的游客数。</li>
 * </ul>
 *
 * <p>MVP 边界：家庭套票最多替代 1 套（其余游客走单票兜底），约束紧的构成项优先分配；
 * 覆盖语义足够覆盖需求文档的演示场景（家庭套票比价、联票比价），更复杂的组合枚举留待压测反馈。</p>
 *
 * @author hguanchao
 */
@Slf4j
public final class ComboOptimizer {

    private ComboOptimizer() {
    }

    /**
     * 记录：单个游客的单票候选（票种id → 当日价）
     *
     * @param ticketTypeId 票种id
     * @param ticketName   票种名称
     * @param price        当日价
     */
    private record Candidate(Long ticketTypeId, String ticketName, BigDecimal price) {
    }

    /**
     * 套票构成项：票种id × 数量
     *
     * @param ticketTypeId 票种id
     * @param quantity     数量
     */
    private record ComboRequirement(Long ticketTypeId, int quantity) {
    }

    /**
     * 套票构成说明：构成项 + 覆盖语义
     *
     * @param items      构成项列表
     * @param perVisitor true=联票模式（一人覆盖全部票种）；false=家庭套票模式（多人各一张）
     */
    private record ComboSpec(List<ComboRequirement> items, boolean perVisitor) {
    }

    /**
     * 计算最优与备选组合
     *
     * @param ticketTypes 景区全部上架票种（SINGLE + COMBO）
     * @param visitors    游客构成（逐个个体）
     * @param holiday     是否节假日价
     * @param notes       规则说明收集器（调用方传入，方法内追加）
     * @return 比价结果（无可行方案时 best 为空）
     */
    public static ComboCompareResult optimize(List<TicketType> ticketTypes, List<VisitorInput> visitors,
                                              boolean holiday, List<String> notes) {
        List<TicketType> singles = ticketTypes.stream()
                .filter(t -> TicketType.KIND_SINGLE.equals(t.getTicketKind()))
                .toList();
        List<TicketType> combos = ticketTypes.stream()
                .filter(t -> TicketType.KIND_COMBO.equals(t.getTicketKind()))
                .toList();

        // 1. 每个游客的单票候选，条件不满足即剔除
        List<List<Candidate>> candidatesPerVisitor = new ArrayList<>();
        for (VisitorInput visitor : visitors) {
            List<Candidate> candidates = singles.stream()
                    .filter(t -> ConditionMatcher.matches(t, visitor))
                    .map(t -> new Candidate(t.getId(), t.getName(), PricingRuleEngine.resolveDailyPrice(t, holiday)))
                    .toList();
            if (candidates.isEmpty()) {
                notes.add("存在游客无适用票种（条件不满足或该景区未配置对应票种），组合不可行");
                return emptyResult();
            }
            candidatesPerVisitor.add(candidates);
        }

        // 2. 基础方案：每人取最低价单票（限购违规时跳过，套票替代方案仍有机会）
        List<ComboPlan> plans = new ArrayList<>();
        ComboPlan basicPlan = buildBasicPlan(candidatesPerVisitor, ticketTypes, notes);
        if (basicPlan != null) {
            plans.add(basicPlan);
        }

        // 3. 套票替代方案：逐个检查 COMBO 能否覆盖若干游客
        for (TicketType combo : combos) {
            ComboPlan comboPlan = buildComboPlan(combo, candidatesPerVisitor, ticketTypes, holiday, notes);
            if (comboPlan != null) {
                plans.add(comboPlan);
            }
        }

        // 4. 去重、排序（总价升序，并列时票种项少者优先）
        LinkedHashMap<String, ComboPlan> unique = new LinkedHashMap<>();
        for (ComboPlan plan : plans) {
            unique.putIfAbsent(planKey(plan), plan);
        }
        List<ComboPlan> distinct = new ArrayList<>(unique.values());
        distinct.sort(Comparator.comparing(ComboPlan::getTotalAmount)
                .thenComparingInt(plan -> plan.getItems().size()));

        ComboCompareResult result = new ComboCompareResult();
        result.setBest(distinct.isEmpty() ? null : distinct.get(0));
        result.setAlternatives(distinct.size() > 1 ? List.copyOf(distinct.subList(1, distinct.size())) : List.of());
        return result;
    }

    /**
     * 基础方案：每个游客取候选中最低价票种，再按票种聚合
     *
     * @param candidatesPerVisitor 每个游客的单票候选
     * @param ticketTypes          票种全集（限购校验用）
     * @param notes                规则说明收集器
     * @return 组合方案；限购违规导致方案非法时返回 null
     */
    private static ComboPlan buildBasicPlan(List<List<Candidate>> candidatesPerVisitor,
                                            List<TicketType> ticketTypes, List<String> notes) {
        List<Candidate> chosen = candidatesPerVisitor.stream()
                .map(candidates -> candidates.stream()
                        .min(Comparator.comparing(Candidate::price))
                        .orElseThrow())
                .toList();

        Map<Long, List<Candidate>> grouped = new LinkedHashMap<>();
        for (Candidate candidate : chosen) {
            grouped.computeIfAbsent(candidate.ticketTypeId(), key -> new ArrayList<>()).add(candidate);
        }

        ComboPlan plan = new ComboPlan();
        plan.setRemark("单票组合（每人最低价）");
        for (Map.Entry<Long, List<Candidate>> entry : grouped.entrySet()) {
            Candidate sample = entry.getValue().get(0);
            int quantity = entry.getValue().size();
            if (!checkPerOrderLimit(ticketTypes, sample.ticketTypeId(), quantity, notes)) {
                return null;
            }
            plan.addItem(item(sample, quantity));
        }
        return plan;
    }

    /**
     * 套票替代方案：按 perVisitor 语义分配游客，剩余游客走最低价单票
     *
     * @param combo                套票票种
     * @param candidatesPerVisitor 每个游客的单票候选
     * @param ticketTypes          票种全集（限购校验用）
     * @param holiday              是否节假日价
     * @param notes                规则说明收集器
     * @return 组合方案；不可覆盖或限购违规时返回 null
     */
    private static ComboPlan buildComboPlan(TicketType combo, List<List<Candidate>> candidatesPerVisitor,
                                            List<TicketType> ticketTypes, boolean holiday, List<String> notes) {
        ComboSpec spec = parseComboItems(combo.getComboItemsJson());
        if (spec == null || spec.items().isEmpty()) {
            notes.add("套票[" + combo.getName() + "]未配置组合明细，已跳过");
            return null;
        }

        boolean[] covered = new boolean[candidatesPerVisitor.size()];
        int sets;
        if (spec.perVisitor()) {
            // 联票模式：能买齐全部构成票种的游客数 = 可售套数（每人覆盖全部构成票种）
            List<Integer> eligible = new ArrayList<>();
            for (int i = 0; i < candidatesPerVisitor.size(); i++) {
                int index = i;
                boolean allMatched = spec.items().stream()
                        .allMatch(requirement -> containsType(candidatesPerVisitor.get(index), requirement.ticketTypeId()));
                if (allMatched) {
                    eligible.add(i);
                }
            }
            sets = eligible.size();
            if (sets == 0) {
                notes.add("套票[" + combo.getName() + "]需要游客可购买全部构成票种，当前游客构成无人满足，已跳过");
                return null;
            }
            for (int index : eligible) {
                covered[index] = true;
            }
        } else {
            // 家庭套票模式：构成项之间不复用游客；约束紧（可买人数少）的构成项先分配
            sets = 1;
            List<ComboRequirement> sorted = spec.items().stream()
                    .sorted(Comparator.comparingInt(requirement -> matchVisitors(candidatesPerVisitor,
                            requirement.ticketTypeId(), covered).size()))
                    .toList();
            for (ComboRequirement requirement : sorted) {
                List<Integer> matched = matchVisitors(candidatesPerVisitor, requirement.ticketTypeId(), covered);
                if (matched.size() < requirement.quantity()) {
                    notes.add("套票[" + combo.getName() + "]需要 " + requirement.quantity() + " 位游客购买票种 "
                            + requirement.ticketTypeId() + "，当前游客构成仅剩 " + matched.size() + " 位适用，已跳过");
                    return null;
                }
                for (int i = 0; i < requirement.quantity(); i++) {
                    covered[matched.get(i)] = true;
                }
            }
        }

        // 限购校验：联票按套数校验，家庭套票固定 1 套
        if (!checkPerOrderLimit(ticketTypes, combo.getId(), sets, notes)) {
            return null;
        }

        ComboPlan plan = new ComboPlan();
        BigDecimal comboPrice = PricingRuleEngine.resolveDailyPrice(combo, holiday);
        ComboPlan.ComboItem comboItem = new ComboPlan.ComboItem();
        comboItem.setTicketTypeId(combo.getId());
        comboItem.setTicketName(combo.getName());
        comboItem.setUnitPrice(comboPrice);
        comboItem.setQuantity(sets);
        comboItem.setSubtotal(comboPrice.multiply(BigDecimal.valueOf(sets)));
        plan.addItem(comboItem);

        // 剩余游客按最低价单票聚合
        Map<Long, List<Candidate>> remaining = new LinkedHashMap<>();
        for (int i = 0; i < candidatesPerVisitor.size(); i++) {
            if (covered[i]) {
                continue;
            }
            Candidate best = candidatesPerVisitor.get(i).stream()
                    .min(Comparator.comparing(Candidate::price))
                    .orElseThrow();
            remaining.computeIfAbsent(best.ticketTypeId(), key -> new ArrayList<>()).add(best);
        }
        for (Map.Entry<Long, List<Candidate>> entry : remaining.entrySet()) {
            Candidate sample = entry.getValue().get(0);
            int quantity = entry.getValue().size();
            if (!checkPerOrderLimit(ticketTypes, sample.ticketTypeId(), quantity, notes)) {
                return null;
            }
            plan.addItem(item(sample, quantity));
        }
        plan.setRemark("套票替代：" + combo.getName() + (sets > 1 ? " ×" + sets : ""));
        return plan;
    }

    /**
     * 判断游客候选中是否包含指定票种
     *
     * @param candidates   游客候选
     * @param ticketTypeId 票种id
     * @return 是否包含
     */
    private static boolean containsType(List<Candidate> candidates, Long ticketTypeId) {
        return candidates.stream().anyMatch(candidate -> candidate.ticketTypeId().equals(ticketTypeId));
    }

    /**
     * 在游客候选中查找可购买指定票种、且未被覆盖的游客下标
     *
     * @param candidatesPerVisitor 每个游客的单票候选
     * @param ticketTypeId         目标票种id
     * @param covered              已覆盖标记
     * @return 适用游客的下标列表
     */
    private static List<Integer> matchVisitors(List<List<Candidate>> candidatesPerVisitor,
                                               Long ticketTypeId, boolean[] covered) {
        List<Integer> matched = new ArrayList<>();
        for (int i = 0; i < candidatesPerVisitor.size(); i++) {
            if (covered[i]) {
                continue;
            }
            if (containsType(candidatesPerVisitor.get(i), ticketTypeId)) {
                matched.add(i);
            }
        }
        return matched;
    }

    /**
     * 每单限购校验（需求文档 7.1：超出 per_order_limit 的组合非法）
     *
     * @param ticketTypes  票种全集
     * @param ticketTypeId 票种id
     * @param quantity     本方案中该票种总数量
     * @param notes        规则说明收集器
     * @return true=合法
     */
    private static boolean checkPerOrderLimit(List<TicketType> ticketTypes, Long ticketTypeId,
                                              int quantity, List<String> notes) {
        TicketType ticketType = ticketTypes.stream()
                .filter(t -> t.getId().equals(ticketTypeId))
                .findFirst()
                .orElse(null);
        if (ticketType != null && ticketType.getPerOrderLimit() != null && quantity > ticketType.getPerOrderLimit()) {
            notes.add("票种[" + ticketType.getName() + "]每单限购 " + ticketType.getPerOrderLimit()
                    + " 张，本方案需 " + quantity + " 张，已剔除");
            return false;
        }
        return true;
    }

    /**
     * 构造明细项
     *
     * @param candidate 单票候选
     * @param quantity  数量
     * @return 明细项
     */
    private static ComboPlan.ComboItem item(Candidate candidate, int quantity) {
        ComboPlan.ComboItem comboItem = new ComboPlan.ComboItem();
        comboItem.setTicketTypeId(candidate.ticketTypeId());
        comboItem.setTicketName(candidate.ticketName());
        comboItem.setUnitPrice(candidate.price());
        comboItem.setQuantity(quantity);
        comboItem.setSubtotal(candidate.price().multiply(BigDecimal.valueOf(quantity)));
        return comboItem;
    }

    /**
     * 解析套票组合明细 JSON，兼容两种格式：
     * <pre>
     * [{"ticketTypeId":1,"quantity":2}]                              → 家庭套票语义（perVisitor=false）
     * {"items":[{"ticketTypeId":1,"quantity":1}],"perVisitor":true}  → 联票语义（一人覆盖全部票种）
     * </pre>
     *
     * @param json 明细 JSON
     * @return 套票构成说明；解析失败返回 null
     */
    private static ComboSpec parseComboItems(String json) {
        if (json == null || json.isBlank()) {
            return null;
        }
        try {
            JsonNode root = JsonUtil.readTree(json);
            JsonNode itemsNode = root.isArray() ? root : root.path("items");
            JsonNode perVisitorNode = root.path("perVisitor");
            boolean perVisitor = !root.isArray() && perVisitorNode.isBoolean() && perVisitorNode.booleanValue();
            List<ComboRequirement> requirements = new ArrayList<>();
            if (itemsNode.isArray()) {
                for (JsonNode node : itemsNode) {
                    JsonNode ticketTypeIdNode = node.path("ticketTypeId");
                    JsonNode quantityNode = node.path("quantity");
                    Long ticketTypeId = ticketTypeIdNode.isNumber() ? ticketTypeIdNode.longValue() : null;
                    int quantity = quantityNode.isNumber() ? quantityNode.intValue() : 1;
                    if (ticketTypeId != null && quantity > 0) {
                        requirements.add(new ComboRequirement(ticketTypeId, quantity));
                    }
                }
            }
            return new ComboSpec(requirements, perVisitor);
        } catch (Exception e) {
            log.warn("套票组合明细 JSON 解析失败：{}", json, e);
            return null;
        }
    }

    /**
     * 方案去重键：明细项的票种与数量序列
     *
     * @param plan 组合方案
     * @return 去重键
     */
    private static String planKey(ComboPlan plan) {
        return plan.getItems().stream()
                .map(item -> item.getTicketTypeId() + "x" + item.getQuantity())
                .reduce((left, right) -> left + "|" + right)
                .orElse("");
    }

    /**
     * 空结果
     *
     * @return best 为空的比价结果
     */
    private static ComboCompareResult emptyResult() {
        ComboCompareResult result = new ComboCompareResult();
        result.setBest(null);
        return result;
    }
}
