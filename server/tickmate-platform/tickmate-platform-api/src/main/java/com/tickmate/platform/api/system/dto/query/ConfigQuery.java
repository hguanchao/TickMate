package com.tickmate.platform.api.system.dto.query;

import com.tickmate.common.jdbc.provider.Query;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 系统参数配置查询条件
 *
 * @author hguanchao
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class ConfigQuery extends Query {

    /**
     * 配置名称，支持模糊查询
     */
    @Schema(description = "配置名称")
    private String name;

    /**
     * 配置键名，支持模糊查询
     */
    @Schema(description = "配置键名")
    private String code;

    /**
     * 是否系统内置：0=否 1=是
     */
    @Schema(description = "是否系统内置 0=否 1=是")
    private Integer isInternal;
}
