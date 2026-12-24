package com.tickmate.platform.biz.system.service.impl;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.tickmate.common.core.constant.IntConst;
import com.tickmate.common.core.constant.StrConst;
import com.tickmate.common.core.constant.SysConst;
import com.tickmate.common.core.enums.GenderEnum;
import com.tickmate.common.core.exception.AuthException;
import com.tickmate.common.core.exception.ServiceException;
import com.tickmate.common.core.http.HttpStatus;
import com.tickmate.common.core.utils.BeanUtil;
import com.tickmate.common.core.utils.CollUtil;
import com.tickmate.common.core.utils.CryptoUtil;
import com.tickmate.common.core.utils.ObjUtil;
import com.tickmate.common.core.utils.StrUtil;
import com.tickmate.common.jdbc.base.ServiceImpl;
import com.tickmate.common.jdbc.provider.Page;
import com.tickmate.common.security.utils.AuthUtil;
import com.tickmate.platform.api.system.dto.RoleAuthorize;
import com.tickmate.platform.api.system.dto.UserDTO;
import com.tickmate.platform.api.system.dto.query.UserQuery;
import com.tickmate.platform.api.system.entity.User;
import com.tickmate.platform.api.system.entity.UserRole;
import com.tickmate.platform.api.system.enums.EnableStatusEnum;
import com.tickmate.platform.api.system.vo.UserVO;
import com.tickmate.platform.biz.system.mapper.UserMapper;
import com.tickmate.platform.biz.system.service.IConfigService;
import com.tickmate.platform.biz.system.service.IUserRoleService;
import com.tickmate.platform.biz.system.service.IUserService;
import com.tickmate.platform.biz.system.wrapper.UserWrapper;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 用户管理服务实现
 *
 * <p>通俗说明：负责后台“用户管理”页面的全部业务：按账号查用户（登录用）、分页查询用户列表、
 * 查看用户详情、新增/修改用户、重置密码、修改密码、删除用户以及给用户分配角色。
 * 密码统一用 BCrypt 加密后存储；当用户被改密、禁用或删除时，会注销该用户之前签发的所有登录令牌，
 * 让旧登录立即失效。</p>
 *
 * <p>在系统里的角色：上游是 UserController 与认证服务；下游依赖 UserMapper 操作 sys_user 表，
 * 依赖 UserRoleService 维护用户与角色的关联，依赖 ConfigService 读取初始密码等系统配置。</p>
 *
 * @author hguanchao
 */
@Service
public class UserServiceImpl extends ServiceImpl<UserMapper, User> implements IUserService {
    @Autowired
    private IUserRoleService userRoleService;
    @Autowired
    private IConfigService configService;

    /**
     * 根据租户编码和账号查询用户，用于登录认证
     *
     * @param tenantId 租户编码
     * @param account  用户账号
     * @return 用户信息，不存在时返回 null
     */
    @Override
    public User auth(String tenantId, String account) {
        return baseMapper.selectByTenantIdAndUsername(tenantId, account);
    }

    /**
     * 分页查询用户列表，并回填每个用户的角色id串
     *
     * @param body 分页及筛选查询条件
     * @return 用户分页数据
     */
    @Override
    public IPage<UserVO> pageList(UserQuery body) {
        UserWrapper wrapper = UserWrapper.build();
        IPage<UserVO> pages = wrapper.pageVo(page(Page.create(body), wrapper.lambda(body)));
        if (CollUtil.isNotEmpty(pages.getRecords())) {
            List<Long> userIds = pages.getRecords().stream().map(UserVO::getId).collect(Collectors.toList());
            // 批量查出这些用户的角色关联并按用户分组，避免逐条查询
            Map<Long, List<Long>> userRoleMap = userRoleService.list(Wrappers.<UserRole>lambdaQuery().in(UserRole::getUserId, userIds))
                .stream().collect(Collectors.groupingBy(UserRole::getUserId, Collectors.mapping(UserRole::getRoleId, Collectors.toList())));
            for (UserVO record : pages.getRecords()) {
                List<Long> roleIds = userRoleMap.get(record.getId());
                if (CollUtil.isNotEmpty(roleIds)) {
                    record.setRoleId(StrUtil.join(roleIds));
                }
            }
        }
        return pages;
    }

    /**
     * 查询用户详情，并回填其已授权的角色id串
     *
     * @param id 用户id
     * @return 用户详情信息
     */
    @Override
    public UserVO detail(Long id) {
        User user = getById(id);
        if (ObjUtil.isEmpty(user)) {
            throw new ServiceException("用户不存在");
        }
        UserVO vo = BeanUtil.copy(user, UserVO.class);
        List<Long> roleIds = userRoleService.list(
            Wrappers.<UserRole>lambdaQuery().eq(UserRole::getUserId, id), UserRole::getRoleId
        );
        vo.setRoleId(StrUtil.join(roleIds, StrConst.COMMA));
        return vo;
    }

    /**
     * 保存用户（新增或修改），校验同租户账号唯一，处理默认头像与密码加密、角色授权，
     * 并在改密或禁用时注销用户旧令牌
     *
     * @param body 用户表单数据
     * @return 是否保存成功
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    @CacheEvict(cacheNames = "user:permissions", allEntries = true)
    public boolean save(UserDTO body) {
        User user = BeanUtil.copy(body, User.class);
        user.setTenantId(AuthUtil.getTenantId());
        // 同一租户下账号不能重复，修改时排除自身
        long count = count(Wrappers.<User>lambdaQuery().eq(User::getAccount, user.getAccount())
                           .eq(User::getTenantId, user.getTenantId())
                           .ne(ObjUtil.isNotEmpty(user.getId()), User::getId, user.getId()));
        if (count > IntConst.ZERO) {
            throw new ServiceException("账号[" + user.getAccount() + "]已存在");
        }
        if (ObjUtil.isEmpty(user.getId())) {
            // 新增用户：按性别生成默认头像，并使用配置的默认密码（未配置则用系统兜底密码）加密后入库
            user.setAvatar(GenderEnum.getAvatar(user.getGender()));
            String defaultPassword = configService.getValue(SysConst.CONFIG_DEFAULT_PASSWORD);
            if (StrUtil.isBlank(defaultPassword)) {
                defaultPassword = SysConst.DEFAULT_PASSWORD;
            }
            user.setPassword(CryptoUtil.bcryptEncode(defaultPassword));
        } else if (StrUtil.isNotBlank(body.getPassword())) {
            // 修改用户且传入了新密码：加密后覆盖旧密码
            user.setPassword(CryptoUtil.bcryptEncode(body.getPassword()));
        } else {
            // 未传新密码时置空，避免把空值写入数据库覆盖原密码
            user.setPassword(null);
        }
        boolean isSuccess = saveOrUpdate(user);
        if (isSuccess) {
            String roleId = body.getRoleId();
            if (StrUtil.isNotBlank(roleId)) {
                // 构造参数依次为授予的角色id集合与被授权的用户id，按表单中的角色id串重新授权
                RoleAuthorize<Long, Long> roleAuthorize = new RoleAuthorize<>(
                    CollUtil.toLongList(roleId), CollUtil.asList(user.getId())
                );
                userRoleService.authorizeRole(roleAuthorize);
            }
            
            // 改密或禁用后注销旧令牌，防止账号凭既有会话继续访问
            boolean revokeRequired = StrUtil.isNotBlank(body.getPassword())
                || EnableStatusEnum.DISABLED.is(user.getStatus());
            if (!ObjUtil.isEmpty(body.getId()) && revokeRequired) {
                AuthUtil.revokeAll(user.getId());
            }
        }
        return isSuccess;
    }

    /**
     * 重置指定用户的密码为系统默认密码，仅超管可执行，并注销其旧令牌
     *
     * @param id 用户id
     * @return 是否重置成功
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean resetPassword(Long id) {
        // 重置密码等同于接管账号，仅超管可执行
        if (!AuthUtil.isSuper()) {
            throw new AuthException(HttpStatus.FORBIDDEN);
        }
        if (ObjUtil.isEmpty(getById(id))) {
            throw new ServiceException("用户不存在");
        }
        String defaultPassword = configService.getValue(SysConst.CONFIG_DEFAULT_PASSWORD);
        if (StrUtil.isBlank(defaultPassword)) {
            defaultPassword = SysConst.DEFAULT_PASSWORD;
        }
        String password = CryptoUtil.bcryptEncode(defaultPassword);
        boolean isSuccess = update(Wrappers.<User>lambdaUpdate().set(User::getPassword, password).eq(User::getId, id));
        if (isSuccess) {
            // 重置密码等同于接管账号，注销旧令牌使旧会话失效
            AuthUtil.revokeAll(id);
        }
        return isSuccess;
    }

    /**
     * 当前登录用户修改自己的密码，校验旧密码后加密保存新密码，并注销旧令牌要求重新登录
     *
     * @param oldPassword 当前密码
     * @param newPassword 新密码
     * @return 是否修改成功
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean changePassword(String oldPassword, String newPassword) {
        Long userId = AuthUtil.getUserId();
        User user = getById(userId);
        if (ObjUtil.isEmpty(user)) {
            throw new ServiceException("用户不存在");
        }
        // 用 BCrypt 比对当前密码，防止未验证身份就改密
        if (!CryptoUtil.bcryptMatches(oldPassword, user.getPassword())) {
            throw new ServiceException("当前密码不正确");
        }
        if (ObjUtil.equals(oldPassword, newPassword)) {
            throw new ServiceException("新密码不能与当前密码相同");
        }
        String encoded = CryptoUtil.bcryptEncode(newPassword);
        boolean isSuccess = update(Wrappers.<User>lambdaUpdate()
                                   .set(User::getPassword, encoded).eq(User::getId, userId));
        if (isSuccess) {
            // 改密后注销旧令牌，要求重新登录
            AuthUtil.revokeAll(userId);
        }
        return isSuccess;
    }

    /**
     * 批量删除用户，并注销被删除用户的令牌、清理其角色关联
     *
     * @param ids 待删除的用户id集合
     * @return 是否删除成功
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    @CacheEvict(cacheNames = "user:permissions", allEntries = true)
    public boolean deleted(List<Long> ids) {
        if (CollUtil.isEmpty(ids)) {
            throw new ServiceException("请选择要删除的用户");
        }
        boolean isSuccess = removeByIds(ids);
        if (isSuccess) {
            // 删除后注销令牌，防止被删账号凭旧会话访问系统
            ids.forEach(AuthUtil::revokeAll);
            userRoleService.remove(Wrappers.<UserRole>lambdaQuery().in(UserRole::getUserId, ids));
        }
        return isSuccess;
    }

    /**
     * 给用户授权角色，实际委托给用户角色服务处理
     *
     * @param body 授权参数体，包含用户id集合与角色id集合
     * @return 是否授权成功
     */
    @Override
    public boolean authorizeRole(RoleAuthorize<Long, Long> body) {
        return userRoleService.authorizeRole(body);
    }
}
