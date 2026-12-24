package com.tickmate.platform.biz.system.controller;

import com.tickmate.common.core.http.R;
import com.tickmate.platform.api.system.dto.query.ConfigQuery;
import com.tickmate.platform.api.system.dto.query.UserQuery;
import com.tickmate.platform.api.system.vo.DashboardVO;
import com.tickmate.platform.biz.system.service.IConfigService;
import com.tickmate.platform.biz.system.service.IDeptService;
import com.tickmate.platform.biz.system.service.IDictService;
import com.tickmate.platform.biz.system.service.IRegionService;
import com.tickmate.platform.biz.system.service.IRoleService;
import com.tickmate.platform.biz.system.service.ITenantService;
import com.tickmate.platform.biz.system.service.IUserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.AllArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 工作台接口控制器
 * <p>
 * 汇总各业务模块的数据总量以及最近用户、最近配置记录，用于首页概览展示。
 *
 * @author hguanchao
 */
@RestController
@AllArgsConstructor
@RequestMapping("/dashboard")
@Tag(name = "工作台", description = "工作台统计API接口控制器")
public class DashboardController {
    /** 用户服务：统计用户总数与最近注册用户 */
    private final IUserService userService;
    /** 角色服务：统计角色总数 */
    private final IRoleService roleService;
    /** 租户服务：统计租户总数 */
    private final ITenantService tenantService;
    /** 区域服务：统计行政区划数量 */
    private final IRegionService regionService;
    /** 部门服务：统计部门数量 */
    private final IDeptService deptService;
    /** 字典服务：统计字典数量 */
    private final IDictService dictService;
    /** 参数配置服务：统计配置项数量并读取最近配置记录 */
    private final IConfigService configService;

    @GetMapping("/stats")
    @Operation(summary = "工作台-系统概览", description = "返回系统数据统计与最近记录")
    public R<DashboardVO> stats() {
        DashboardVO vo = new DashboardVO();
        // 统计各模块的数据总量
        vo.setUserTotal(userService.count());
        vo.setRoleTotal(roleService.count());
        vo.setTenantTotal(tenantService.count());
        vo.setRegionTotal(regionService.count());
        vo.setDeptTotal(deptService.count());
        vo.setDictTotal(dictService.count());
        vo.setConfigTotal(configService.count());

        // 取第一页前 5 条用户记录，作为最近用户展示
        UserQuery userQuery = new UserQuery();
        userQuery.setCurrent(1);
        userQuery.setSize(5);
        vo.setRecentUsers(userService.pageList(userQuery).getRecords());

        // 取第一页前 5 条配置记录，作为最近配置展示
        ConfigQuery configQuery = new ConfigQuery();
        configQuery.setCurrent(1);
        configQuery.setSize(5);
        vo.setRecentConfigs(configService.pageList(configQuery).getRecords());
        return R.data(vo);
    }
}
