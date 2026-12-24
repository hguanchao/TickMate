package com.tickmate.platform.api.system.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.tickmate.common.jdbc.base.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serializable;

/**
 * 系统参数配置实体，对应数据库表 sys_config
 *
 * @author hguanchao
 */
@Data
@TableName(value = "sys_config")
@EqualsAndHashCode(callSuper = true)
public class Config extends BaseEntity implements Serializable {

    /**
     * 数据id
     */
    @TableId
    private Long id;

    /**
     * 租户编码
     */
    @TableField(fill = FieldFill.INSERT)
    private String tenantId;

    /**
     * 配置名称
     */
    private String name;

    /**
     * 配置键名
     */
    private String code;

    /**
     * 配置键值
     */
    private String value;

    /**
     * 是否系统内置 0=否 1=是
     */
    private Integer isInternal;
}
