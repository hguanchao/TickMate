package com.tickmate.common.core.model.node;

import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.media.Schema;
import java.util.ArrayList;
import java.util.List;
import lombok.Data;
import tools.jackson.databind.annotation.JsonSerialize;
import tools.jackson.databind.ser.std.ToStringSerializer;

/**
 * 树节点基类，配合 TreeUtil 组树
 *
 * <p>子类声明为 {@code XxxTree extends TreeNode<XxxTree>}，保证子节点业务字段不丢失；
 * id 与 parentId 序列化为字符串，避免前端 Long 精度丢失。
 *
 * @author hguanchao
 */
@Data
public class TreeNode<T extends TreeNode<T>> {

    /** 当前节点id，序列化为字符串避免前端 Long 精度丢失 */
    @Schema(description = "节点id")
    @JsonSerialize(using = ToStringSerializer.class)
    protected Long id;

    /** 父节点id，根节点通常为 0 或 null */
    @Schema(description = "父节点id")
    @JsonSerialize(using = ToStringSerializer.class)
    protected Long parentId;

    /** 子节点列表，由 TreeUtil 组树时装配 */
    @Schema(description = "子节点")
    @JsonInclude(JsonInclude.Include.NON_EMPTY)
    protected List<T> children = new ArrayList<>();
}
