package com.tickmate.platform.api.chat.dto;

import lombok.Data;

import java.io.Serializable;
import java.util.Date;

/**
 * 会话列表接口返回对象。
 */
@Data
public class ChatSessionVO implements Serializable {

    private Long id;

    private String sessionNo;

    private String title;

    private Integer status;

    private Date createTime;

    private Date updateTime;
}
