package com.tickmate.common.security.model;

import io.swagger.v3.oas.annotations.media.Schema;
import java.io.Serializable;
import lombok.Data;

/**
 * 认证信息类
 *
 * @author hguanchao
 */
@Data
public class AuthInfo implements Serializable {

    /** 用户id */
    @Schema(description = "用户id")
    private Long userId;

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

    /** 令牌所在请求头名称，前端按此名称携带令牌 */
    @Schema(description = "认证请求头名称")
    private String tokenHeader;

    /** 令牌前缀，如 Bearer */
    @Schema(description = "访问令牌前缀")
    private String tokenPrefix;

    /** 加密后的访问令牌 */
    @Schema(description = "访问令牌")
    private String accessToken;
}
