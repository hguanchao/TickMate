package com.tickmate.platform.api.system.vo.tree;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.tickmate.common.core.model.node.TreeNode;
import com.tickmate.common.core.utils.DateUtil;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.util.Date;

/**
 * 字典树节点，用于组装字典树；id、parentId、children 等层级字段继承自 TreeNode
 *
 * @author hguanchao
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class DictTree extends TreeNode<DictTree> {

    /**
     * 租户编码
     */
    @Schema(description = "租户编码")
    private String tenantId;

    /**
     * 字典码（同一类字典的分组编码）
     */
    @Schema(description = "字典码")
    private String code;

    /**
     * 字典标签（页面展示的文字）
     */
    @Schema(description = "字典标签")
    private String label;

    /**
     * 字典值（实际保存和提交的值）
     */
    @Schema(description = "字典值")
    private String value;

    /**
     * 显示顺序，数值越小越靠前
     */
    @Schema(description = "显示顺序")
    private Integer sort;

    /**
     * 创建时间（格式 yyyy-MM-dd HH:mm:ss）
     */
    @Schema(description = "创建时间")
    @JsonFormat(pattern = DateUtil.NORM_DATETIME_PATTERN)
    private Date createTime;
}
