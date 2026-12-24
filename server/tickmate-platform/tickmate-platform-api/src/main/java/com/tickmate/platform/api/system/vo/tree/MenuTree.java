package com.tickmate.platform.api.system.vo.tree;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.tickmate.common.core.model.node.TreeNode;
import com.tickmate.common.core.utils.DateUtil;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.util.Date;

/**
 * 菜单树节点，用于组装菜单树；id、parentId、children 等层级字段继承自 TreeNode
 *
 * @author hguanchao
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class MenuTree extends TreeNode<MenuTree> {

    /**
     * 租户编码
     */
    @Schema(description = "租户编码")
    private String tenantId;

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

    /**
     * 创建时间（格式 yyyy-MM-dd HH:mm:ss）
     */
    @Schema(description = "创建时间")
    @JsonFormat(pattern = DateUtil.NORM_DATETIME_PATTERN)
    private Date createTime;
}
