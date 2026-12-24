package com.tickmate.platform.api.system.vo;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.tickmate.common.core.utils.DateUtil;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.Date;

/**
 * 系统参数配置视图对象，用于向前端返回配置信息
 *
 * @author hguanchao
 */
@Data
public class ConfigVO {

    /**
     * 配置id
     */
    @Schema(description = "配置id")
    private Long id;

    /**
     * 配置名称
     */
    @Schema(description = "配置名称")
    private String name;

    /**
     * 配置键名
     */
    @Schema(description = "配置键名")
    private String code;

    /**
     * 配置键值
     */
    @Schema(description = "配置键值")
    private String value;

    /**
     * 是否系统内置：0=否 1=是
     */
    @Schema(description = "是否系统内置 0=否 1=是")
    private Integer isInternal;

    /**
     * 创建时间（格式 yyyy-MM-dd HH:mm:ss）
     */
    @Schema(description = "创建时间")
    @JsonFormat(pattern = DateUtil.NORM_DATETIME_PATTERN)
    private Date createTime;
}
