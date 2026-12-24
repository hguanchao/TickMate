package com.tickmate.platform.api.ticket.dto;

import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/**
 * 组合方案：比价结果中的单个可行方案（票种×数量×小计）
 *
 * @author hguanchao
 */
@Data
public class ComboPlan implements Serializable {

    /** 方案明细项 */
    private List<ComboItem> items = new ArrayList<>();

    /** 方案总价 */
    private BigDecimal totalAmount = BigDecimal.ZERO;

    /** 方案说明（如"家庭套票更划算"） */
    private String remark;

    /**
     * 累加一个明细项并同步更新总价
     *
     * @param item 明细项
     */
    public void addItem(ComboItem item) {
        this.items.add(item);
        this.totalAmount = this.totalAmount.add(item.getSubtotal());
    }

    /**
     * 方案明细项：票种×数量×小计
     */
    @Data
    public static class ComboItem implements Serializable {

        /** 票种id */
        private Long ticketTypeId;

        /** 票种名称 */
        private String ticketName;

        /** 成交单价（当日价） */
        private BigDecimal unitPrice;

        /** 数量 */
        private Integer quantity;

        /** 小计 */
        private BigDecimal subtotal;
    }
}
