package com.tickmate.platform.api.ticket.dto;

import lombok.Data;

import java.io.Serializable;

/**
 * 景区下拉列表接口返回对象。
 */
@Data
public class ScenicAreaVO implements Serializable {

    private Long id;

    private String code;

    private String name;

    private String city;

    private String level;

    private String address;

    private String openTimeDesc;
}
