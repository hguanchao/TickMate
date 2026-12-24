package com.tickmate.platform.api.system.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 岗位保存请求
 *
 * @author hguanchao
 */
@Data
public class PostDTO {

    /**
     * 岗位id，新增时为空
     */
    @Schema(description = "岗位id")
    private Long id;

    /**
     * 租户编码
     */
    @Schema(description = "租户编码")
    private String tenantId;

    /**
     * 岗位编码
     */
    @Schema(description = "岗位编码")
    private String code;

    /**
     * 岗位名称
     */
    @Schema(description = "岗位名称")
    private String name;

    /**
     * 岗位状态：0=停用 1=正常
     */
    @Schema(description = "岗位状态 0=停用 1=正常")
    private Integer status;

    /**
     * 显示顺序，数值越小越靠前
     */
    @Schema(description = "显示顺序")
    private Integer sort;
}
