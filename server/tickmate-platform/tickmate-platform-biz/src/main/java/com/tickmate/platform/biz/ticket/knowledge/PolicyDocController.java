package com.tickmate.platform.biz.ticket.knowledge;

import com.tickmate.common.core.http.R;
import com.tickmate.platform.api.ticket.dto.PolicyDocUpsertDTO;
import com.tickmate.platform.api.ticket.dto.PolicyDocVO;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 政策知识管理接口（B 端：US-09 上传/更新政策文档并发布新版本，M4）
 *
 * @author hguanchao
 */
@RestController
@RequestMapping("/api/policy")
@RequiredArgsConstructor
public class PolicyDocController {

    private final PolicyDocManageService policyDocManageService;

    /**
     * 政策文档列表
     *
     * @return 文档列表
     */
    @GetMapping("/docs")
    public R<List<PolicyDocVO>> docs() {
        return R.data(policyDocManageService.listVO());
    }

    /**
     * 新增/更新政策文档并发布新版本（提交异步索引构建）
     *
     * @param dto 入参
     * @return 发布结果（docId/version/sections）
     */
    @PostMapping("/docs")
    public R<PolicyDocManageService.MapResult> upsert(@RequestBody PolicyDocUpsertDTO dto) {
        return R.data(policyDocManageService.upsert(dto));
    }
}
