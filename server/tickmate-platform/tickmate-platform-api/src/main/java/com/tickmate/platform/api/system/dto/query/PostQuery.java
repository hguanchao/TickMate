package com.tickmate.platform.api.system.dto.query;

import com.tickmate.common.jdbc.provider.Query;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 岗位查询条件
 *
 * @author hguanchao
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class PostQuery extends Query {

    /**
     * 租户编码
     */
    @Schema(description = "租户编码")
    private String tenantId;

    /**
     * 岗位编码，支持模糊查询
     */
    @Schema(description = "岗位编码")
    private String code;

    /**
     * 岗位名称，支持模糊查询
     */
    @Schema(description = "岗位名称")
    private String name;

    /**
     * 岗位状态：0=停用 1=正常
     */
    @Schema(description = "岗位状态 0=停用 1=正常")
    private Integer status;
}
