package com.tickmate.platform.api.system.dto.query;

import com.tickmate.common.jdbc.provider.Query;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 部门查询条件
 *
 * @author hguanchao
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class DeptQuery extends Query {

    /**
     * 租户编码
     */
    @Schema(description = "租户编码")
    private String tenantId;

    /**
     * 部门名称，支持模糊查询
     */
    @Schema(description = "部门名称")
    private String name;

    /**
     * 部门状态：0=禁用 1=正常
     */
    @Schema(description = "部门状态 0=禁用 1=正常")
    private Integer status;
}
