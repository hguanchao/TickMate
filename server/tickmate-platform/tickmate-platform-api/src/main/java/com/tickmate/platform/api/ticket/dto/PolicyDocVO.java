package com.tickmate.platform.api.ticket.dto;

import lombok.Data;

import java.io.Serializable;
import java.time.LocalDate;
import java.util.Date;

/**
 * 政策文档列表接口返回对象。
 */
@Data
public class PolicyDocVO implements Serializable {

    private Long id;

    private String docType;

    private String title;

    private String content;

    private String sourceUrl;

    private LocalDate effectiveDate;

    private LocalDate expireDate;

    private Integer version;

    private Integer status;

    private Date createTime;

    private Date updateTime;
}
