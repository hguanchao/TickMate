package com.tickmate.platform.api.system.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.io.Serializable;

/**
 * 行政区域保存请求
 *
 * @author hguanchao
 */
@Data
public class RegionDTO implements Serializable {

    /**
     * 区域id，新增时为空
     */
    @Schema(description = "区域id")
    private Long id;

    /**
     * 父级区域id，顶级区域为 0
     */
    @Schema(description = "父级id")
    private Long parentId;

    /**
     * 区域编码
     */
    @Schema(description = "区域编码")
    private String code;

    /**
     * 区域名称
     */
    @Schema(description = "区域名称")
    private String name;

    /**
     * 排序，数值越小越靠前
     */
    @Schema(description = "排序")
    private Integer sort;

    /**
     * 状态：0=禁用 1=正常
     */
    @Schema(description = "状态 0=禁用 1=正常")
    private Integer status;
}
