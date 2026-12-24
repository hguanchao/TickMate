package com.tickmate.platform.biz.system.service.impl;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.tickmate.common.core.constant.IntConst;
import com.tickmate.common.core.exception.AuthException;
import com.tickmate.common.core.exception.ServiceException;
import com.tickmate.common.core.http.HttpStatus;
import com.tickmate.common.core.utils.BeanUtil;
import com.tickmate.common.core.utils.CollUtil;
import com.tickmate.common.core.utils.ObjUtil;
import com.tickmate.common.jdbc.base.ServiceImpl;
import com.tickmate.common.jdbc.provider.Page;
import com.tickmate.common.security.utils.AuthUtil;
import com.tickmate.platform.api.system.dto.RoleAuthorize;
import com.tickmate.platform.api.system.dto.RoleDTO;
import com.tickmate.platform.api.system.dto.query.RoleQuery;
import com.tickmate.platform.api.system.entity.Menu;
import com.tickmate.platform.api.system.entity.Role;
import com.tickmate.platform.api.system.entity.RoleDept;
import com.tickmate.platform.api.system.entity.RoleMenu;
import com.tickmate.platform.api.system.entity.UserRole;
import com.tickmate.platform.api.system.enums.DataScopeEnum;
import com.tickmate.platform.api.system.vo.RoleVO;
import com.tickmate.platform.api.system.vo.tree.MenuTree;
import com.tickmate.platform.biz.system.mapper.RoleMapper;
import com.tickmate.platform.biz.system.service.IRoleDeptService;
import com.tickmate.platform.biz.system.service.IRoleMenuService;
import com.tickmate.platform.biz.system.service.IRoleService;
import com.tickmate.platform.biz.system.service.IUserRoleService;
import com.tickmate.platform.biz.system.wrapper.RoleWrapper;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 角色管理服务实现
 * <p>
 * 提供角色分页查询、保存、删除，以及菜单授权与数据范围授权；角色数据变化后会清空用户权限缓存。
 *
 * @author hguanchao
 */
@Service
public class RoleServiceImpl extends ServiceImpl<RoleMapper, Role> implements IRoleService {
    @Autowired
    private IRoleMenuService roleMenuService;
    @Autowired
    private IRoleDeptService roleDeptService;
    @Autowired
    private IUserRoleService userRoleService;

    /**
     * 分页查询角色列表，并回填每个角色自定义数据范围的部门id
     *
     * @param body 分页及筛选查询条件
     * @return 角色分页数据
     */
    @Override
    public IPage<RoleVO> pageList(RoleQuery body) {
        RoleWrapper wrapper = RoleWrapper.build();
        IPage<RoleVO> page = wrapper.pageVo(page(Page.create(body), wrapper.lambda(body)));
        if (CollUtil.isEmpty(page.getRecords())) {
            return page;
        }
        // 一次性取出全部角色部门授权并按角色id分组，避免在循环中逐条查库
        Map<Long, List<RoleDept>> grouping = roleDeptService.list().stream()
                .collect(Collectors.groupingBy(RoleDept::getRoleId));
        for (RoleVO record : page.getRecords()) {
            List<RoleDept> roleDepts = grouping.get(record.getId());
            if (CollUtil.isNotEmpty(roleDepts)) {
                record.setDeptIds(roleDepts.stream().map(RoleDept::getDeptId).collect(Collectors.toList()));
            }
        }
        return page;
    }

    /**
     * 保存角色（新增或修改），校验角色编码唯一；新角色默认使用自定义空数据范围
     *
     * @param body 角色表单数据
     * @return 是否保存成功
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    @CacheEvict(cacheNames = "user:permissions", allEntries = true)
    public boolean save(RoleDTO body) {
        Role role = BeanUtil.copy(body, Role.class);
        role.setTenantId(AuthUtil.getTenantId());
        // 校验角色编码唯一，修改时排除自身
        long count = count(Wrappers.<Role>lambdaQuery().eq(Role::getCode, role.getCode())
                .ne(ObjUtil.isNotEmpty(role.getId()), Role::getId, role.getId()));
        if (count > IntConst.ZERO) {
            throw new ServiceException("角色编码[" + role.getCode() + "]已存在");
        }
        // 新角色数据范围先置为自定义空授权，落库默认的「全部数据」等于默认放权
        if (ObjUtil.isEmpty(role.getId())) {
            role.setDataScope(DataScopeEnum.CUSTOM.getCode());
        }
        return saveOrUpdate(role);
    }

    /**
     * 批量删除角色，已分配给用户的角色不允许删除，并同步清理菜单与部门授权记录
     *
     * @param ids 待删除的角色id集合
     * @return 是否删除成功
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    @CacheEvict(cacheNames = "user:permissions", allEntries = true)
    public boolean deleted(List<Long> ids) {
        if (CollUtil.isEmpty(ids)) {
            throw new ServiceException("请选择要删除的角色");
        }
        // 拦住已分配给用户的角色，删除会让用户凭空失去权限
        long userCount = userRoleService.count(Wrappers.<UserRole>lambdaQuery().in(UserRole::getRoleId, ids));
        if (userCount > IntConst.ZERO) {
            throw new ServiceException("角色已分配给用户，请先解除授权");
        }
        boolean isSuccess = removeByIds(ids);
        if (isSuccess) {
            roleMenuService.remove(Wrappers.<RoleMenu>lambdaQuery().in(RoleMenu::getRoleId, ids));
            // 连带清掉部门授权记录，否则同编码重建角色会捡到上一份数据范围
            roleDeptService.remove(Wrappers.<RoleDept>lambdaQuery().in(RoleDept::getRoleId, ids));
        }
        return isSuccess;
    }

    /**
     * 查询角色已授权的菜单列表
     *
     * @param id 角色id
     * @return 菜单树节点列表
     */
    @Override
    public List<MenuTree> menuList(Long id) {
        List<Menu> menus = roleMenuService.roleMenus(CollUtil.asList(id));
        return BeanUtil.copy(menus, MenuTree.class);
    }

    /**
     * 给角色授权菜单，实际委托给角色菜单服务处理
     *
     * @param body 授权参数体，包含角色id集合与菜单id集合
     * @return 是否授权成功
     */
    @Override
    public boolean authorizeMenu(RoleAuthorize<Long, Long> body) {
        return roleMenuService.authorizeMenu(body);
    }

    /**
     * 给角色授权数据范围，仅超管可操作；自定义范围时同步保存选中的部门
     *
     * @param id        角色id
     * @param dataScope 数据范围枚举值
     * @param deptIds   自定义数据范围时的部门id集合
     * @return 是否授权成功
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean authorizeDataScope(Long id, Integer dataScope, List<Long> deptIds) {
        // 数据范围等于数据可见边界，与菜单授权一样只允许超管操作
        if (!AuthUtil.isSuper()) {
            throw new AuthException(HttpStatus.FORBIDDEN);
        }
        Role role = getById(id);
        if (ObjUtil.isEmpty(role)) {
            throw new ServiceException("角色不存在");
        }
        DataScopeEnum scope = DataScopeEnum.of(dataScope);
        if (scope == null) {
            throw new ServiceException("数据范围取值不合法");
        }
        RoleAuthorize<Long, Long> body = new RoleAuthorize<>();
        body.setAuthorizedIds(List.of(role.getId()));
        if (scope == DataScopeEnum.CUSTOM) {
            if (CollUtil.isEmpty(deptIds)) {
                // 拒绝空的「自定义」范围，空集合等于什么都看不到
                throw new ServiceException("自定义数据范围至少要选择一个部门");
            }
            body.setAuthorizeIds(deptIds);
        }
        boolean isSuccess = lambdaUpdate().eq(Role::getId, id).set(Role::getDataScope, scope.getCode()).update();
        if (isSuccess) {
            // 无论是否自定义范围都触发一次授权保存，非自定义时会清空历史部门授权
            roleDeptService.authorizeDept(body);
        }
        return isSuccess;
    }
}
