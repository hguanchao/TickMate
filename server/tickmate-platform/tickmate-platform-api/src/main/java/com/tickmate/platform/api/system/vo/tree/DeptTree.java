package com.tickmate.platform.api.system.vo.tree;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.tickmate.common.core.model.node.TreeNode;
import com.tickmate.common.core.utils.DateUtil;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.util.Date;

/**
 * 部门树节点，用于组装部门树；id、parentId、children 等层级字段继承自 TreeNode
 *
 * @author hguanchao
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class DeptTree extends TreeNode<DeptTree> {

    /**
     * 租户编码
     */
    @Schema(description = "租户编码")
    private String tenantId;

    /**
     * 部门编码
     */
    @Schema(description = "部门编码")
    private String code;

    /**
     * 部门名称
     */
    @Schema(description = "部门名称")
    private String name;

    /**
     * 部门状态：0=禁用 1=正常
     */
    @Schema(description = "部门状态 0=禁用 1=正常")
    private Integer status;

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
