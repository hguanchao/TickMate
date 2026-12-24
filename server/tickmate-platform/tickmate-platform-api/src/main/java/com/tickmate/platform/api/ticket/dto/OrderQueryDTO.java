package com.tickmate.platform.api.ticket.dto;

import lombok.Data;

import java.io.Serializable;

/**
 * 订单分页查询入参（本人订单）
 *
 * @author hguanchao
 */
@Data
public class OrderQueryDTO implements Serializable {

    /** 订单状态，可空 */
    private String status;

    /** 页码，默认 1 */
    private Integer page;

    /** 页大小，默认 10 */
    private Integer size;
}
