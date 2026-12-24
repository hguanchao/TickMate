package com.tickmate.platform.biz.system.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.tickmate.common.core.http.R;
import com.tickmate.common.core.utils.ObjUtil;
import com.tickmate.platform.api.system.dto.ConfigDTO;
import com.tickmate.platform.api.system.dto.query.ConfigQuery;
import com.tickmate.platform.api.system.vo.ConfigVO;
import com.tickmate.platform.biz.system.service.IConfigService;
import com.tickmate.common.security.annotation.PreAuthorize;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.AllArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 配置管理接口控制器
 * <p>
 * 提供系统参数配置的分页查询、新增/修改以及批量删除接口。
 *
 * @author hguanchao
 */
@RestController
@AllArgsConstructor
@RequestMapping("/config")
@Tag(name = "配置管理", description = "配置管理API接口控制器")
public class ConfigController {
    private final IConfigService service;

    @PostMapping("/pageList")
    @PreAuthorize("system:config:pageList")
    @Operation(summary = "配置管理-分页列表", description = "传入查询条件")
    public R<IPage<ConfigVO>> pageList(@RequestBody ConfigQuery body) {
        return R.data(service.pageList(body));
    }

    @PostMapping("/save")
    @PreAuthorize("system:config:save")
    @Operation(summary = "配置管理-编辑信息", description = "传入表单数据")
    public R<String> save(@RequestBody ConfigDTO body) {
        boolean isSuccess = service.save(body);
        String msg = ObjUtil.isEmpty(body.getId()) ? "新增" : "修改";
        return isSuccess ? R.success(msg + "成功") : R.fail(msg + "失败");
    }

    @PostMapping("/deleted")
    @PreAuthorize("system:config:deleted")
    @Operation(summary = "配置管理-删除信息", description = "传入配置id(支持批量)")
    public R<String> deleted(@RequestBody List<Long> ids) {
        boolean isSuccess = service.deleted(ids);
        return isSuccess ? R.success("删除成功") : R.fail("删除失败");

    }
}
