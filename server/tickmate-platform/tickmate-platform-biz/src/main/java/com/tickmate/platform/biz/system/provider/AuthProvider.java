package com.tickmate.platform.biz.system.provider;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.tickmate.common.core.constant.SysConst;
import com.tickmate.common.core.utils.BeanUtil;
import com.tickmate.common.core.utils.CollUtil;
import com.tickmate.common.core.utils.CryptoUtil;
import com.tickmate.common.core.utils.NumUtil;
import com.tickmate.common.core.utils.ObjUtil;
import com.tickmate.common.core.utils.StrUtil;
import com.tickmate.common.security.provider.PermissionProvider;
import com.tickmate.common.security.model.AuthPerm;
import com.tickmate.common.security.model.AuthUser;
import com.tickmate.platform.api.system.entity.Menu;
import com.tickmate.platform.api.system.entity.Role;
import com.tickmate.platform.api.system.entity.RoleDept;
import com.tickmate.platform.api.system.entity.User;
import com.tickmate.platform.api.system.enums.DataScopeEnum;
import com.tickmate.platform.biz.system.service.IDeptService;
import com.tickmate.platform.biz.system.service.IRoleDeptService;
import com.tickmate.platform.biz.system.service.IRoleMenuService;
import com.tickmate.platform.biz.system.service.IUserRoleService;
import com.tickmate.platform.biz.system.service.IUserService;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Component;

/**
 * 平台认证与权限提供者
 * <p>
 * 提供用户认证、权限查询能力，并实现权限提供者接口供安全框架调用。
 * 单体架构（ADR-001）下无需 Feign：Matps 中同类逻辑由 PlatformFeign 承担
 * 并对外暴露 /inner 端点，TickMate 直接以本地 Bean 提供相同能力。
 *
 * @author hguanchao
 */
@Component
public class AuthProvider implements PermissionProvider {
    /** 用户服务：账号认证、用户信息查询 */
    @Autowired
    private IUserService userService;
    /** 部门服务：查询用户所属部门与数据范围 */
    @Autowired
    private IDeptService deptService;
    /** 用户-角色关联服务：查询用户的角色编码 */
    @Autowired
    private IUserRoleService userRoleService;
    /** 角色-菜单关联服务：查询角色拥有的菜单权限 */
    @Autowired
    private IRoleMenuService roleMenuService;
    /** 角色-部门关联服务：查询角色自定义的数据范围部门 */
    @Autowired
    private IRoleDeptService roleDeptService;

    /**
     * 校验账号密码并组装认证用户信息
     *
     * @param tenantId 租户编码
     * @param account  用户账号
     * @param password 明文密码
     * @return 校验通过返回认证用户信息（含角色与数据范围），否则返回 null
     */
    public AuthUser userAuth(String tenantId, String account, String password) {
        User user = userService.auth(tenantId, account);
        // 用户不存在或 bcrypt 密文不匹配时统一返回 null，避免暴露具体失败原因
        if (user == null || !CryptoUtil.bcryptMatches(password, user.getPassword())) {
            return null;
        }
        AuthUser authUser = BeanUtil.copy(user, AuthUser.class);
        List<Role> userRoles = userRoleService.userRoles(CollUtil.asList(user.getId()));
        String roleId = CollUtil.isEmpty(userRoles) ? "" : userRoles.stream()
                .map(item -> StrUtil.toStr(item.getId()))
                .collect(Collectors.joining(","));
        authUser.setRoleId(roleId);
        fillDataScope(authUser, NumUtil.toLong(user.getDeptId()), userRoles);
        return authUser;
    }

    /**
     * 查询用户拥有的权限菜单（结果按用户id缓存）
     *
     * @param userId 用户id
     * @return 用户权限列表，用户id为空或无角色时返回空列表
     */
    @Override
    @Cacheable(cacheNames = "user:permissions", key = "#userId", condition = "#userId != null")
    public List<AuthPerm> userPermissions(Long userId) {
        if (userId == null) {
            return Collections.emptyList();
        }
        boolean isSuper = false;
        List<Long> roleIds = new ArrayList<>();
        List<Role> userRoles = userRoleService.userRoles(CollUtil.asList(userId));
        for (Role role : userRoles) {
            // 任一角色编码为超管编码即视为超级管理员，可查看全部菜单
            if (ObjUtil.equals(SysConst.SUPER_ADMIN_CODE, role.getCode())) {
                isSuper = true;
            }
            roleIds.add(role.getId());
        }
        if (!isSuper && CollUtil.isEmpty(roleIds)) {
            return Collections.emptyList();
        }
        List<Menu> permissions = roleMenuService.roleMenus(isSuper ? Collections.emptyList() : roleIds);
        return BeanUtil.copy(permissions, AuthPerm.class);
    }

    /**
     * 根据用户拥有的多个角色合并计算数据权限范围
     * <p>
     * 数据范围按「全部数据 &gt; 自定义部门 &gt; 本部门及下级 &gt; 本部门 &gt; 仅本人」取并集；
     * 只要有一个角色可看全部数据，直接标记为全部可见。
     *
     * @param authUser 待填充数据范围的认证用户
     * @param deptId   用户所属部门id
     * @param roles    用户拥有的角色列表
     */
    private void fillDataScope(AuthUser authUser, Long deptId, List<Role> roles) {
        Set<Long> deptIds = new HashSet<>();
        Set<Long> customDeptIds = new HashSet<>();
        boolean self = false;
        for (Role role : roles) {
            DataScopeEnum scope = DataScopeEnum.of(role.getDataScope());
            if (scope == null) {
                continue;
            }
            switch (scope) {
                // 可看全部时其余角色不必再算，直接定稿返回
                case ALL -> {
                    authUser.setDataAll(true);
                    authUser.setDataSelf(false);
                    authUser.setDataDeptIds(Set.of());
                    return;
                }
                case CUSTOM -> customDeptIds.addAll(roleDeptService.listObjs(Wrappers.<RoleDept>lambdaQuery()
                                                                             .select(RoleDept::getDeptId).eq(RoleDept::getRoleId, role.getId())));
                case DEPT -> Optional.ofNullable(deptId).ifPresent(deptIds::add);
                case DEPT_AND_CHILD -> Optional.ofNullable(deptId)
                    .ifPresent(id -> deptIds.addAll(deptService.selfAndChildIds(List.of(id))));
                case SELF -> self = true;
            }
        }
        if (!customDeptIds.isEmpty()) {
            deptIds.addAll(deptService.selfAndChildIds(List.copyOf(customDeptIds)));
        }
        authUser.setDataAll(false);
        authUser.setDataSelf(self);
        authUser.setDataDeptIds(deptIds);
    }
}
