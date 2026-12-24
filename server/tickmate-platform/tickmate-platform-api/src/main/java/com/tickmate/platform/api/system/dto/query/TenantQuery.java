package com.tickmate.platform.api.system.dto.query;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.tickmate.common.core.utils.DateUtil;
import com.tickmate.common.jdbc.provider.Query;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.springframework.format.annotation.DateTimeFormat;

import java.util.Date;

/**
 * 租户查询条件
 *
 * @author hguanchao
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class TenantQuery extends Query {

    /**
     * 租户编码，支持模糊查询
     */
    @Schema(description = "租户编码")
    private String code;

    /**
     * 租户名称，支持模糊查询
     */
    @Schema(description = "租户名称")
    private String name;

    /**
     * 租户状态：0=禁用 1=正常
     */
    @Schema(description = "租户状态 0=禁用 1=正常")
    private Integer status;

    /**
     * 创建时间范围，数组第一项为开始时间、第二项为结束时间（格式 yyyy-MM-dd HH:mm:ss）
     */
    @Schema(description = "创建时间")
    @DateTimeFormat(pattern = DateUtil.NORM_DATETIME_PATTERN)
    private Date[] createTime;
}
