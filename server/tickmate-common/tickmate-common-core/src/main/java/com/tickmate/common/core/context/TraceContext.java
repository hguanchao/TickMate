package com.tickmate.common.core.context;

import com.tickmate.common.core.utils.StrUtil;
import org.slf4j.MDC;

import java.util.UUID;

/**
 * 轻量链路追踪上下文：traceId、taskId、节点编码
 *
 * <p>通俗说明：一次任务执行会串联很多步骤（意图识别、小红书调研、高德调研、行程编排等），
 * 这个类用线程变量（ThreadLocal）记住“当前正在处理哪个任务、哪个节点、第几次尝试”，
 * 这样日志、LLM 调用追踪、工具调用追踪都能自动带上这些信息，排查问题时可以串起整条链路。</p>
 *
 * <p>在系统里的角色：NodeExecutionTracker 在节点执行前调用 {@code setNode}、执行后清理；
 * TaskServiceImpl 在任务开始时 {@code setTaskId}，结束时清理；Trace 拦截器和日志读取这些值。</p>
 *
 * @author hguanchao
 */
public final class TraceContext {

    /** MDC 中链路 id 的键名 */
    public static final String TRACE_ID_KEY = "traceId";
    /** MDC 中任务 id 的键名 */
    public static final String TASK_ID_KEY = "taskId";
    /** MDC 中节点编码的键名 */
    public static final String NODE_CODE_KEY = "nodeCode";
    /** MDC 中重试次数的键名 */
    public static final String ATTEMPT_KEY = "attempt";

    /** 当前线程的链路 id */
    private static final ThreadLocal<String> TRACE_ID = new ThreadLocal<>();
    /** 当前线程正在处理的任务 id */
    private static final ThreadLocal<Long> TASK_ID = new ThreadLocal<>();
    /** 当前线程正在执行的任务节点编码 */
    private static final ThreadLocal<String> NODE_CODE = new ThreadLocal<>();
    /** 当前节点执行次数（重试计数） */
    private static final ThreadLocal<Integer> ATTEMPT = new ThreadLocal<>();

    private TraceContext() {
    }

    /**
     * 生成32位十六进制链路 id
     *
     * @return 链路 id
     */
    public static String generateTraceId() {
        return UUID.randomUUID().toString().replace("-", "");
    }

    /**
     * 初始化当前线程链路 id，空值时自动生成
     *
     * @param traceId 请求传入或生成的链路 id
     * @return 最终使用的链路 id
     */
    public static String initTrace(String traceId) {
        String id = StrUtil.isBlank(traceId) ? generateTraceId() : traceId.trim();
        TRACE_ID.set(id);
        MDC.put(TRACE_ID_KEY, id);
        return id;
    }

    /**
     * 获取当前线程的链路 id
     *
     * @return 链路 id，未初始化时返回 null
     */
    public static String getTraceId() {
        return TRACE_ID.get();
    }

    /**
     * 设置当前线程处理的任务 id，并同步写入日志 MDC
     *
     * @param taskId 任务 id，传 null 时清除
     */
    public static void setTaskId(Long taskId) {
        TASK_ID.set(taskId);
        putOrRemove(TASK_ID_KEY, taskId == null ? null : String.valueOf(taskId));
    }

    /**
     * 获取当前线程处理的任务 id
     *
     * @return 任务 id，未设置时返回 null
     */
    public static Long getTaskId() {
        return TASK_ID.get();
    }

    /**
     * 设置当前线程正在执行的节点编码与尝试次数，并同步写入日志 MDC
     *
     * @param nodeCode 节点编码
     * @param attempt  尝试次数（重试计数），可为 null
     */
    public static void setNode(String nodeCode, Integer attempt) {
        NODE_CODE.set(nodeCode);
        ATTEMPT.set(attempt);
        putOrRemove(NODE_CODE_KEY, nodeCode);
        putOrRemove(ATTEMPT_KEY, attempt == null ? null : String.valueOf(attempt));
    }

    /**
     * 获取当前线程正在执行的节点编码
     *
     * @return 节点编码，未设置时返回 null
     */
    public static String getNodeCode() {
        return NODE_CODE.get();
    }

    /**
     * 获取当前节点的尝试次数
     *
     * @return 尝试次数，未设置时返回 null
     */
    public static Integer getAttempt() {
        return ATTEMPT.get();
    }

    /**
     * 清除当前线程的节点编码与尝试次数
     */
    public static void clearNode() {
        NODE_CODE.remove();
        ATTEMPT.remove();
        MDC.remove(NODE_CODE_KEY);
        MDC.remove(ATTEMPT_KEY);
    }

    /**
     * 清除当前线程的任务 id
     */
    public static void clearTask() {
        TASK_ID.remove();
        MDC.remove(TASK_ID_KEY);
    }

    /**
     * 清除当前线程的全部追踪上下文，请求或任务结束时调用，避免线程复用导致信息串号
     */
    public static void clear() {
        TRACE_ID.remove();
        clearTask();
        clearNode();
        MDC.remove(TRACE_ID_KEY);
    }

    private static void putOrRemove(String key, String value) {
        if (value == null) {
            MDC.remove(key);
        } else {
            MDC.put(key, value);
        }
    }
}
