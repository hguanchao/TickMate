package com.tickmate.platform.api.system.dto.query;

import com.tickmate.common.jdbc.provider.Query;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 行政区域查询条件
 *
 * @author hguanchao
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class RegionQuery extends Query {

    /**
     * 父级区域id
     */
    @Schema(description = "父级区域id")
    private Long parentId;

    /**
     * 区域名称，支持模糊查询
     */
    @Schema(description = "区域名称")
    private String name;

    /**
     * 状态：0=禁用 1=正常
     */
    @Schema(description = "状态 0=禁用 1=正常")
    private Integer status;
}
