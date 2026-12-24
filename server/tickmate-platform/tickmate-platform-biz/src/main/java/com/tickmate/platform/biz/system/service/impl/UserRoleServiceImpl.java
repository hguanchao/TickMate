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
import com.tickmate.platform.api.system.entity.Role;
import com.tickmate.platform.api.system.entity.UserRole;
import com.tickmate.platform.biz.system.mapper.UserRoleMapper;
import com.tickmate.platform.biz.system.service.IUserRoleService;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import static com.tickmate.common.core.constant.SysConst.SUPER_ADMIN_CODE;

/**
 * 用户角色服务实现
 * <p>
 * 提供角色/用户角色的批量查询，以及用户角色授权（仅超管可操作）；授权后同步用户的超管标记并清空权限缓存。
 *
 * @author hguanchao
 */
@Service
public class UserRoleServiceImpl extends ServiceImpl<UserRoleMapper, UserRole> implements IUserRoleService {

    /**
     * 根据角色id集合批量查询角色列表
     *
     * @param roleIds 角色id集合
     * @return 角色列表，入参为空时返回空列表
     */
    @Override
    public List<Role> roles(List<Long> roleIds) {
        if (CollUtil.isEmpty(roleIds)) {
            return Collections.emptyList();
        }
        // Mapper 侧按逗号拼接的角色id串批量查询
        return baseMapper.selectRoleListByRoleIds(StrUtil.join(roleIds));
    }

    /**
     * 根据用户id集合批量查询这些用户拥有的角色列表
     *
     * @param userIds 用户id集合
     * @return 角色列表，入参为空时返回空列表
     */
    @Override
    public List<Role> userRoles(List<Long> userIds) {
        if (CollUtil.isEmpty(userIds)) {
            return Collections.emptyList();
        }
        // Mapper 侧按逗号拼接的用户id串批量查询
        return baseMapper.selectUserRoleListByUserIds(StrUtil.join(userIds));
    }

    /**
     * 给用户重新分配角色，并同步更新这些用户的超管标记
     *
     * @param body 授权参数体，authorizedIds 为用户id集合，authorizeIds 为角色id集合
     * @return 是否授权成功
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    @CacheEvict(cacheNames = "user:permissions", allEntries = true)
    public boolean authorizeRole(RoleAuthorize<Long, Long> body) {
        // 授权会改写用户的超管标记，属于提权操作，只允许超管执行
        if (!AuthUtil.isSuper()) {
            throw new AuthException(HttpStatus.FORBIDDEN);
        }
        List<Long> userIds = body.getAuthorizedIds();
        List<Long> roleIds = body.getAuthorizeIds();
        if (CollUtil.isEmpty(roleIds) || CollUtil.isEmpty(userIds)) {
            throw new ServiceException("请选择要授权的用户或角色");
        }
        // 先清空这些用户原有的角色关联，再按新集合重建
        remove(Wrappers.<UserRole>lambdaQuery().in(UserRole::getUserId, userIds));
        List<UserRole> userRoleList = new ArrayList<>();
        userIds.forEach(userId -> roleIds.forEach(roleId -> userRoleList.add(new UserRole(userId, roleId))));
        boolean isSuccess = saveBatch(userRoleList);
        if (isSuccess) {
            List<Role> roles = roles(roleIds);
            List<String> roleCodes = roles.stream().map(Role::getCode).toList();
            // 只要分配的角色中包含超管角色编码，就把用户标记为超级管理员
            int isSuper = roleCodes.contains(SUPER_ADMIN_CODE) ? 1 : 0;
            // 授权后按用户重算超管标记，避免状态残留
            baseMapper.updateSuperUserByUserIds(userIds, isSuper);
        }
        return isSuccess;
    }
}
