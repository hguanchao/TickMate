package com.tickmate.platform.biz.ticket.rag;

import com.tickmate.platform.api.ticket.dto.PolicyChunk;
import com.tickmate.platform.api.ticket.dto.PolicyResult;

import java.util.List;

/**
 * 政策知识检索服务
 *
 * <p>通俗说明：政策文档库（rag-docs markdown）切片入库后，这里负责"问题 → 相似片段"：
 * 按景区过滤、按生效期过滤（同一时刻只有一套生效政策）、相似度排序取前 N 条，
 * 结果强制带出处（sourceUrl），满足"无引用不回答"的硬约束。</p>
 *
 * <p>在系统里的角色：ScenicTicketTools.get_ticket_policy 的检索后端；
 * M2 用 SimpleVectorStore（本地持久化），M3 升级 pgvector 时仅替换本类实现。</p>
 *
 * @author hguanchao
 */
public interface PolicyRetrievalService {

    /**
     * 检索与问题相关的政策片段
     *
     * @param scenicName 景区名称（如 故宫博物院，服务内解析为景区编码过滤）
     * @param question   用户问题
     * @return 政策检索结果（matched=false 表示无命中）
     */
    PolicyResult retrieve(String scenicName, String question);

    /**
     * 全量重建向量库：重新加载文档库 → 切片 → 向量化入库 → 持久化
     *
     * @return 入库的片段数
     */
    int rebuild();

    /**
     * 判断文档库指纹是否变化（用于启动时自动重建）
     *
     * @return true=文档有变化需要重建
     */
    boolean isStale();
}
