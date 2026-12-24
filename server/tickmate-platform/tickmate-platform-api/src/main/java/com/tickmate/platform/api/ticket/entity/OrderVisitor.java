package com.tickmate.platform.api.ticket.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.tickmate.common.jdbc.base.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serializable;

/**
 * 订单实名游客表实体（需求文档 8.4：证件号 AES 加密存储、展示脱敏）
 *
 * @author hguanchao
 */
@Data
@TableName(value = "ts_order_visitor")
@EqualsAndHashCode(callSuper = true)
public class OrderVisitor extends BaseEntity implements Serializable {

    /** 默认证件类型：身份证 */
    public static final String ID_CARD = "ID_CARD";

    /** 数据id */
    @TableId
    private Long id;

    /** 租户编码（插入时自动填充） */
    @TableField(fill = FieldFill.INSERT)
    private String tenantId;

    /** 订单id */
    private Long orderId;

    /** 游客姓名 */
    private String name;

    /** 证件类型 ID_CARD/PASSPORT */
    private String idCardType;

    /** 证件号（AES 加密密文存储） */
    private String idCardNo;

    /** 游客类型 ADULT/CHILD/STUDENT/SENIOR */
    private String visitorType;

    /**
     * 证件号脱敏展示（需求文档：110***********1234）
     *
     * @param maskedMasked 密文或明文均可（按明文规则脱敏）
     * @return 脱敏结果
     */
    public static String maskIdCard(String idCardNo) {
        if (idCardNo == null || idCardNo.length() < 8) {
            return "****";
        }
        return idCardNo.substring(0, 3) + "***********" + idCardNo.substring(idCardNo.length() - 4);
    }
}
