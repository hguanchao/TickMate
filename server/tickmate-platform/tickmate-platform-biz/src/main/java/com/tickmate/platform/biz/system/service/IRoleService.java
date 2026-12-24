package com.tickmate.platform.biz.system.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.tickmate.common.jdbc.base.IService;
import com.tickmate.platform.api.system.dto.RoleAuthorize;
import com.tickmate.platform.api.system.dto.RoleDTO;
import com.tickmate.platform.api.system.dto.query.RoleQuery;
import com.tickmate.platform.api.system.entity.Role;
import com.tickmate.platform.api.system.vo.RoleVO;
import com.tickmate.platform.api.system.vo.tree.MenuTree;

import java.util.List;

/**
 * 角色管理服务接口
 * <p>
 * 提供角色的分页查询、保存、删除，以及角色菜单授权与数据范围授权能力。
 *
 * @author hguanchao
 */
public interface IRoleService extends IService<Role> {

    /**
     * 角色管理-分页列表
     *
     * @param body 查询条件
     * @return IPage<RoleVO> 分页列表
     */
    IPage<RoleVO> pageList(RoleQuery body);

    /**
     * 角色管理-编辑信息
     *
     * @param body 表单数据
     * @return true 成功 || false 失败
     */
    boolean save(RoleDTO body);

    /**
     * 角色管理-删除信息
     *
     * @param ids 数据id(支持批量)
     * @return true 成功 || false 失败
     */
    boolean deleted(List<Long> ids);

    /**
     * 角色管理-角色菜单列表
     *
     * @param id 角色id
     * @return List 菜单列表
     */
    List<MenuTree> menuList(Long id);

    /**
     * 角色管理-角色授权菜单
     *
     * @param body 表单数据
     * @return true 成功 || false 失败
     */
    boolean authorizeMenu(RoleAuthorize<Long, Long> body);

    /**
     * 角色管理-角色授权数据范围
     *
     * @param id        角色id
     * @param dataScope 数据范围
     * @param deptIds   自定义部门id集合
     * @return true 成功 || false 失败
     */
    boolean authorizeDataScope(Long id, Integer dataScope, List<Long> deptIds);
}
