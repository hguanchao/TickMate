package com.tickmate.platform.api.ticket.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.tickmate.common.jdbc.base.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serializable;

/**
 * 景区表实体
 *
 * @author hguanchao
 */
@Data
@TableName(value = "ts_scenic_area")
@EqualsAndHashCode(callSuper = true)
public class ScenicArea extends BaseEntity implements Serializable {

    /**
     * 数据id
     */
    @TableId
    private Long id;

    /**
     * 租户编码（插入时自动填充）
     */
    @TableField(fill = FieldFill.INSERT)
    private String tenantId;

    /**
     * 景区编码（gugong/chimelong…）
     */
    private String code;

    /**
     * 景区名称
     */
    private String name;

    /**
     * 所在城市
     */
    private String city;

    /**
     * 景区等级（5A/4A…）
     */
    private String level;

    /**
     * 景区地址
     */
    private String address;

    /**
     * 开闭园时间描述
     */
    private String openTimeDesc;

    /**
     * 是否需实名预约 0=否 1=是
     */
    private Integer reservationRequired;

    /**
     * 提前放票天数
     */
    private Integer bookingLeadDays;

    /**
     * 上架状态 0=下架 1=上架
     */
    private Integer status;
}
