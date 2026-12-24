package com.tickmate.platform.api.system.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 菜单保存请求
 *
 * @author hguanchao
 */
@Data
public class MenuDTO {

    /**
     * 菜单id，新增时为空
     */
    @Schema(description = "菜单id")
    private Long id;

    /**
     * 父菜单id，顶级菜单为 0
     */
    @Schema(description = "父菜单id")
    private Long parentId;

    /**
     * 菜单名称
     */
    @Schema(description = "菜单名称")
    private String name;

    /**
     * 菜单类型：0=目录 1=菜单 2=按钮
     */
    @Schema(description = "菜单类型 0=目录 1=菜单 2=按钮")
    private Integer type;

    /**
     * 菜单图标
     */
    @Schema(description = "菜单图标")
    private String icon;

    /**
     * 路由地址（前端页面路径）
     */
    @Schema(description = "路由地址")
    private String path;

    /**
     * 前端组件路径
     */
    @Schema(description = "组件路径")
    private String component;

    /**
     * 权限标识（如 system:user:add）
     */
    @Schema(description = "权限标识")
    private String perms;

    /**
     * 是否显示：0=隐藏 1=显示
     */
    @Schema(description = "是否显示 0=隐藏 1=显示")
    private Integer isShow;

    /**
     * 是否为外链：0=否 1=是
     */
    @Schema(description = "是否为外链 0=否 1=是")
    private Integer isFrame;

    /**
     * 是否缓存页面：0=不缓存 1=缓存
     */
    @Schema(description = "是否缓存 0=不缓存 1=缓存")
    private Integer isCache;

    /**
     * 菜单状态：0=停用 1=正常
     */
    @Schema(description = "菜单状态 0=停用 1=正常")
    private Integer status;

    /**
     * 显示顺序，数值越小越靠前
     */
    @Schema(description = "显示顺序")
    private Integer sort;
}
