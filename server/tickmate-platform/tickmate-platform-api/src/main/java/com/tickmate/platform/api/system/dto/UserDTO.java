package com.tickmate.platform.api.system.dto;

import com.tickmate.common.core.utils.DateUtil;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Size;
import lombok.Data;
import org.springframework.format.annotation.DateTimeFormat;

import java.util.Date;

/**
 * 用户保存请求
 *
 * @author hguanchao
 */
@Data
public class UserDTO {

    /**
     * 用户id，新增时为空
     */
    @Schema(description = "用户id")
    private Long id;

    /**
     * 租户编码
     */
    @Schema(description = "租户编码")
    private String tenantId;

    /**
     * 用户账号（登录名，同一租户内不能重复）
     */
    @Schema(description = "用户账号")
    private String account;

    /**
     * 登录密码（新增时留空则使用系统默认密码；编辑时留空表示不修改密码）
     */
    @Schema(description = "登录密码")
    @Size(min = 6, max = 32, message = "密码长度需在6到32位之间")
    private String password;

    /**
     * 昵称
     */
    @Schema(description = "昵称")
    private String nickname;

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
    @DateTimeFormat(pattern = DateUtil.NORM_DATE_PATTERN)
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
     * 账号状态：0=禁用 1=正常
     */
    @Schema(description = "账号状态 0=禁用 1=正常")
    private Integer status;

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
     * 授权角色id（多个角色用逗号分隔）
     */
    @Schema(description = "授权角色id")
    private String roleId;
}
