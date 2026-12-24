package com.tickmate.common.security.model;

import com.tickmate.common.core.model.node.TreeNode;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 认证用户权限
 *
 * <p>登录后随认证信息下发，供前端渲染菜单与按钮级权限标识。
 * 放在公共模块是为了让认证信息不反向依赖业务服务的视图对象。
 *
 * @author hguanchao
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class AuthPerm extends TreeNode<AuthPerm> {

    /** 菜单名称 */
    @Schema(description = "菜单名称")
    private String name;

    /** 菜单类型：0=目录 1=菜单 2=按钮 */
    @Schema(description = "菜单类型 0=目录 1=菜单 2=按钮")
    private Integer type;

    /** 菜单图标 */
    @Schema(description = "菜单图标")
    private String icon;

    /** 前端路由地址 */
    @Schema(description = "路由地址")
    private String path;

    /** 前端组件路径 */
    @Schema(description = "组件路径")
    private String component;

    /** 权限标识，格式为「模块:资源:动作」 */
    @Schema(description = "权限标识")
    private String perms;

    /** 是否在菜单中显示：0=隐藏 1=显示 */
    @Schema(description = "是否显示 0=隐藏 1=显示")
    private Integer isShow;

    /** 是否外链：0=否 1=是 */
    @Schema(description = "是否为外链 0=否 1=是")
    private Integer isFrame;

    /** 是否缓存页面：0=不缓存 1=缓存 */
    @Schema(description = "是否缓存 0=不缓存 1=缓存")
    private Integer isCache;

    /** 显示顺序，数值越小越靠前 */
    @Schema(description = "显示顺序")
    private Integer sort;
}
