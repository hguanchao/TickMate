package com.tickmate.platform.biz.system.service.impl;

import com.tickmate.platform.biz.system.provider.AuthProvider;
import com.tickmate.platform.biz.system.service.IAuthService;
import com.tickmate.common.core.constant.IntConst;
import com.tickmate.common.core.constant.SysConst;
import com.tickmate.common.core.exception.AuthException;
import com.tickmate.common.core.utils.StrUtil;
import com.tickmate.common.security.model.AuthInfo;
import com.tickmate.common.security.model.AuthPerm;
import com.tickmate.common.security.model.AuthUser;
import com.tickmate.common.security.utils.AuthUtil;
import com.tickmate.common.web.utils.WebUtil;
import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

/**
 * 密码认证服务：校验账号密码并签发登录令牌
 *
 * <p>通俗说明：用户输入账号和密码后，这里通过内部认证服务 AuthProvider 去数据库核对账号密码；
 * 核对失败统一提示“账号或密码错误”（不暴露账号是否存在），账号被禁用时提示“已被禁用”；
 * 核对成功后由 AuthUtil 生成登录令牌并写入 Redis 会话，同时记录该用户的会话索引用于批量注销。</p>
 *
 * <p>在系统里的角色：AuthController 在 grantType=password 时调用它；它依赖 AuthProvider 查用户，
 * 依赖 AuthUtil 完成令牌签发。</p>
 *
 * @author hguanchao
 */
@Service("password")
public class PasswordAuthServiceImpl implements IAuthService {
    @Autowired
    private AuthProvider authProvider;

    /**
     * 账号密码登录：校验账号密码与禁用状态后签发登录令牌
     *
     * @param tenantId 租户id，为空时取请求头中的租户标识
     * @param account  登录账号
     * @param password 登录密码
     * @return 登录成功后的认证信息
     */
    @Override
    public AuthInfo login(String tenantId, String account, String password) {
        if (StrUtil.isBlank(tenantId)) {
            // 未显式传租户id时，从请求头读取当前租户
            tenantId = WebUtil.getRequest().getHeader(SysConst.TENANT_ID);
        }
        // 账号不存在或密码不匹配时统一按“账号或密码错误”提示，避免暴露账号是否存在
        AuthUser authUser = authProvider.userAuth(tenantId, account, password);
        if (authUser == null) {
            throw new AuthException("账号或密码错误");
        }
        if (IntConst.ZERO.equals(authUser.getStatus())) {
            throw new AuthException("当前用户已被禁用");
        }
        return AuthUtil.login(authUser);
    }

    /**
     * 获取当前登录用户的权限菜单
     *
     * @return 权限菜单列表
     */
    @Override
    public List<AuthPerm> permissions() {
        return authProvider.userPermissions(AuthUtil.getUserId());
    }
}
