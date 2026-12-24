package com.tickmate.platform.api.ticket.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.tickmate.common.jdbc.base.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serializable;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 分时场次与库存表实体
 *
 * @author hguanchao
 */
@Data
@TableName(value = "ts_session")
@EqualsAndHashCode(callSuper = true)
public class TicketSession extends BaseEntity implements Serializable {

    /**
     * 通用场次票种标记：0=全票通用场次
     */
    public static final Long COMMON_TICKET_TYPE_ID = 0L;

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
     * 景区id
     */
    private Long scenicId;

    /**
     * 票种id（0=全票通用场次）
     */
    private Long ticketTypeId;

    /**
     * 游玩日期
     */
    private LocalDate visitDate;

    /**
     * 场次时段（上午/下午/全天/09:00-12:00）
     */
    private String timeSlot;

    /**
     * 是否节假日价 0=平日价 1=节假日价
     */
    private Integer holidayFlag;

    /**
     * 总库存
     */
    private Integer totalQty;

    /**
     * 剩余库存（扣减带 remain_qty > 0 乐观条件）
     */
    private Integer remainQty;

    /**
     * 放票时间
     */
    private LocalDateTime releaseTime;

    /**
     * 状态 0=停售 1=可售
     */
    private Integer status;
}
