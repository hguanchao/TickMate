package com.tickmate.platform.biz.system.service;

import com.tickmate.common.jdbc.base.IService;
import com.tickmate.platform.api.system.dto.RoleAuthorize;
import com.tickmate.platform.api.system.entity.Menu;
import com.tickmate.platform.api.system.entity.RoleMenu;

import java.util.List;

/**
 * 角色菜单授权服务接口
 * <p>
 * 提供角色已授权菜单的查询，以及给角色重新分配菜单权限的能力。
 *
 * @author hguanchao
 */
public interface IRoleMenuService extends IService<RoleMenu> {

    /**
     * 角色菜单列表
     *
     * @param roleId 角色id
     * @return List 菜单列表
     */
    List<Menu> roleMenus(Long roleId);

    /**
     * 角色菜单列表
     *
     * @param roleIds 角色id(支持批量查询)
     * @return List 菜单列表
     */
    List<Menu> roleMenus(List<Long> roleIds);

    /**
     * 角色授权菜单
     *
     * @param body 参数体
     * @return true 成功 || false 失败
     */
    boolean authorizeMenu(RoleAuthorize<Long, Long> body);
}
