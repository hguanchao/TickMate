package com.tickmate.platform.api.ticket.dto;

import lombok.Data;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

/**
 * 比价结果：最优组合 + 备选组合 + 规则说明（金额一律来自规则引擎，ADR-005）
 *
 * @author hguanchao
 */
@Data
public class ComboCompareResult implements Serializable {

    /** 景区id */
    private Long scenicId;

    /** 景区名称 */
    private String scenicName;

    /** 游玩日期（yyyy-MM-dd） */
    private String visitDate;

    /** 是否节假日价 */
    private Boolean holiday;

    /** 最优组合（总价最低；并列时票种数更少者优先） */
    private ComboPlan best;

    /** 备选组合（按总价升序，不含最优） */
    private List<ComboPlan> alternatives = new ArrayList<>();

    /** 规则说明（条件剔除原因、限购提示等） */
    private List<String> notes = new ArrayList<>();
}
