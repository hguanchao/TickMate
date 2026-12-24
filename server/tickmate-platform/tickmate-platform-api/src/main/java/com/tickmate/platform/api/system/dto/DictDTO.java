package com.tickmate.platform.api.system.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 字典保存请求
 *
 * @author hguanchao
 */
@Data
public class DictDTO {

    /**
     * 字典id，新增时为空
     */
    @Schema(description = "字典id")
    private Long id;

    /**
     * 父字典id，顶级字典为 0
     */
    @Schema(description = "父字典id")
    private Long parentId;

    /**
     * 字典码（同一类字典的分组编码）
     */
    @Schema(description = "字典码")
    private String code;

    /**
     * 字典标签（页面展示的文字）
     */
    @Schema(description = "字典标签")
    private String label;

    /**
     * 字典值（实际保存和提交的值）
     */
    @Schema(description = "字典值")
    private String value;

    /**
     * 显示顺序，数值越小越靠前
     */
    @Schema(description = "显示顺序")
    private Integer sort;
}
