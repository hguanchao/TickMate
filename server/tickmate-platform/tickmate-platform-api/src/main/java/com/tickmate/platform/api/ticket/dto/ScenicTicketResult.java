package com.tickmate.platform.api.ticket.dto;

import lombok.Data;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

/**
 * 门票查询结果：search_scenic_tickets 工具的 data 部分
 *
 * @author hguanchao
 */
@Data
public class ScenicTicketResult implements Serializable {

    /** 景区id */
    private Long scenicId;

    /** 景区编码 */
    private String scenicCode;

    /** 景区名称 */
    private String scenicName;

    /** 所在城市 */
    private String city;

    /** 景区等级 */
    private String level;

    /** 景区地址 */
    private String address;

    /** 开闭园时间描述 */
    private String openTimeDesc;

    /** 是否需实名预约 0=否 1=是 */
    private Integer reservationRequired;

    /** 提前放票天数 */
    private Integer bookingLeadDays;

    /** 游玩日期（yyyy-MM-dd） */
    private String visitDate;

    /** 场次时段（空=全天） */
    private String timeSlot;

    /** 是否节假日价 */
    private Boolean holiday;

    /** 可售票种报价列表（已按游客构成过滤适用条件） */
    private List<TicketOffer> offers = new ArrayList<>();

    /** 提示信息（如"该日期需提前 N 天预约"） */
    private List<String> notices = new ArrayList<>();
}
