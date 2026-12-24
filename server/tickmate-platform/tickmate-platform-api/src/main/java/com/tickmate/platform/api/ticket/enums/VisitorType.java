package com.tickmate.platform.api.ticket.enums;

/**
 * 游客类型枚举：与票种适用条件（apply_condition_json）配合做组合校验
 *
 * @author hguanchao
 */
public enum VisitorType {

    /** 成人 */
    ADULT("成人"),

    /** 儿童（按身高校验适用票种） */
    CHILD("儿童"),

    /** 学生（按证件校验） */
    STUDENT("学生"),

    /** 老人（按年龄校验） */
    SENIOR("老人");

    /** 中文名称 */
    private final String label;

    VisitorType(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
