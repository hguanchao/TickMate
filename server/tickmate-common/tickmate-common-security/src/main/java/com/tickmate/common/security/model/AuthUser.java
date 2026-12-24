package com.tickmate.common.security.model;

import io.swagger.v3.oas.annotations.media.Schema;
import java.io.Serializable;
import java.util.Set;
import lombok.Data;

/**
 * 认证用户信息类
 *
 * @author hguanchao
 */
@Data
public class AuthUser implements Serializable {

    /** 用户id */
    @Schema(description = "用户id")
    private Long id;

    /** 租户编码 */
    @Schema(description = "租户编码")
    private String tenantId;

    /** 用户登录账号 */
    @Schema(description = "用户账号")
    private String account;

    /** 用户昵称 */
    @Schema(description = "昵称")
    private String nickname;

    /** 头像地址 */
    @Schema(description = "头像")
    private String avatar;

    /** 超级管理员标记：0=否 1=是 */
    @Schema(description = "超级管理员 0=否 1=是")
    private Integer isSuper;

    /** 账号状态：0=禁用 1=正常 */
    @Schema(description = "账号状态 0=禁用 1=正常")
    private Integer status;

    /** 用户的角色id，多个以逗号分隔 */
    @Schema(description = "用户角色id")
    private String roleId;

    /** 数据范围：是否可查看全部数据 */
    @Schema(description = "数据范围：是否可查看全部")
    private Boolean dataAll;

    /** 数据范围：是否可查看本人创建的数据 */
    @Schema(description = "数据范围：是否可查看本人创建的数据")
    private Boolean dataSelf;

    /** 数据范围：可见的部门id集合（已包含下级部门） */
    @Schema(description = "数据范围：可见部门id，已包含下级部门")
    private Set<Long> dataDeptIds;
}
