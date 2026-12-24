package com.tickmate.platform.api.system.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import static com.tickmate.common.core.constant.SysConst.TOP_PARENT_ID;

/**
 * 部门保存请求
 *
 * @author hguanchao
 */
@Data
public class DeptDTO {

    /**
     * 部门id，新增时为空
     */
    @Schema(description = "部门id")
    private Long id;

    /**
     * 父部门id，默认挂在顶级部门下
     */
    @Schema(description = "父部门id")
    private Long parentId = TOP_PARENT_ID;

    /**
     * 部门编码
     */
    @Schema(description = "部门编码")
    private String code;

    /**
     * 部门名称
     */
    @Schema(description = "部门名称")
    private String name;

    /**
     * 部门状态：0=禁用 1=正常
     */
    @Schema(description = "部门状态 0=禁用 1=正常")
    private Integer status;

    /**
     * 显示顺序，数值越小越靠前
     */
    @Schema(description = "显示顺序")
    private Integer sort;
}
