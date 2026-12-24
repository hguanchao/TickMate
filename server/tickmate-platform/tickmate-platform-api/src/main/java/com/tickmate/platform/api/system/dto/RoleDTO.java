package com.tickmate.platform.api.system.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import jakarta.validation.constraints.NotBlank;
import java.util.List;

/**
 * 角色保存请求
 *
 * @author hguanchao
 */
@Data
public class RoleDTO {

    /**
     * 角色id，新增时为空
     */
    @Schema(description = "角色id")
    private Long id;

    /**
     * 角色编码（必填，角色唯一标识）
     */
    @Schema(description = "角色编码")
    @NotBlank(message = "角色编码不能为空")
    private String code;

    /**
     * 角色名称（必填）
     */
    @Schema(description = "角色名称")
    @NotBlank(message = "角色名称不能为空")
    private String name;

    /**
     * 角色状态：0=停用 1=正常
     */
    @Schema(description = "角色状态 0=停用 1=正常")
    private Integer status;

    /**
     * 显示顺序，数值越小越靠前
     */
    @Schema(description = "显示顺序")
    private Integer sort;
}
