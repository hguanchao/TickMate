package com.tickmate.platform.api.system.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 租户保存请求
 *
 * @author hguanchao
 */
@Data
public class TenantDTO {

    /**
     * 租户id，新增时为空
     */
    @Schema(description = "租户id")
    private Long id;

    /**
     * 租户编码（租户唯一标识，登录时用于区分租户）
     */
    @Schema(description = "租户编码")
    private String code;

    /**
     * 租户名称
     */
    @Schema(description = "租户名称")
    private String name;

    /**
     * 租户状态：0=禁用 1=正常
     */
    @Schema(description = "租户状态 0=禁用 1=正常")
    private Integer status;
}
