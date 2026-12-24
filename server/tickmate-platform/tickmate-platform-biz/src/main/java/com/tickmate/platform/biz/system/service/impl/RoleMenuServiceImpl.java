package com.tickmate.platform.biz.system.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.tickmate.common.core.exception.AuthException;
import com.tickmate.common.core.exception.ServiceException;
import com.tickmate.common.core.http.HttpStatus;
import com.tickmate.common.core.utils.CollUtil;
import com.tickmate.common.core.utils.StrUtil;
import com.tickmate.common.jdbc.base.ServiceImpl;
import com.tickmate.common.security.utils.AuthUtil;
import com.tickmate.platform.api.system.dto.RoleAuthorize;
import com.tickmate.platform.api.system.entity.Menu;
import com.tickmate.platform.api.system.entity.RoleMenu;
import com.tickmate.platform.biz.system.mapper.MenuMapper;
import com.tickmate.platform.biz.system.mapper.RoleMapper;
import com.tickmate.platform.biz.system.mapper.RoleMenuMapper;
import com.tickmate.platform.biz.system.service.IRoleMenuService;
import java.util.ArrayList;
import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 角色菜单授权服务实现
 * <p>
 * 提供角色已授权菜单查询与菜单授权保存；授权变更后清空用户权限缓存。
 *
 * @author hguanchao
 */
@Service
public class RoleMenuServiceImpl extends ServiceImpl<RoleMenuMapper, RoleMenu> implements IRoleMenuService {
    @Autowired
    private RoleMapper roleMapper;
    @Autowired
    private MenuMapper menuMapper;

    /**
     * 查询单个角色已授权的菜单列表
     *
     * @param roleId 角色id
     * @return 菜单列表
     */
    @Override
    public List<Menu> roleMenus(Long roleId) {
        return roleMenus(CollUtil.asList(roleId));
    }

    /**
     * 批量查询多个角色已授权的菜单列表
     *
     * @param roleIds 角色id集合
     * @return 菜单列表；角色id集合为空时返回全部菜单（超级管理员场景）
     */
    @Override
    public List<Menu> roleMenus(List<Long> roleIds) {
        // 角色id集合为空表示不按角色过滤，Mapper 侧会返回全部菜单（超级管理员场景）
        String roleIdStr = CollUtil.isEmpty(roleIds) ? "" : StrUtil.join(roleIds);
        return baseMapper.selectRoleMenuListByRoleId(roleIdStr);
    }

    /**
     * 给角色重新授权菜单
     *
     * @param body 授权参数体，authorizedIds 为角色id集合，authorizeIds 为菜单id集合
     * @return 是否授权成功
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    @CacheEvict(cacheNames = "user:permissions", allEntries = true)
    public boolean authorizeMenu(RoleAuthorize<Long, Long> body) {
        // 给角色挂菜单等同于分配权限，只允许超管执行
        if (!AuthUtil.isSuper()) {
            throw new AuthException(HttpStatus.FORBIDDEN);
        }
        // authorizedIds 是被授权的角色、authorizeIds 是授予的菜单，写反会落成 (菜单id, 角色id) 导致查询恒空
        List<Long> roleIds = body.getAuthorizedIds();
        List<Long> menuIds = body.getAuthorizeIds();
        if (CollUtil.isEmpty(roleIds)) {
            throw new ServiceException("请选择要授权的角色");
        }
        // 先清空再按新集合重建，空菜单集合表示撤销该角色的全部菜单授权
        remove(Wrappers.<RoleMenu>lambdaQuery().in(RoleMenu::getRoleId, roleIds));
        if (CollUtil.isEmpty(menuIds)) {
            return true;
        }
        List<RoleMenu> menuRoleList = new ArrayList<>();
        menuIds.forEach(menuId -> roleIds.forEach(roleId -> menuRoleList.add(new RoleMenu(roleId, menuId))));
        return saveBatch(menuRoleList);
    }
}
