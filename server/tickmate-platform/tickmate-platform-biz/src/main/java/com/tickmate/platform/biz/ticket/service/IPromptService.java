package com.tickmate.platform.biz.ticket.service;

/**
 * 提示词模板服务
 *
 * <p>通俗说明：系统提示词统一放在 classpath 的 prompts/{name}.md 里维护，
 * Agent 编排代码只传模板名取内容，不在 Java 里硬编码提示词。</p>
 *
 * <p>在系统里的角色：ScenicTicketAgent 取 scenic-ticket-agent 模板；
 * 接口预留后续扩展（M4 知识管理页的草稿/发布版本管理届时接 DB 实现）。</p>
 *
 * @author hguanchao
 */
public interface IPromptService {

    /**
     * 获取提示词模板
     *
     * @param name 模板名（不含 .md 后缀）
     * @return 提示词内容
     */
    String get(String name);
}
