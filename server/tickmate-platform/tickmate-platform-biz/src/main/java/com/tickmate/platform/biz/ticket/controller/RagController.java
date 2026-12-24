package com.tickmate.platform.biz.ticket.controller;

import com.tickmate.common.core.http.R;
import com.tickmate.platform.biz.ticket.rag.PolicyRetrievalService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.AllArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 政策知识库接口控制器：向量库重建
 *
 * <p>提交异步索引重建任务：新版本构建完成后原子切换，构建期间继续使用旧活动版本。</p>
 *
 * @author hguanchao
 */
@RestController
@AllArgsConstructor
@RequestMapping("/rag")
@Tag(name = "政策知识库", description = "政策RAG向量库管理API")
public class RagController {

    /** 政策检索服务 */
    private final PolicyRetrievalService policyRetrievalService;

    /**
     * 全量重建政策向量库
     *
     * @return 0（任务已提交，实际片段数在构建完成时记录）
     */
    @PostMapping("/rebuild")
    @Operation(summary = "重建政策向量库", description = "提交异步索引构建任务，完成后原子切换活动版本")
    public R<Integer> rebuild() {
        return R.data(policyRetrievalService.rebuild());
    }
}
