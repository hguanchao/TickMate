package com.tickmate.platform.api.system.vo.tree;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.tickmate.common.core.model.node.TreeNode;
import com.tickmate.common.core.utils.DateUtil;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.util.Date;

/**
 * 区域树节点，用于组装行政区域树；id、parentId、children 等层级字段继承自 TreeNode
 *
 * @author hguanchao
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class RegionTree extends TreeNode<RegionTree> {

    /**
     * 区域编码
     */
    @Schema(description = "区域编码")
    private String code;

    /**
     * 区域名称
     */
    @Schema(description = "区域名称")
    private String name;

    /**
     * 排序，数值越小越靠前
     */
    @Schema(description = "排序")
    private Integer sort;

    /**
     * 状态：0=禁用 1=正常
     */
    @Schema(description = "状态 0=禁用 1=正常")
    private Integer status;

    /**
     * 是否存在下级区域：有启用中的子区域时为 true，供前端树形懒加载判断是否还能展开
     */
    @Schema(description = "是否存在子节点")
    private Boolean isLeaf;

    /**
     * 创建时间（格式 yyyy-MM-dd HH:mm:ss）
     */
    @Schema(description = "创建时间")
    @JsonFormat(pattern = DateUtil.NORM_DATETIME_PATTERN)
    private Date createTime;
}
