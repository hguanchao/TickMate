package com.tickmate.platform.biz.ticket.trace;

import com.tickmate.common.core.utils.JsonUtil;
import lombok.Data;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * 对话调用追踪上下文：一次会话问答内采集模型与工具调用轨迹
 *
 * <p>通俗说明：Agent 一次回答里可能多次调模型、多次调工具，这些轨迹由拦截器
 * 顺手记在当前线程的上下文里，回答结束后由会话服务统一取出，随 ASSISTANT 消息
 * 一起落库（token 用量写 ts_chat_message，工具调用写 tool_calls 字段）。</p>
 *
 * <p>在系统里的角色：ModelCallTraceInterceptor / ToolCallTraceInterceptor 采集，
 * ChatServiceImpl 消费后 clear，避免线程复用串数据。</p>
 *
 * @author hguanchao
 */
public final class ChatTraceContext {

    /** 工具调用轨迹文本最大保存长度 */
    private static final int MAX_TEXT_LENGTH = 500;

    private static final ThreadLocal<Context> HOLDER = new ThreadLocal<>();

    /** 工具调用轨迹 */
    @Data
    public static class ToolCallTrace {

        /** 工具名 */
        private String toolName;

        /** 入参摘要（截断） */
        private String arguments;

        /** 是否成功 */
        private boolean success;

        /** 耗时毫秒 */
        private long durationMs;

        /** 失败原因（成功时为空） */
        private String error;
    }

    /**
     * 待推送前端的结构化卡片（ADR-004：卡片字段服务端生成，模型只转述）
     */
    @Data
    public static class Card {

        /** 卡片类型 PREVIEW_ORDER=订单预览卡 */
        private String type;

        /** 卡片数据（对象，由会话服务 JSON 化下发） */
        private Object data;
    }

    /**
     * 会话调用上下文
     */
    @Data
    public static class Context {

        /** 会话 id */
        private Long sessionId;

        /** 会话编号 */
        private String sessionNo;

        /** 模型名 */
        private String model;

        /** 提示 tokens（多次模型调用累加） */
        private Integer promptTokens;

        /** 补全 tokens（多次模型调用累加） */
        private Integer completionTokens;

        /** 累计成本（元） */
        private BigDecimal cost = BigDecimal.ZERO;

        /** 工具调用轨迹列表 */
        private List<ToolCallTrace> toolCalls = new ArrayList<>();

        /** 本轮引用来源（政策工具命中时记录，评测引用命中判分与前端展示用） */
        private List<Map<String, String>> citations = new ArrayList<>();

        /** 待推送前端的结构化卡片（如订单预览卡），回答结束后统一下发 */
        private List<Card> cards = new ArrayList<>();

        /**
         * 累加一次模型调用的 token 用量与成本
         *
         * @param promptTokens     提示 tokens
         * @param completionTokens 补全 tokens
         */
        void mergeUsage(Integer promptTokens, Integer completionTokens) {
            if (promptTokens != null) {
                this.promptTokens = this.promptTokens == null ? promptTokens : this.promptTokens + promptTokens;
            }
            if (completionTokens != null) {
                this.completionTokens = this.completionTokens == null
                        ? completionTokens : this.completionTokens + completionTokens;
            }
        }

        /**
         * 追加成本
         *
         * @param amount 金额（元）
         */
        void addCost(BigDecimal amount) {
            if (amount != null) {
                this.cost = this.cost.add(amount).setScale(4, RoundingMode.HALF_UP);
            }
        }
    }

    /** 工具类禁止外部实例化 */
    private ChatTraceContext() {
    }

    /**
     * 绑定当前线程的会话上下文
     *
     * @param sessionId 会话 id
     * @param sessionNo 会话编号
     */
    public static void bind(Long sessionId, String sessionNo) {
        Context context = new Context();
        context.setSessionId(sessionId);
        context.setSessionNo(sessionNo);
        HOLDER.set(context);
    }

    /**
     * 当前线程是否已绑定上下文
     *
     * @return true=已绑定
     */
    public static boolean isBound() {
        return HOLDER.get() != null;
    }

    /**
     * 取当前上下文
     *
     * @return 上下文，未绑定时返回 null
     */
    public static Context get() {
        return HOLDER.get();
    }

    /**
     * 记录一次模型调用的用量与成本（未绑定时忽略）
     *
     * @param model            模型名
     * @param promptTokens     提示 tokens
     * @param completionTokens 补全 tokens
     */
    public static void recordModelUsage(String model, Integer promptTokens, Integer completionTokens) {
        Context context = HOLDER.get();
        if (context == null) {
            return;
        }
        if (model != null && context.getModel() == null) {
            context.setModel(model);
        }
        context.mergeUsage(promptTokens, completionTokens);
        context.addCost(LlmCostCalculator.calculate(model, promptTokens, completionTokens));
    }

    /**
     * 记录一次工具调用（未绑定时忽略）
     *
     * @param toolName   工具名
     * @param arguments  入参 JSON
     * @param success    是否成功
     * @param durationMs 耗时毫秒
     * @param error      失败原因
     */
    public static void recordToolCall(String toolName, String arguments, boolean success,
                                      long durationMs, String error) {
        Context context = HOLDER.get();
        if (context == null) {
            return;
        }
        ToolCallTrace trace = new ToolCallTrace();
        trace.setToolName(toolName);
        trace.setArguments(truncate(arguments));
        trace.setSuccess(success);
        trace.setDurationMs(durationMs);
        trace.setError(truncate(error));
        context.getToolCalls().add(trace);
    }

    /**
     * 记录一张待推送前端的结构化卡片（未绑定时忽略）
     *
     * @param type 卡片类型
     * @param data 卡片数据
     */
    public static void recordCard(String type, Object data) {
        Context context = HOLDER.get();
        if (context == null) {
            return;
        }
        Card card = new Card();
        card.setType(type);
        card.setData(data);
        context.getCards().add(card);
    }

    /**
     * 取出并清空本轮卡片（消费一次）
     *
     * @return 卡片列表（可能为空）
     */
    public static List<Card> takeCards() {
        Context context = HOLDER.get();
        if (context == null || context.getCards().isEmpty()) {
            return List.of();
        }
        List<Card> cards = new ArrayList<>(context.getCards());
        context.getCards().clear();
        return cards;
    }

    /**
     * 记录本轮引用来源（政策工具命中时调用；未绑定上下文或空引用时忽略）
     *
     * @param citations 引用列表（元素含 title/sourceUrl/effectiveDate）
     */
    public static void recordCitations(List<Map<String, String>> citations) {
        Context context = HOLDER.get();
        if (context == null || citations == null || citations.isEmpty()) {
            return;
        }
        context.getCitations().addAll(citations);
    }

    /**
     * 引用来源序列化为 JSON（落 hit_urls 字段）
     *
     * @return JSON 文本，无引用返回 null
     */
    public static String citationsJson() {
        Context context = HOLDER.get();
        if (context == null || context.getCitations().isEmpty()) {
            return null;
        }
        return JsonUtil.toJson(context.getCitations());
    }

    /**
     * 工具调用轨迹序列化为 JSON（落 tool_calls 字段）
     *
     * @return JSON 文本，无轨迹返回 null
     */
    public static String toolCallsJson() {
        Context context = HOLDER.get();
        if (context == null || context.getToolCalls().isEmpty()) {
            return null;
        }
        return JsonUtil.toJson(context.getToolCalls());
    }

    /**
     * 取当前会话编号（日志展示用）
     *
     * @return 会话编号，未绑定时返回 "-"
     */
    public static String sessionNoForLog() {
        Context context = HOLDER.get();
        return context == null || context.getSessionNo() == null ? "-" : context.getSessionNo();
    }

    /**
     * 清理线程上下文（请求结束必须调用，防止线程复用串数据）
     */
    public static void clear() {
        HOLDER.remove();
    }

    /**
     * 截断过长文本
     *
     * @param value 原始文本
     * @return 截断后的文本
     */
    private static String truncate(String value) {
        if (value == null || value.length() <= MAX_TEXT_LENGTH) {
            return value;
        }
        return value.substring(0, MAX_TEXT_LENGTH);
    }
}
