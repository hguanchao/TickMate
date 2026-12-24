package com.tickmate.common.jdbc.base;


import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.FieldStrategy;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.tickmate.common.core.utils.DateUtil;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import org.springframework.format.annotation.DateTimeFormat;

import java.io.Serializable;
import java.util.Date;

/**
 * 实体基类：所有数据库表实体共用的公共字段
 *
 * <p>通俗说明：每张业务表都有“主键 id、所属租户、创建人/创建时间、更新人/更新时间、是否删除”
 * 这些公共列，统一放在这个基类里，子类实体自动拥有这些字段。新增时 MyBatis-Plus 会自动填充创建人、
 * 创建时间、租户等；删除时默认只把 is_deleted 标记为 1（逻辑删除），数据不会真的从数据库消失。</p>
 *
 * <p>在系统里的角色：业务实体（如 Task、User）继承它，配合 MybatisMetaObjectHandler 自动填充
 * 和 MybatisTenantLineHandler 租户隔离使用。</p>
 *
 * @author hguanchao
 */
@Data
public class BaseEntity implements Serializable {

    /** 创建人id，插入时自动填充为当前登录用户 */
    @Schema(description = "创建人")
    @TableField(fill = FieldFill.INSERT)
    private Long createUser;

    /** 创建时间，插入时自动填充 */
    @Schema(description = "创建时间")
    @JsonFormat(pattern = DateUtil.NORM_DATETIME_PATTERN)
    @TableField(fill = FieldFill.INSERT)
    private Date createTime;

    /** 更新人id，插入和更新时填充为当前登录用户 */
    @Schema(description = "更新人")
    @TableField(fill = FieldFill.INSERT_UPDATE, updateStrategy = FieldStrategy.NOT_NULL)
    private Long updateUser;

    /** 更新时间，插入和更新时自动填充 */
    @Schema(description = "更新时间")
    @JsonFormat(pattern = DateUtil.NORM_DATETIME_PATTERN)
    @TableField(fill = FieldFill.INSERT_UPDATE, updateStrategy = FieldStrategy.NOT_NULL)
    private Date updateTime;

    /** 逻辑删除标记：0=未删除 1=已删除 */
    @Schema(description = "是否删除 0=否 1=是")
    @TableLogic
    @TableField(fill = FieldFill.INSERT)
    private Integer isDeleted;
}
