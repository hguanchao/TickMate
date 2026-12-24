package com.tickmate.platform.biz.ticket.trace.interceptor;

import com.alibaba.cloud.ai.graph.agent.interceptor.ModelCallHandler;
import com.alibaba.cloud.ai.graph.agent.interceptor.ModelInterceptor;
import com.alibaba.cloud.ai.graph.agent.interceptor.ModelRequest;
import com.alibaba.cloud.ai.graph.agent.interceptor.ModelResponse;
import com.tickmate.platform.biz.ticket.trace.ChatTraceContext;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.metadata.ChatResponseMetadata;
import org.springframework.ai.chat.metadata.Usage;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.stereotype.Component;

/**
 * Agent 模型调用追踪拦截器
 *
 * <p>通俗说明：Agent 每次向大模型发请求都会经过这里，把模型名、输入/输出 token 数
 * 与估算成本记进当前线程的 {@link ChatTraceContext}（由会话服务随 ASSISTANT 消息落库），
 * 并输出 debug 日志。只采集不改行为。</p>
 *
 * <p>在系统里的角色：挂在 ScenicTicketAgent 的 ReactAgent 拦截器链上；
 * 会话维度成本汇总由 ts_chat_message 聚合，不再单设 trace 表。</p>
 *
 * @author hguanchao
 */
@Slf4j
@Component
public class ModelCallTraceInterceptor extends ModelInterceptor {

    /**
     * 获取拦截器名称
     *
     * @return 拦截器名称
     */
    @Override
    public String getName() {
        return "model_call_trace";
    }

    /**
     * 拦截 Agent 的模型调用：执行后回填 token 用量与成本到会话上下文
     *
     * @param request 模型调用请求
     * @param handler 模型调用处理器
     * @return 模型调用响应
     */
    @Override
    public ModelResponse interceptModel(ModelRequest request, ModelCallHandler handler) {
        long start = System.currentTimeMillis();
        ModelResponse response = handler.call(request);
        if (ChatTraceContext.isBound()) {
            fillUsage(response);
            log.debug("模型调用完成：session={}, model={}, durationMs={}",
                    ChatTraceContext.get().getSessionNo(),
                    ChatTraceContext.get().getModel(),
                    System.currentTimeMillis() - start);
        }
        return response;
    }

    /**
     * 从模型响应元数据提取用量并记入上下文
     *
     * @param response 模型调用响应
     */
    private void fillUsage(ModelResponse response) {
        if (response == null) {
            return;
        }
        ChatResponse chatResponse = response.getChatResponse();
        if (chatResponse == null) {
            return;
        }
        ChatResponseMetadata metadata = chatResponse.getMetadata();
        if (metadata == null) {
            return;
        }
        Usage usage = metadata.getUsage();
        if (usage == null) {
            return;
        }
        ChatTraceContext.recordModelUsage(metadata.getModel(),
                usage.getPromptTokens(), usage.getCompletionTokens());
    }
}
