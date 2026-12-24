package com.tickmate.platform.api.system.vo;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.tickmate.common.core.utils.DateUtil;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.io.Serializable;
import java.util.Date;

/**
 * 用户视图对象，用于向前端返回用户信息（不包含密码）
 *
 * @author hguanchao
 */
@Data
public class UserVO implements Serializable {

    /**
     * 用户id
     */
    @Schema(description = "用户id")
    private Long id;

    /**
     * 租户编码
     */
    @Schema(description = "租户编码")
    private String tenantId;

    /**
     * 用户账号（登录名）
     */
    @Schema(description = "用户账号")
    private String account;

    /**
     * 昵称
     */
    @Schema(description = "昵称")
    private String nickname;

    /**
     * 头像地址
     */
    @Schema(description = "头像")
    private String avatar;

    /**
     * 邮箱
     */
    @Schema(description = "邮箱")
    private String email;

    /**
     * 手机号码
     */
    @Schema(description = "手机号码")
    private String phone;

    /**
     * 生日（格式 yyyy-MM-dd）
     */
    @Schema(description = "生日")
    @JsonFormat(pattern = DateUtil.NORM_DATE_PATTERN)
    private Date birthday;

    /**
     * 性别：1=男 2=女
     */
    @Schema(description = "性别 1=男 2=女")
    private Integer gender;

    /**
     * 地址
     */
    @Schema(description = "地址")
    private String address;

    /**
     * 是否超级管理员：0=否 1=是
     */
    @Schema(description = "超级管理员 0=否 1=是")
    private Integer isSuper;

    /**
     * 账号状态：0=禁用 1=正常
     */
    @Schema(description = "账号状态 0=禁用 1=正常")
    private Integer status;

    /**
     * 创建时间（格式 yyyy-MM-dd HH:mm:ss）
     */
    @Schema(description = "创建时间")
    @JsonFormat(pattern = DateUtil.NORM_DATETIME_PATTERN)
    private Date createTime;

    /**
     * 所属部门id
     */
    @Schema(description = "所属部门id")
    private String deptId;

    /**
     * 在职岗位id
     */
    @Schema(description = "在职岗位id")
    private String postId;

    /**
     * 用户角色id（多个角色用逗号分隔）
     */
    @Schema(description = "用户角色id")
    private String roleId;
}
