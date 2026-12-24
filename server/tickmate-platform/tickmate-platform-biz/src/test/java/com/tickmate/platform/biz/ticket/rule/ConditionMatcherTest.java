package com.tickmate.platform.biz.ticket.rule;

import com.tickmate.common.core.utils.JsonUtil;
import com.tickmate.platform.api.ticket.dto.VisitorInput;
import com.tickmate.platform.api.ticket.entity.TicketType;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.ObjectMapper;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 票种适用条件校验单测：身高/年龄/证件三类条件与缺失属性场景
 *
 * @author hguanchao
 */
class ConditionMatcherTest {

    @BeforeAll
    static void initJsonUtil() {
        // JsonUtil 的 ObjectMapper 由 Spring 构造器注入，单测环境手动初始化
        new JsonUtil(new ObjectMapper());
    }

    private TicketType ticket(String conditionJson) {
        TicketType ticketType = new TicketType();
        ticketType.setId(1L);
        ticketType.setName("测试票种");
        ticketType.setApplyConditionJson(conditionJson);
        return ticketType;
    }

    @Test
    void noConditionShouldMatchEveryone() {
        TicketType adultTicket = ticket(null);
        assertTrue(ConditionMatcher.matches(adultTicket, child("1.6")));
        assertTrue(ConditionMatcher.matches(adultTicket, VisitorInput.adult(1)));
    }

    @Test
    void heightConditionShouldFilterTallChild() {
        TicketType childTicket = ticket("[{\"type\":\"HEIGHT\",\"op\":\"<=\",\"value\":1.5}]");
        assertTrue(ConditionMatcher.matches(childTicket, child("1.4")));
        assertTrue(ConditionMatcher.matches(childTicket, child("1.5")));
        assertFalse(ConditionMatcher.matches(childTicket, child("1.6")));
        // 缺少身高属性时视为不满足
        assertFalse(ConditionMatcher.matches(childTicket, child(null)));
    }

    @Test
    void ageConditionShouldFilterYoungVisitor() {
        TicketType seniorTicket = ticket("[{\"type\":\"AGE\",\"op\":\">=\",\"value\":65}]");
        VisitorInput senior = new VisitorInput();
        senior.setType(com.tickmate.platform.api.ticket.enums.VisitorType.SENIOR);
        senior.setCount(1);
        senior.setAge(66);
        assertTrue(ConditionMatcher.matches(seniorTicket, senior));

        VisitorInput middleAged = new VisitorInput();
        middleAged.setType(com.tickmate.platform.api.ticket.enums.VisitorType.ADULT);
        middleAged.setCount(1);
        middleAged.setAge(40);
        assertFalse(ConditionMatcher.matches(seniorTicket, middleAged));
    }

    @Test
    void certConditionShouldRequireStudentCert() {
        TicketType studentTicket = ticket("[{\"type\":\"CERT\",\"value\":\"STUDENT\"}]");
        VisitorInput student = new VisitorInput();
        student.setType(com.tickmate.platform.api.ticket.enums.VisitorType.STUDENT);
        student.setCount(1);
        student.setCertType("STUDENT");
        assertTrue(ConditionMatcher.matches(studentTicket, student));

        VisitorInput adult = new VisitorInput();
        adult.setType(com.tickmate.platform.api.ticket.enums.VisitorType.ADULT);
        adult.setCount(1);
        assertFalse(ConditionMatcher.matches(studentTicket, adult));
    }

    @Test
    void malformedConditionShouldFallbackToUnconditional() {
        TicketType broken = ticket("not-a-json");
        assertTrue(ConditionMatcher.matches(broken, VisitorInput.adult(1)));
    }

    /**
     * 构造儿童输入
     *
     * @param heightM 身高（米）
     * @return 儿童游客输入
     */
    private VisitorInput child(String heightM) {
        VisitorInput visitor = VisitorInput.child(1);
        visitor.setHeightM(heightM == null ? null : new BigDecimal(heightM));
        return visitor;
    }
}
