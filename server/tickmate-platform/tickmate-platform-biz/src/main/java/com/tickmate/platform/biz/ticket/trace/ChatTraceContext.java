package com.tickmate.platform.biz.ticket.trace;

import com.tickmate.common.core.context.ExecutionContext;
import com.tickmate.common.core.utils.JsonUtil;
import lombok.Data;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * 对话追踪上下文门面，数据统一保存在 {@link ExecutionContext}。
 */
public final class ChatTraceContext {

    private static final int MAX_TEXT_LENGTH = 500;

    private ChatTraceContext() {
    }

    @Data
    public static class ToolCallTrace {
        private String toolName;
        private String arguments;
        private boolean success;
        private long durationMs;
        private String error;
    }

    @Data
    public static class Card {
        private String type;
        private Object data;
    }

    @Data
    public static class Context {
        private Long sessionId;
        private String sessionNo;
        private String model;
        private Integer promptTokens;
        private Integer completionTokens;
        private BigDecimal cost = BigDecimal.ZERO;
        private List<ToolCallTrace> toolCalls = new ArrayList<>();
        private List<Map<String, String>> citations = new ArrayList<>();
        private List<Card> cards = new ArrayList<>();
    }

    public static void bind(Long sessionId, String sessionNo) {
        ExecutionContext.Context context = ExecutionContext.bind();
        context.setSessionId(sessionId);
        context.setSessionNo(sessionNo);
        context.setModel(null);
        context.setPromptTokens(null);
        context.setCompletionTokens(null);
        context.setCost(BigDecimal.ZERO);
        context.getToolCalls().clear();
        context.getCitations().clear();
        context.getCards().clear();
    }

    public static boolean isBound() {
        ExecutionContext.Context context = ExecutionContext.get();
        return context != null && context.getSessionNo() != null;
    }

    public static Context get() {
        ExecutionContext.Context source = ExecutionContext.get();
        if (source == null) {
            return null;
        }
        Context context = new Context();
        context.setSessionId(source.getSessionId());
        context.setSessionNo(source.getSessionNo());
        context.setModel(source.getModel());
        context.setPromptTokens(source.getPromptTokens());
        context.setCompletionTokens(source.getCompletionTokens());
        context.setCost(source.getCost());
        for (Map<String, Object> item : source.getToolCalls()) {
            ToolCallTrace trace = new ToolCallTrace();
            trace.setToolName(String.valueOf(item.getOrDefault("toolName", "")));
            trace.setArguments(String.valueOf(item.getOrDefault("arguments", "")));
            trace.setSuccess(Boolean.TRUE.equals(item.get("success")));
            trace.setDurationMs(((Number) item.getOrDefault("durationMs", 0L)).longValue());
            trace.setError((String) item.get("error"));
            context.getToolCalls().add(trace);
        }
        context.getCitations().addAll(source.getCitations());
        for (ExecutionContext.ChatCard card : source.getCards()) {
            Card target = new Card();
            target.setType(card.getType());
            target.setData(card.getData());
            context.getCards().add(target);
        }
        return context;
    }

    public static void recordModelUsage(String model, Integer promptTokens, Integer completionTokens) {
        ExecutionContext.Context context = ExecutionContext.get();
        if (context == null) {
            return;
        }
        if (model != null && context.getModel() == null) {
            context.setModel(model);
        }
        context.mergeUsage(promptTokens, completionTokens,
                LlmCostCalculator.calculate(model, promptTokens, completionTokens));
    }

    public static void recordToolCall(String toolName, String arguments, boolean success,
                                      long durationMs, String error) {
        ExecutionContext.Context context = ExecutionContext.get();
        if (context == null) {
            return;
        }
        Map<String, Object> trace = new java.util.LinkedHashMap<>();
        trace.put("toolName", toolName);
        trace.put("arguments", truncate(arguments));
        trace.put("success", success);
        trace.put("durationMs", durationMs);
        trace.put("error", truncate(error));
        context.getToolCalls().add(trace);
    }

    public static void recordCard(String type, Object data) {
        ExecutionContext.Context context = ExecutionContext.get();
        if (context != null) {
            context.getCards().add(new ExecutionContext.ChatCard(type, data));
        }
    }

    public static List<Card> takeCards() {
        ExecutionContext.Context source = ExecutionContext.get();
        if (source == null || source.getCards().isEmpty()) {
            return List.of();
        }
        List<Card> cards = new ArrayList<>();
        for (ExecutionContext.ChatCard card : source.getCards()) {
            Card target = new Card();
            target.setType(card.getType());
            target.setData(card.getData());
            cards.add(target);
        }
        source.getCards().clear();
        return cards;
    }

    public static void recordCitations(List<Map<String, String>> citations) {
        ExecutionContext.Context context = ExecutionContext.get();
        if (context != null && citations != null && !citations.isEmpty()) {
            context.getCitations().addAll(citations);
        }
    }

    public static String citationsJson() {
        ExecutionContext.Context context = ExecutionContext.get();
        if (context == null || context.getCitations().isEmpty()) {
            return null;
        }
        return JsonUtil.toJson(context.getCitations());
    }

    public static String toolCallsJson() {
        ExecutionContext.Context context = ExecutionContext.get();
        if (context == null || context.getToolCalls().isEmpty()) {
            return null;
        }
        return JsonUtil.toJson(context.getToolCalls());
    }

    public static String sessionNoForLog() {
        ExecutionContext.Context context = ExecutionContext.get();
        return context == null || context.getSessionNo() == null ? "-" : context.getSessionNo();
    }

    public static void clear() {
        ExecutionContext.Context context = ExecutionContext.get();
        if (context != null) {
            context.setSessionId(null);
            context.setSessionNo(null);
            context.setModel(null);
            context.setPromptTokens(null);
            context.setCompletionTokens(null);
            context.setCost(BigDecimal.ZERO);
            context.getToolCalls().clear();
            context.getCitations().clear();
            context.getCards().clear();
        }
    }

    private static String truncate(String value) {
        if (value == null || value.length() <= MAX_TEXT_LENGTH) {
            return value;
        }
        return value.substring(0, MAX_TEXT_LENGTH);
    }
}
