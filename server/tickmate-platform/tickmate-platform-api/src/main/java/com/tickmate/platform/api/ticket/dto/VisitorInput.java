package com.tickmate.platform.api.ticket.dto;

import com.tickmate.platform.api.ticket.enums.VisitorType;
import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 游客输入：对话槽位解析结果（类型+数量+可选校验属性）
 *
 * @author hguanchao
 */
@Data
public class VisitorInput implements Serializable {

    /** 免票身高阈值（米）：不高于该身高按免票处理，Mock 中仅用于提示 */
    public static final BigDecimal FREE_HEIGHT_M = new BigDecimal("1.2");

    /** 儿童票身高上限（米）：高于该身高不得购买儿童票 */
    public static final BigDecimal CHILD_MAX_HEIGHT_M = new BigDecimal("1.5");

    /** 老人票年龄下限 */
    public static final int SENIOR_MIN_AGE = 65;

    /** 游客类型 */
    private VisitorType type;

    /** 数量 */
    private Integer count;

    /** 身高（米），儿童票条件校验用，可空 */
    private BigDecimal heightM;

    /** 年龄，老人票条件校验用，可空 */
    private Integer age;

    /** 证件类型，学生票条件校验用，可空 */
    private String certType;

    /**
     * 构造成人游客输入
     *
     * @param count 数量
     * @return 成人游客输入
     */
    public static VisitorInput adult(int count) {
        VisitorInput visitor = new VisitorInput();
        visitor.setType(VisitorType.ADULT);
        visitor.setCount(count);
        return visitor;
    }

    /**
     * 构造儿童游客输入
     *
     * @param count 数量
     * @return 儿童游客输入
     */
    public static VisitorInput child(int count) {
        VisitorInput visitor = new VisitorInput();
        visitor.setType(VisitorType.CHILD);
        visitor.setCount(count);
        return visitor;
    }

    /**
     * 构造学生游客输入
     *
     * @param count 数量
     * @return 学生游客输入
     */
    public static VisitorInput student(int count) {
        VisitorInput visitor = new VisitorInput();
        visitor.setType(VisitorType.STUDENT);
        visitor.setCount(count);
        return visitor;
    }

    /**
     * 构造老人游客输入
     *
     * @param count 数量
     * @return 老人游客输入
     */
    public static VisitorInput senior(int count) {
        VisitorInput visitor = new VisitorInput();
        visitor.setType(VisitorType.SENIOR);
        visitor.setCount(count);
        return visitor;
    }
}
