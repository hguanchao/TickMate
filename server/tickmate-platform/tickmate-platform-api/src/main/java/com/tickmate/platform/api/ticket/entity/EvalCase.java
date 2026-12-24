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
 * 评测集表实体（需求文档 8.9，M2 种子 50 题，M4 评测引擎消费）
 *
 * @author hguanchao
 */
@Data
@TableName(value = "ts_eval_case")
@EqualsAndHashCode(callSuper = true)
public class EvalCase extends BaseEntity implements Serializable {

    /** 数据id */
    @TableId
    private Long id;

    /** 租户编码（插入时自动填充） */
    @TableField(fill = FieldFill.INSERT)
    private String tenantId;

    /** 景区id（通用评测题为空） */
    private Long scenicId;

    /** 评测问题 */
    private String question;

    /** 期望答案要点（多要点用分号分隔） */
    private String expectedAnswer;

    /** 期望引用来源 */
    private String expectedSourceUrl;

    /** 评测分类 POLICY=政策 PRICE=价格 COMBO=组合 ORDER=订单 REFUND=退改 */
    private String category;

    /** 是否启用 0=否 1=是 */
    private Integer enabled;
}
