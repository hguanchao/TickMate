package com.tickmate.common.core.context;

import com.tickmate.common.core.utils.StrUtil;
import org.slf4j.MDC;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * 统一执行上下文：把用户/租户、链路、MCP 渠道、会话追踪放到同一个 ThreadLocal 中。
 *
 * <p>Web 请求由 {@code ExecutionContextFilter} 绑定，Worker 与 MCP 入口显式绑定；
 * 所有入口在 finally 中调用 {@link #clear()}，避免线程复用串数据。</p>
 */
public final class ExecutionContext {

    public static final String TRACE_ID_KEY = "traceId";
    public static final String TASK_ID_KEY = "taskId";
    public static final String NODE_CODE_KEY = "nodeCode";
    public static final String ATTEMPT_KEY = "attempt";

    private static final ThreadLocal<Context> HOLDER = new ThreadLocal<>();

    private ExecutionContext() {
    }

    public static Context bind() {
        Context context = HOLDER.get();
        if (context == null) {
            context = new Context();
            HOLDER.set(context);
        }
        return context;
    }

    public static Context get() {
        return HOLDER.get();
    }

    public static String initTrace(String traceId) {
        String id = StrUtil.isBlank(traceId)
                ? UUID.randomUUID().toString().replace("-", "") : traceId.trim();
        bind().traceId = id;
        putMdc(TRACE_ID_KEY, id);
        return id;
    }

    public static String getTraceId() {
        Context context = get();
        return context == null ? null : context.traceId;
    }

    public static void setTaskId(Long taskId) {
        bind().taskId = taskId;
        putMdc(TASK_ID_KEY, taskId == null ? null : String.valueOf(taskId));
    }

    public static Long getTaskId() {
        Context context = get();
        return context == null ? null : context.taskId;
    }

    public static void setNode(String nodeCode, Integer attempt) {
        Context context = bind();
        context.nodeCode = nodeCode;
        context.attempt = attempt;
        putMdc(NODE_CODE_KEY, nodeCode);
        putMdc(ATTEMPT_KEY, attempt == null ? null : String.valueOf(attempt));
    }

    public static void clearNode() {
        Context context = get();
        if (context != null) {
            context.nodeCode = null;
            context.attempt = null;
        }
        MDC.remove(NODE_CODE_KEY);
        MDC.remove(ATTEMPT_KEY);
    }

    public static void clearTask() {
        Context context = get();
        if (context != null) {
            context.taskId = null;
        }
        MDC.remove(TASK_ID_KEY);
    }

    public static void clear() {
        HOLDER.remove();
        MDC.remove(TRACE_ID_KEY);
        MDC.remove(TASK_ID_KEY);
        MDC.remove(NODE_CODE_KEY);
        MDC.remove(ATTEMPT_KEY);
    }

    private static void putMdc(String key, String value) {
        if (value == null) {
            MDC.remove(key);
        } else {
            MDC.put(key, value);
        }
    }

    /**
     * 一次执行内的全部上下文数据。
     */
    public static final class Context {
        private Long userId;
        private String tenantId;
        private String account;
        private String traceId;
        private Long taskId;
        private String nodeCode;
        private Integer attempt;
        private String channel;
        private Long channelUserId;
        private Long sessionId;
        private String sessionNo;
        private String model;
        private Integer promptTokens;
        private Integer completionTokens;
        private java.math.BigDecimal cost = java.math.BigDecimal.ZERO;
        private final java.util.List<Map<String, Object>> toolCalls = new java.util.ArrayList<>();
        private final java.util.List<Map<String, String>> citations = new java.util.ArrayList<>();
        private final java.util.List<ChatCard> cards = new java.util.ArrayList<>();

        public Long getUserId() {
            return userId;
        }

        public void setUserId(Long userId) {
            this.userId = userId;
        }

        public String getTenantId() {
            return tenantId;
        }

        public void setTenantId(String tenantId) {
            this.tenantId = tenantId;
        }

        public String getAccount() {
            return account;
        }

        public void setAccount(String account) {
            this.account = account;
        }

        public String getTraceId() {
            return traceId;
        }

        public void setTraceId(String traceId) {
            this.traceId = traceId;
        }

        public Long getTaskId() {
            return taskId;
        }

        public void setTaskId(Long taskId) {
            this.taskId = taskId;
        }

        public String getNodeCode() {
            return nodeCode;
        }

        public void setNodeCode(String nodeCode) {
            this.nodeCode = nodeCode;
        }

        public Integer getAttempt() {
            return attempt;
        }

        public void setAttempt(Integer attempt) {
            this.attempt = attempt;
        }

        public String getChannel() {
            return channel;
        }

        public void setChannel(String channel) {
            this.channel = channel;
        }

        public Long getChannelUserId() {
            return channelUserId;
        }

        public void setChannelUserId(Long channelUserId) {
            this.channelUserId = channelUserId;
        }

        public Long getSessionId() {
            return sessionId;
        }

        public void setSessionId(Long sessionId) {
            this.sessionId = sessionId;
        }

        public String getSessionNo() {
            return sessionNo;
        }

        public void setSessionNo(String sessionNo) {
            this.sessionNo = sessionNo;
        }

        public String getModel() {
            return model;
        }

        public void setModel(String model) {
            this.model = model;
        }

        public Integer getPromptTokens() {
            return promptTokens;
        }

        public void setPromptTokens(Integer promptTokens) {
            this.promptTokens = promptTokens;
        }

        public Integer getCompletionTokens() {
            return completionTokens;
        }

        public void setCompletionTokens(Integer completionTokens) {
            this.completionTokens = completionTokens;
        }

        public java.math.BigDecimal getCost() {
            return cost;
        }

        public void setCost(java.math.BigDecimal cost) {
            this.cost = cost;
        }

        public java.util.List<Map<String, Object>> getToolCalls() {
            return toolCalls;
        }

        public java.util.List<Map<String, String>> getCitations() {
            return citations;
        }

        public java.util.List<ChatCard> getCards() {
            return cards;
        }

        public void mergeUsage(Integer prompt, Integer completion, java.math.BigDecimal amount) {
            if (prompt != null) {
                this.promptTokens = this.promptTokens == null ? prompt : this.promptTokens + prompt;
            }
            if (completion != null) {
                this.completionTokens = this.completionTokens == null
                        ? completion : this.completionTokens + completion;
            }
            if (amount != null) {
                this.cost = this.cost.add(amount).setScale(4, java.math.RoundingMode.HALF_UP);
            }
        }
    }

    /**
     * 本轮待下发给前端的结构化卡片。
     */
    public static final class ChatCard {
        private final String type;
        private final Object data;

        public ChatCard(String type, Object data) {
            this.type = type;
            this.data = data;
        }

        public String getType() {
            return type;
        }

        public Object getData() {
            return data;
        }
    }
}
