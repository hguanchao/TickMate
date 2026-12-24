package com.tickmate.platform.api.ticket.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.tickmate.common.jdbc.base.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 票种表实体
 *
 * @author hguanchao
 */
@Data
@TableName(value = "ts_ticket_type")
@EqualsAndHashCode(callSuper = true)
public class TicketType extends BaseEntity implements Serializable {

    /**
     * 票种类型：单票
     */
    public static final String KIND_SINGLE = "SINGLE";

    /**
     * 票种类型：联票套票
     */
    public static final String KIND_COMBO = "COMBO";

    /**
     * 退改类型：不可退
     */
    public static final String REFUND_NO = "NO_REFUND";

    /**
     * 退改类型：免费退
     */
    public static final String REFUND_FREE = "FREE_REFUND";

    /**
     * 退改类型：扣费退
     */
    public static final String REFUND_FEE = "FEE_REFUND";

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
     * 所属景区id
     */
    private Long scenicId;

    /**
     * 票种名称（成人票/儿童票/家庭套票/双园联票…）
     */
    private String name;

    /**
     * 票种类型 SINGLE=单票 COMBO=联票套票
     */
    private String ticketKind;

    /**
     * 平日价
     */
    private BigDecimal priceNormal;

    /**
     * 节假日价
     */
    private BigDecimal priceHoliday;

    /**
     * 适用条件描述（身高/年龄/证件）
     */
    private String applyRule;

    /**
     * 结构化适用条件（type=HEIGHT/AGE/CERT, op, value）
     */
    private String applyConditionJson;

    /**
     * 有效期类型 SAME_DAY=当日有效 AFTER_DAYS=购买后X天 FIXED_PERIOD=固定时段
     */
    private String validType;

    /**
     * 退改类型 NO_REFUND=不可退 FREE_REFUND=免费退 FEE_REFUND=扣费退
     */
    private String refundType;

    /**
     * 套票组合明细 JSON：[{"ticketTypeId":1,"quantity":2}]，SINGLE 时为空
     */
    private String comboItemsJson;

    /**
     * 可预售天数
     */
    private Integer preSaleDays;

    /**
     * 每单限购数量
     */
    private Integer perOrderLimit;

    /**
     * 上架状态 0=下架 1=上架
     */
    private Integer status;
}
