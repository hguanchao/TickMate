package com.tickmate.platform.biz;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * TickMate 景点门票对话式智能购票平台 启动类
 * <p>
 * 单体多模块架构（ADR-001）：不走 Gateway/Nacos/Feign，
 * 使用 {@code @SpringBootApplication} 原生注解即可；
 * Mapper 扫描覆盖业务包（M1 起 ticket 域 mapper 落在 ticket.mapper 时自动纳入）；
 * {@code @EnableScheduling} 供订单超时关闭等定时任务使用（M3）。
 *
 * @author hguanchao
 */
@SpringBootApplication
@EnableScheduling
@MapperScan({"com.tickmate.platform.biz.system.mapper", "com.tickmate.platform.biz.ticket.mapper",
        "com.tickmate.platform.biz.chat.mapper"})
public class TickMateApplication {

    public static void main(String[] args) {
        SpringApplication.run(TickMateApplication.class, args);
    }
}
