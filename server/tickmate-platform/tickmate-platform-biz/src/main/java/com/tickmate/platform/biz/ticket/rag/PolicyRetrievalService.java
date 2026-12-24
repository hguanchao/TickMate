package com.tickmate.platform.biz.ticket.rag;

import com.tickmate.platform.api.ticket.dto.PolicyChunk;
import com.tickmate.platform.api.ticket.dto.PolicyResult;

import java.util.List;

/**
 * 政策知识检索服务
 *
 * <p>政策文档按版本构建到向量索引后，这里负责“问题 → 相似片段”：
 * 按景区过滤、按生效期过滤（同一时刻只有一套生效政策）、相似度排序取前 N 条，
 * 结果强制带出处（sourceUrl），满足"无引用不回答"的硬约束。</p>
 *
 * <p>在系统里的角色：ScenicTicketTools.get_ticket_policy 的检索后端，只读取当前活动索引版本。</p>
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
     * 提交异步索引重建任务；新版本构建完成后原子切换。
     *
     * @return 0（任务已提交）
     */
    int rebuild();

    /**
     * 当前是否存在可用的活动索引版本。
     *
     * @return true=需要构建索引
     */
    boolean isStale();
}
