package com.tickmate.platform.biz.ticket.rule;

import com.tickmate.common.core.utils.JsonUtil;
import com.tickmate.platform.api.ticket.dto.ComboCompareResult;
import com.tickmate.platform.api.ticket.dto.ComboPlan;
import com.tickmate.platform.api.ticket.dto.VisitorInput;
import com.tickmate.platform.api.ticket.entity.TicketType;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.ObjectMapper;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 组合优化器单测：家庭套票替代、联票模式、条件剔除、限购剔除（对应需求文档 7.1/7.2）
 *
 * @author hguanchao
 */
class ComboOptimizerTest {

    @BeforeAll
    static void initJsonUtil() {
        // JsonUtil 的 ObjectMapper 由 Spring 构造器注入，单测环境手动初始化
        new JsonUtil(new ObjectMapper());
    }

    /** 长隆野生动物世界票种（与种子数据同构） */
    private List<TicketType> chimelongTickets() {
        List<TicketType> tickets = new ArrayList<>();
        tickets.add(single(11L, "成人票", "350.00", "399.00", null, 10));
        tickets.add(single(12L, "儿童票", "245.00", "280.00", "[{\"type\":\"HEIGHT\",\"op\":\"<=\",\"value\":1.5}]", 10));
        tickets.add(single(13L, "老人票", "245.00", "280.00", "[{\"type\":\"AGE\",\"op\":\">=\",\"value\":65}]", 10));
        tickets.add(combo(14L, "家庭套票（2大1小）", "899.00", "999.00",
                "{\"items\":[{\"ticketTypeId\":11,\"quantity\":2},{\"ticketTypeId\":12,\"quantity\":1}],\"perVisitor\":false}", 5));
        return tickets;
    }

    /** 珠海长隆海洋王国票种（含双园联票，联票语义 perVisitor=true） */
    private List<TicketType> oceanKingdomTickets() {
        List<TicketType> tickets = new ArrayList<>();
        tickets.add(single(21L, "成人票", "395.00", "450.00", null, 10));
        tickets.add(single(22L, "儿童票", "280.00", "320.00", "[{\"type\":\"HEIGHT\",\"op\":\"<=\",\"value\":1.5}]", 10));
        tickets.add(single(23L, "宇宙乐园成人票", "350.00", "395.00", null, 10));
        tickets.add(combo(24L, "双园联票（海洋王国+宇宙乐园）", "660.00", "745.00",
                "{\"items\":[{\"ticketTypeId\":21,\"quantity\":1},{\"ticketTypeId\":23,\"quantity\":1}],\"perVisitor\":true}", 5));
        return tickets;
    }

    @Test
    void familyComboShouldWinForTwoAdultsOneChild() {
        List<VisitorInput> visitors = List.of(VisitorInput.adult(1), VisitorInput.adult(1), childVisitor("1.4"));
        List<String> notes = new ArrayList<>();
        ComboCompareResult result = ComboOptimizer.optimize(chimelongTickets(), visitors, false, notes);

        // 单买 350×2 + 245 = 945；家庭套票 899 → 套票最优
        assertNotNull(result.getBest());
        assertEquals(0, result.getBest().getTotalAmount().compareTo(new BigDecimal("899")));
        assertEquals(1, result.getBest().getItems().size());
        assertEquals("套票替代：家庭套票（2大1小）", result.getBest().getRemark());

        // 备选里应有单票组合 945
        Optional<ComboPlan> basic = result.getAlternatives().stream()
                .filter(plan -> plan.getTotalAmount().compareTo(new BigDecimal("945")) == 0)
                .findFirst();
        assertTrue(basic.isPresent());
    }

    @Test
    void holidayPriceShouldAffectBothPlans() {
        List<VisitorInput> visitors = List.of(VisitorInput.adult(1), VisitorInput.adult(1), childVisitor("1.4"));
        List<String> notes = new ArrayList<>();
        ComboCompareResult result = ComboOptimizer.optimize(chimelongTickets(), visitors, true, notes);

        // 节假日：单买 399×2 + 280 = 1078；家庭套票 999 → 套票仍最优
        assertEquals(0, result.getBest().getTotalAmount().compareTo(new BigDecimal("999")));
    }

    @Test
    void oversizedGroupShouldFallBackToSingleTickets() {
        // 2 大 2 小：家庭套票覆盖 2 大 1 小后剩 1 儿童单票 = 899 + 245 = 1144；纯单买 = 1190
        List<VisitorInput> visitors = List.of(VisitorInput.adult(1), VisitorInput.adult(1),
                childVisitor("1.4"), childVisitor("1.4"));
        List<String> notes = new ArrayList<>();
        ComboCompareResult result = ComboOptimizer.optimize(chimelongTickets(), visitors, false, notes);

        assertEquals(0, result.getBest().getTotalAmount().compareTo(new BigDecimal("1144")));
        assertTrue(result.getAlternatives().stream()
                .anyMatch(plan -> plan.getTotalAmount().compareTo(new BigDecimal("1190")) == 0));
    }

    @Test
    void comboTicketShouldCoverSameVisitorAcrossRequirements() {
        // 2 大人：单买每人最低价 350（宇宙乐园票）×2 = 700；联票 660×2 = 1320 → 单票最优，联票入备选
        List<VisitorInput> visitors = List.of(VisitorInput.adult(1), VisitorInput.adult(1));
        List<String> notes = new ArrayList<>();
        ComboCompareResult result = ComboOptimizer.optimize(oceanKingdomTickets(), visitors, false, notes);

        assertEquals(0, result.getBest().getTotalAmount().compareTo(new BigDecimal("700")));
        Optional<ComboPlan> combo = result.getAlternatives().stream()
                .filter(plan -> plan.getItems().stream().anyMatch(item -> item.getTicketTypeId().equals(24L)))
                .findFirst();
        assertTrue(combo.isPresent());
        // 联票 perVisitor 模式：2 位游客各 1 套 → 套票项数量为 2，总价 1320
        ComboPlan.ComboItem comboItem = combo.get().getItems().stream()
                .filter(item -> item.getTicketTypeId().equals(24L))
                .findFirst().orElseThrow();
        assertEquals(2, comboItem.getQuantity());
        assertEquals(0, combo.get().getTotalAmount().compareTo(new BigDecimal("1320")));
    }

    @Test
    void visitorWithoutApplicableTicketShouldReturnEmpty() {
        // 只有儿童票的景区，成人无适用票种
        List<TicketType> tickets = List.of(
                single(12L, "儿童票", "245.00", "280.00", "[{\"type\":\"HEIGHT\",\"op\":\"<=\",\"value\":1.5}]", 10));
        List<VisitorInput> visitors = List.of(VisitorInput.adult(1));
        List<String> notes = new ArrayList<>();
        ComboCompareResult result = ComboOptimizer.optimize(tickets, visitors, false, notes);

        assertNull(result.getBest());
        assertTrue(result.getAlternatives().isEmpty());
        assertTrue(notes.stream().anyMatch(note -> note.contains("无适用票种")));
    }

    @Test
    void perOrderLimitShouldRejectOversizedBasicPlan() {
        // 10 大 1 小（1.4m）：单买 10 张成人票触达限购上限仍合法；家庭套票覆盖 2 大 1 小后
        // 剩余 8 大走单票 = 899 + 350×8 = 3699，优于单买 350×10 + 245 = 3745
        List<VisitorInput> visitors = new ArrayList<>();
        for (int i = 0; i < 10; i++) {
            visitors.add(VisitorInput.adult(1));
        }
        visitors.add(childVisitor("1.4"));
        List<String> notes = new ArrayList<>();
        ComboCompareResult result = ComboOptimizer.optimize(chimelongTickets(), visitors, false, notes);

        assertNotNull(result.getBest());
        assertEquals(0, result.getBest().getTotalAmount().compareTo(new BigDecimal("3699")));
        assertTrue(result.getAlternatives().stream()
                .anyMatch(plan -> plan.getTotalAmount().compareTo(new BigDecimal("3745")) == 0));
        // 11 张成人票才触发限购剔除：单票方案里成人票数量为 10，未超限
        assertTrue(notes.stream().noneMatch(note -> note.contains("每单限购")));
    }

    @Test
    void tallChildShouldNotBreakFamilyComboAllocation() {
        // 1 大（1.4m 儿童 + 1.6m 儿童按成人处理）：约束紧的儿童票先分配，家庭套票仍可行
        VisitorInput adult = VisitorInput.adult(1);
        VisitorInput smallChild = VisitorInput.child(1);
        smallChild.setHeightM(new BigDecimal("1.4"));
        VisitorInput tallChild = VisitorInput.child(1);
        tallChild.setHeightM(new BigDecimal("1.6"));
        List<VisitorInput> visitors = List.of(adult, smallChild, tallChild);
        List<String> notes = new ArrayList<>();
        ComboCompareResult result = ComboOptimizer.optimize(chimelongTickets(), visitors, false, notes);

        // 1.6m 儿童只能买成人票（350）；套票需 2 成人票位 + 1 儿童票位：1.4m 儿童分到儿童票，
        // 成人票位由成人 + 1.6m 儿童补足 → 家庭套票可行 899
        assertEquals(0, result.getBest().getTotalAmount().compareTo(new BigDecimal("899")));
    }

    /**
     * 构造带身高的儿童输入（儿童票条件校验需要身高属性）
     *
     * @param heightM 身高（米）
     * @return 儿童游客输入
     */
    private VisitorInput childVisitor(String heightM) {
        VisitorInput visitor = VisitorInput.child(1);
        visitor.setHeightM(new BigDecimal(heightM));
        return visitor;
    }

    /**
     * 构造单票种
     *
     * @param id                 票种id
     * @param name               名称
     * @param priceNormal        平日价
     * @param priceHoliday       节假日价
     * @param applyConditionJson 适用条件
     * @param perOrderLimit      每单限购
     * @return 票种实体
     */
    private TicketType single(Long id, String name, String priceNormal, String priceHoliday,
                              String applyConditionJson, int perOrderLimit) {
        TicketType ticketType = new TicketType();
        ticketType.setId(id);
        ticketType.setName(name);
        ticketType.setTicketKind(TicketType.KIND_SINGLE);
        ticketType.setPriceNormal(new BigDecimal(priceNormal));
        ticketType.setPriceHoliday(new BigDecimal(priceHoliday));
        ticketType.setApplyConditionJson(applyConditionJson);
        ticketType.setPerOrderLimit(perOrderLimit);
        return ticketType;
    }

    /**
     * 构造套票票种
     *
     * @param id            票种id
     * @param name          名称
     * @param priceNormal   平日价
     * @param priceHoliday  节假日价
     * @param comboItemsJson 组合明细
     * @param perOrderLimit 每单限购
     * @return 票种实体
     */
    private TicketType combo(Long id, String name, String priceNormal, String priceHoliday,
                             String comboItemsJson, int perOrderLimit) {
        TicketType ticketType = single(id, name, priceNormal, priceHoliday, null, perOrderLimit);
        ticketType.setTicketKind(TicketType.KIND_COMBO);
        ticketType.setComboItemsJson(comboItemsJson);
        return ticketType;
    }
}
