package com.tickmate.platform.biz.ticket.agent;

import com.alibaba.cloud.ai.graph.agent.ReactAgent;
import com.alibaba.cloud.ai.graph.exception.GraphRunnerException;
import com.tickmate.common.core.exception.ServiceException;
import com.tickmate.platform.biz.ticket.agent.tool.OrderTools;
import com.tickmate.platform.biz.ticket.agent.tool.ReleaseSubscriptionTools;
import com.tickmate.platform.biz.ticket.agent.tool.ScenicTicketTools;
import com.tickmate.platform.biz.ticket.service.IPromptService;
import com.tickmate.platform.biz.ticket.trace.ChatTraceContext;
import com.tickmate.platform.biz.ticket.trace.interceptor.ModelCallTraceInterceptor;
import com.tickmate.platform.biz.ticket.trace.interceptor.ToolCallTraceInterceptor;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * 景区门票对话 Agent（单 ReactAgent + 查询工具，ADR-002）
 *
 * <p>通俗说明：对话购票是单域任务，一个 Agent 挂上查询/政策/比价三个工具就够。
 * 多轮记忆由会话服务从落库消息里组装（最近 N 条），本类只负责"带着历史对话一次模型"。</p>
 *
 * <p>在系统里的角色：ChatService 每轮调用 {@link #chat(List, String)}；
 * 模型/工具调用经 trace 拦截器采集（token 成本随 ASSISTANT 消息落库）。
 * 说明：spring-ai-alibaba 2.0.3.0 的 ReactAgent 只提供阻塞 call()，SSE 由会话层
 * 把最终回答分块推送模拟流式，前端渲染协议不变，后续换真流式只改本类与会话层。</p>
 *
 * @author hguanchao
 */
@Slf4j
@Component
@AllArgsConstructor
public class ScenicTicketAgent {

    /** Agent 名称（trace 与日志用） */
    private static final String AGENT_NAME = "scenic_ticket_agent";

    /** 提示词模板名 */
    private static final String PROMPT_NAME = "scenic-ticket-agent";

    /** 默认对话模型（spring.ai.openai 自动装配，DashScope 兼容端点） */
    private final ChatModel chatModel;

    /** 提示词模板服务 */
    private final IPromptService promptService;

    /** 模型调用追踪拦截器 */
    private final ModelCallTraceInterceptor modelTraceInterceptor;

    /** 工具调用追踪拦截器 */
    private final ToolCallTraceInterceptor toolTraceInterceptor;

    /** 门票查询工具集 */
    private final ScenicTicketTools scenicTicketTools;

    /** 订单工具集（预览/退改/订单查询，M3） */
    private final OrderTools orderTools;

    /** 放票订阅工具集（subscribe_release，M4） */
    private final ReleaseSubscriptionTools releaseSubscriptionTools;

    /**
     * 执行一轮对话
     *
     * @param messages 完整消息列表（历史 + 本轮用户消息，由会话服务组装，时间正序）
     * @return 模型回答
     */
    public AssistantMessage chat(List<Message> messages) {
        // 每轮构建一次 Agent：ReactAgent 状态由消息列表显式传入，构建即无状态可复用；
        // 与 Matps 的 TicketAgent.research 模式一致，构建开销可接受
        ReactAgent agent = ReactAgent.builder()
                .name(AGENT_NAME)
                .model(chatModel)
                .methodTools(scenicTicketTools, orderTools, releaseSubscriptionTools)
                .instruction(promptService.get(PROMPT_NAME))
                .interceptors(modelTraceInterceptor, toolTraceInterceptor)
                .build();

        List<Message> callMessages = new ArrayList<>(messages == null ? List.of() : messages);
        try {
            AssistantMessage answer = agent.call(callMessages);
            log.info("购票 Agent 本轮完成：session={}, answerChars={}", ChatTraceContext.sessionNoForLog(),
                    answer.getText() == null ? 0 : answer.getText().length());
            return answer;
        } catch (GraphRunnerException e) {
            log.error("购票 Agent 调用失败：session={}", ChatTraceContext.sessionNoForLog(), e);
            throw new ServiceException("购票助手执行失败：" + e.getMessage());
        }
    }
}
