package com.tickmate.platform.api.system.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 系统参数配置保存请求
 *
 * @author hguanchao
 */
@Data
public class ConfigDTO {

    /**
     * 配置id，新增时为空
     */
    @Schema(description = "配置id")
    private Long id;

    /**
     * 配置名称
     */
    @Schema(description = "配置名称")
    private String name;

    /**
     * 配置键名（程序按这个键名读取配置值）
     */
    @Schema(description = "配置键名")
    private String code;

    /**
     * 配置键值
     */
    @Schema(description = "配置键值")
    private String value;

    /**
     * 是否系统内置：0=否 1=是，内置配置一般不允许删除
     */
    @Schema(description = "是否系统内置 0=否 1=是")
    private Integer isInternal;
}
