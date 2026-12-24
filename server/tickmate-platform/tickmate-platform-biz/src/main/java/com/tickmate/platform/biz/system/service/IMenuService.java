package com.tickmate.platform.biz.system.service;

import com.tickmate.common.jdbc.base.IService;
import com.tickmate.platform.api.system.dto.MenuDTO;
import com.tickmate.platform.api.system.dto.query.MenuQuery;
import com.tickmate.platform.api.system.entity.Menu;
import com.tickmate.platform.api.system.vo.tree.MenuTree;

import java.util.List;

/**
 * 菜单管理服务接口
 * <p>
 * 提供菜单树查询、保存与删除能力，菜单变更后会清理用户权限缓存。
 *
 * @author hguanchao
 */
public interface IMenuService extends IService<Menu> {

    /**
     * 菜单管理-树形列表
     *
     * @param body 查询条件
     * @return List<TreeNode> 树形列表
     */
    List<MenuTree> treeList(MenuQuery body);

    /**
     * 菜单管理-编辑信息
     *
     * @param body 表单数据
     * @return true 成功 || false 失败
     */
    boolean save(MenuDTO body);

    /**
     * 菜单管理-删除信息
     *
     * @param ids 菜单id(支持批量)
     * @return true 成功 || false 失败
     */
    boolean deleted(List<Long> ids);
}
