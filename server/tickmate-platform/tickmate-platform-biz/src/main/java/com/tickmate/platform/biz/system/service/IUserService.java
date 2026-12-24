package com.tickmate.platform.biz.system.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.tickmate.common.jdbc.base.IService;
import com.tickmate.platform.api.system.dto.RoleAuthorize;
import com.tickmate.platform.api.system.dto.UserDTO;
import com.tickmate.platform.api.system.dto.query.UserQuery;
import com.tickmate.platform.api.system.entity.User;
import com.tickmate.platform.api.system.vo.UserVO;

import java.util.List;

/**
 * 用户管理服务接口
 * <p>
 * 提供用户认证查询、分页/详情查询、保存、密码重置与修改、删除以及用户角色授权能力。
 *
 * @author hguanchao
 */
public interface IUserService extends IService<User> {

    /**
     * 根据租户编码和用户账号获取用户信息
     *
     * @param tenantId 租户编码
     * @param account  用户账号
     * @return {@link User} 用户信息
     */
    User auth(String tenantId, String account);

    /**
     * 用户管理-分页列表
     *
     * @param body 查询条件
     * @return IPage<UserVO> 分页列表
     */
    IPage<UserVO> pageList(UserQuery body);

    /**
     * 用户管理-详情信息
     *
     * @param id 用户id
     * @return UserVO 详情信息
     */
    UserVO detail(Long id);

    /**
     * 用户管理-编辑信息
     *
     * @param body 表单数据
     * @return true 成功 || false 失败
     */
    boolean save(UserDTO body);

    /**
     * 用户管理-重置密码
     *
     * @param id 用户id
     * @return 是否成功
     */
    boolean resetPassword(Long id);

    /**
     * 个人中心-修改密码
     *
     * @param oldPassword 当前密码
     * @param newPassword 新密码
     * @return 是否成功
     */
    boolean changePassword(String oldPassword, String newPassword);

    /**
     * 用户管理-删除信息
     *
     * @param ids 用户id(支持批量)
     * @return true 成功 || false 失败
     */
    boolean deleted(List<Long> ids);

    /**
     * 用户管理-用户授权角色
     *
     * @param body 表单数据
     * @return true 成功 || false 失败
     */
    boolean authorizeRole(RoleAuthorize<Long, Long> body);
}
