package com.tickmate.platform.api.system.dto.query;

import com.tickmate.common.jdbc.provider.Query;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 菜单查询条件
 *
 * @author hguanchao
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class MenuQuery extends Query {

    /**
     * 租户编码
     */
    @Schema(description = "租户编码")
    private String tenantId;

    /**
     * 菜单名称，支持模糊查询
     */
    @Schema(description = "菜单名称")
    private String name;

    /**
     * 菜单类型：0=目录 1=菜单 2=按钮
     */
    @Schema(description = "菜单类型 0=目录 1=菜单 2=按钮")
    private Integer type;

    /**
     * 菜单状态：0=停用 1=正常
     */
    @Schema(description = "菜单状态 0=停用 1=正常")
    private Integer status;
}
