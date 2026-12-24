package com.tickmate.platform.biz.ticket.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * AI 编排配置（tickmate.ai）
 *
 * <p>通俗说明：集中管理 Agent 编排相关的可调参数——多轮记忆窗口大小、政策 RAG 的
 * 文档库路径与向量库持久化路径、检索条数与相似度阈值。全部有默认值，不配置也能跑。</p>
 *
 * <p>在系统里的角色：ScenicTicketAgent 取记忆窗口；RAG 相关组件取文档/向量库路径与检索参数。</p>
 *
 * @author hguanchao
 */
@Data
@Component
@ConfigurationProperties(prefix = "tickmate.ai")
public class AiProperties {

    /** 多轮记忆窗口：每次调用携带的最近历史消息条数（不含本轮） */
    private int memoryWindow = 20;

    /** 政策 RAG 配置 */
    private Rag rag = new Rag();

    /** 对话并发配置 */
    private Chat chat = new Chat();

    /**
     * RAG 配置项
     */
    @Data
    public static class Rag {

        /** 检索返回片段数 */
        private int topK = 4;

        /** 相似度得分下限，低于该值视为未命中 */
        private double minScore = 0.5;

    }

    /**
     * 对话并发控制配置
     */
    @Data
    public static class Chat {

        /** 每实例同时保持的 SSE 连接上限 */
        private int maxSseConnectionsPerNode = 200;

        /** 等待可用 SSE 连接槽位的毫秒数 */
        private long sseAcquireWaitMs = 2000L;

        /** 单用户每分钟最多发起的对话轮次 */
        private int maxTurnsPerMinutePerUser = 10;
    }
}
