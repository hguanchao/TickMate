package com.tickmate.platform.api.system.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.io.Serializable;
import java.util.List;

/**
 * 系统概览统计视图对象，用于首页看板展示各模块数量和最近数据
 *
 * @author hguanchao
 */
@Data
public class DashboardVO implements Serializable {

    /**
     * 用户总数
     */
    @Schema(description = "用户总数")
    private Long userTotal;

    /**
     * 角色总数
     */
    @Schema(description = "角色总数")
    private Long roleTotal;

    /**
     * 租户总数
     */
    @Schema(description = "租户总数")
    private Long tenantTotal;

    /**
     * 区域总数
     */
    @Schema(description = "区域总数")
    private Long regionTotal;

    /**
     * 部门总数
     */
    @Schema(description = "部门总数")
    private Long deptTotal;

    /**
     * 字典总数
     */
    @Schema(description = "字典总数")
    private Long dictTotal;

    /**
     * 配置总数
     */
    @Schema(description = "配置总数")
    private Long configTotal;

    /**
     * 最近创建的用户列表
     */
    @Schema(description = "最近用户")
    private List<UserVO> recentUsers;

    /**
     * 最近创建的配置列表
     */
    @Schema(description = "最近配置")
    private List<ConfigVO> recentConfigs;
}
