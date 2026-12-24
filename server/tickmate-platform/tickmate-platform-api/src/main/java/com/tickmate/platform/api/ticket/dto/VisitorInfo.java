package com.tickmate.platform.api.ticket.dto;

import lombok.Data;

import java.io.Serializable;

/**
 * 实名游客信息（下单确认入参；证件号 AES 加密存储、展示脱敏）
 *
 * @author hguanchao
 */
@Data
public class VisitorInfo implements Serializable {

    /** 游客姓名 */
    private String name;

    /** 证件类型 ID_CARD/PASSPORT，缺省身份证 */
    private String idCardType;

    /** 证件号（明文入参，落库前加密） */
    private String idCardNo;

    /** 游客类型 ADULT/CHILD/STUDENT/SENIOR，可空 */
    private String visitorType;
}
