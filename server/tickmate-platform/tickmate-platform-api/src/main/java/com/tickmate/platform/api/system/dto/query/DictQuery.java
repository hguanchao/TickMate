package com.tickmate.platform.api.system.dto.query;

import com.tickmate.common.jdbc.provider.Query;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 字典查询条件
 *
 * @author hguanchao
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class DictQuery extends Query {

    /**
     * 父字典id，未传时默认查询顶级字典
     */
    @Schema(description = "父字典id")
    private Long parentId;

    /**
     * 字典码，支持模糊查询
     */
    @Schema(description = "字典码")
    private String code;

    /**
     * 字典标签，支持模糊查询
     */
    @Schema(description = "字典标签")
    private String label;
}
