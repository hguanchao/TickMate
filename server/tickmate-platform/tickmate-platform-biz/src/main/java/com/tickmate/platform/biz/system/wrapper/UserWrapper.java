package com.tickmate.platform.biz.system.wrapper;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.tickmate.common.core.constant.IntConst;
import com.tickmate.common.core.utils.BeanUtil;
import com.tickmate.common.core.utils.CollUtil;
import com.tickmate.common.core.utils.ObjUtil;
import com.tickmate.common.core.utils.StrUtil;
import com.tickmate.common.jdbc.base.BaseEntityWrapper;
import com.tickmate.common.security.utils.AuthUtil;
import com.tickmate.platform.api.system.dto.query.UserQuery;
import com.tickmate.platform.api.system.entity.User;
import com.tickmate.platform.api.system.vo.UserVO;

/**
 * 用户实体与视图对象转换器
 * <p>
 * 负责 User 实体到 UserVO 的转换，并根据 UserQuery 构造查询条件。
 *
 * @author hguanchao
 */
public class UserWrapper extends BaseEntityWrapper<User, UserVO> {

    /**
     * 创建一个新的用户转换器实例
     *
     * @return 用户转换器
     */
    public static UserWrapper build() {
        return new UserWrapper();
    }

    /**
     * 将用户实体转换为视图对象
     *
     * @param entity 用户实体
     * @return 用户视图对象
     */
    @Override
    public UserVO vo(User entity) {
        return BeanUtil.copy(entity, UserVO.class);
    }

    /**
     * 根据查询条件构造用户查询包装器
     * <p>
     * 始终排除超级管理员账号与当前登录用户，避免在用户列表中被误操作。
     *
     * @param query 查询条件，支持按租户id、账号、昵称、状态、部门id筛选
     * @return 按超管标记、状态、创建时间倒序排列的查询条件
     */
    public LambdaQueryWrapper<User> lambda(UserQuery query) {
        LambdaQueryWrapper<User> queryWrapper = Wrappers.<User>lambdaQuery();
        String tenantId = query.getTenantId();
        queryWrapper.eq(StrUtil.isNotBlank(tenantId), User::getTenantId, tenantId);
        String account = query.getAccount();
        queryWrapper.like(StrUtil.isNotBlank(account), User::getAccount, account);
        String nickname = query.getNickname();
        queryWrapper.like(StrUtil.isNotBlank(nickname), User::getNickname, nickname);
        Integer status = query.getStatus();
        queryWrapper.eq(ObjUtil.isNotEmpty(status), User::getStatus, status);
        String deptId = query.getDeptId();
        queryWrapper.like(StrUtil.isNotBlank(deptId), User::getDeptId, deptId);
        // 仅查询普通用户并排除当前登录用户，防止列表中对超管或自己进行误操作
        queryWrapper.eq(User::getIsSuper, IntConst.ZERO);
        queryWrapper.ne(User::getId, AuthUtil.getUserId());
        queryWrapper.orderByDesc(CollUtil.asList(User::getIsSuper, User::getStatus, User::getCreateTime));
        return queryWrapper;
    }
}
