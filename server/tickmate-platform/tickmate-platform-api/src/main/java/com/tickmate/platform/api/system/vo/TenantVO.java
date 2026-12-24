package com.tickmate.platform.api.system.vo;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.tickmate.common.core.utils.DateUtil;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.Date;

/**
 * 租户视图对象，用于向前端返回租户信息
 *
 * @author hguanchao
 */
@Data
public class TenantVO {

    /**
     * 租户id
     */
    @Schema(description = "租户id")
    private Long id;

    /**
     * 租户编码
     */
    @Schema(description = "租户编码")
    private String code;

    /**
     * 租户名称
     */
    @Schema(description = "租户名称")
    private String name;

    /**
     * 租户状态：0=禁用 1=正常
     */
    @Schema(description = "租户状态 0=禁用 1=正常")
    private Integer status;

    /**
     * 创建人
     */
    @Schema(description = "创建人")
    private String createUser;

    /**
     * 创建时间（格式 yyyy-MM-dd HH:mm:ss）
     */
    @Schema(description = "创建时间")
    @JsonFormat(pattern = DateUtil.NORM_DATETIME_PATTERN)
    private Date createTime;
}
