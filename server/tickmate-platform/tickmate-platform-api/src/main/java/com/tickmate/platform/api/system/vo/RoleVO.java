package com.tickmate.platform.api.system.vo;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.tickmate.common.core.utils.DateUtil;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.Date;
import java.util.List;

/**
 * 角色视图对象，用于向前端返回角色信息
 *
 * @author hguanchao
 */
@Data
public class RoleVO {

    /**
     * 角色id
     */
    @Schema(description = "角色id")
    private Long id;

    /**
     * 租户编码
     */
    @Schema(description = "租户编码")
    private String tenantId;

    /**
     * 角色编码
     */
    @Schema(description = "角色编码")
    private String code;

    /**
     * 角色名称
     */
    @Schema(description = "角色名称")
    private String name;

    /**
     * 角色状态：0=停用 1=正常
     */
    @Schema(description = "角色状态 0=停用 1=正常")
    private Integer status;

    /**
     * 数据范围：1=全部 2=自定义 3=本部门 4=本部门及以下 5=仅本人
     */
    @Schema(description = "数据范围 1=全部 2=自定义 3=本部门 4=本部门及以下 5=仅本人")
    private Integer dataScope;

    /**
     * 显示顺序，数值越小越靠前
     */
    @Schema(description = "显示顺序")
    private Integer sort;

    /**
     * 创建时间（格式 yyyy-MM-dd HH:mm:ss）
     */
    @Schema(description = "创建时间")
    @JsonFormat(pattern = DateUtil.NORM_DATETIME_PATTERN)
    private Date createTime;

    /**
     * 数据范围为自定义时勾选的部门id列表
     */
    @Schema(description = "自定义范围下勾选的部门id")
    private List<Long> deptIds;
}
