package com.tickmate.platform.biz.system.service;

import com.tickmate.common.jdbc.base.IService;
import com.tickmate.platform.api.system.dto.RoleAuthorize;
import com.tickmate.platform.api.system.entity.Role;
import com.tickmate.platform.api.system.entity.UserRole;

import java.util.List;

/**
 * 用户角色服务接口
 * <p>
 * 提供角色与用户角色的批量查询，以及给用户分配角色并同步超管标记的能力。
 *
 * @author hguanchao
 */
public interface IUserRoleService extends IService<UserRole> {

    /**
     * 角色列表
     *
     * @param roleIds 角色id(支持批量查询)
     * @return List 角色列表
     */
    List<Role> roles(List<Long> roleIds);

    /**
     * 用户角色列表
     *
     * @param userIds 用户id(支持批量查询)
     * @return List 角色列表
     */
    List<Role> userRoles(List<Long> userIds);

    /**
     * 用户授权角色
     *
     * @param body 参数体
     * @return true 成功 || false 失败
     */
    boolean authorizeRole(RoleAuthorize<Long, Long> body);
}
