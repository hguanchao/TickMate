package com.tickmate.platform.api.system.dto.query;

import com.tickmate.common.jdbc.provider.Query;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 用户查询条件
 *
 * @author hguanchao
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class UserQuery extends Query {

    /**
     * 租户编码
     */
    @Schema(description = "租户编码")
    private String tenantId;

    /**
     * 用户账号，支持模糊查询
     */
    @Schema(description = "用户账号")
    private String account;

    /**
     * 昵称，支持模糊查询
     */
    @Schema(description = "昵称")
    private String nickname;

    /**
     * 账号状态：0=禁用 1=正常
     */
    @Schema(description = "账号状态 0=禁用 1=正常")
    private Integer status;

    /**
     * 部门id，支持模糊匹配
     */
    @Schema(description = "部门id")
    private String deptId;
}
