package com.tickmate.platform.biz.system.service;


import com.tickmate.common.security.model.AuthInfo;
import com.tickmate.common.security.model.AuthPerm;

import java.util.List;

/**
 * 认证服务接口
 * <p>
 * 定义登录与获取用户权限的统一契约，具体认证方式（如密码、验证码）由不同实现类提供，
 * 控制器按授权类型选择对应实现。
 *
 * @author hguanchao
 */
public interface IAuthService {

    /**
     * 登录
     *
     * @param tenantId 租户id
     * @param account  账号
     * @param password 密码
     * @return {@link AuthInfo} 认证信息
     */
    AuthInfo login(String tenantId, String account, String password);

    /**
     * 获取用户权限
     *
     * @return List
     */
    List<AuthPerm> permissions();
}
