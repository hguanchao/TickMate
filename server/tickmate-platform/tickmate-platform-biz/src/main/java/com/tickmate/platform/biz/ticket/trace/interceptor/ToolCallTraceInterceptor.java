package com.tickmate.platform.biz.ticket.trace.interceptor;

import com.alibaba.cloud.ai.graph.agent.interceptor.ToolCallHandler;
import com.alibaba.cloud.ai.graph.agent.interceptor.ToolCallRequest;
import com.alibaba.cloud.ai.graph.agent.interceptor.ToolCallResponse;
import com.alibaba.cloud.ai.graph.agent.interceptor.ToolInterceptor;
import com.tickmate.common.core.utils.StrUtil;
import com.tickmate.platform.biz.ticket.trace.ChatTraceContext;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * Agent 工具调用追踪拦截器
 *
 * <p>通俗说明：Agent 每次调用工具（查票/查政策/比价）都会经过这里，把工具名、入参摘要、
 * 成败、耗时记进当前线程的 {@link ChatTraceContext}（随 ASSISTANT 消息的 tool_calls 字段落库），
 * 并输出 debug 日志。只采集不改行为。</p>
 *
 * <p>在系统里的角色：挂在 ScenicTicketAgent 的 ReactAgent 拦截器链上。</p>
 *
 * @author hguanchao
 */
@Slf4j
@Component
public class ToolCallTraceInterceptor extends ToolInterceptor {

    /** 工具入参摘要最大保存长度 */
    private static final int MAX_TEXT_LENGTH = 500;

    /**
     * 获取拦截器名称
     *
     * @return 拦截器名称
     */
    @Override
    public String getName() {
        return "tool_call_trace";
    }

    /**
     * 拦截 Agent 的工具调用：采集轨迹后原样返回工具执行结果
     *
     * @param request 工具调用请求
     * @param handler 工具调用处理器
     * @return 工具调用响应
     */
    @Override
    public ToolCallResponse interceptToolCall(ToolCallRequest request, ToolCallHandler handler) {
        long start = System.currentTimeMillis();
        try {
            ToolCallResponse response = handler.call(request);
            boolean success = response == null || !response.isError();
            String result = response == null ? null : response.getResult();
            ChatTraceContext.recordToolCall(request.getToolName(), request.getArguments(),
                    success, System.currentTimeMillis() - start, success ? null : truncate(result));
            log.debug("工具调用完成：tool={}, success={}, durationMs={}",
                    request.getToolName(), success, System.currentTimeMillis() - start);
            return response;
        } catch (RuntimeException e) {
            // 工具抛异常时同样记录一条失败轨迹，再把异常继续向上抛
            String message = e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage();
            ChatTraceContext.recordToolCall(request.getToolName(), request.getArguments(),
                    false, System.currentTimeMillis() - start, truncate(message));
            log.warn("工具调用失败：tool={}, error={}", request.getToolName(), message);
            throw e;
        }
    }

    /**
     * 截断过长文本
     *
     * @param value 原始文本
     * @return 截断后的文本
     */
    private String truncate(String value) {
        if (StrUtil.isBlank(value) || value.length() <= MAX_TEXT_LENGTH) {
            return value;
        }
        return value.substring(0, MAX_TEXT_LENGTH);
    }
}
