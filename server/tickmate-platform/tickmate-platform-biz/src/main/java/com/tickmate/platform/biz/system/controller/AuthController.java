package com.tickmate.platform.biz.system.controller;

import com.tickmate.platform.biz.system.service.IAuthService;
import com.tickmate.platform.biz.system.service.ICaptchaAuthService;
import com.tickmate.common.cache.annotation.RateLimit;
import com.tickmate.common.core.exception.AuthException;
import com.tickmate.common.core.http.R;
import com.tickmate.common.security.model.AuthInfo;
import com.tickmate.common.security.model.AuthPerm;
import com.tickmate.common.security.utils.AuthUtil;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import jakarta.servlet.http.HttpServletRequest;
import java.util.List;
import java.util.Map;

/**
 * 认证服务接口控制器：登录、权限菜单查询、退出登录、图形验证码
 *
 * <p>通俗说明：这是前端登录页和主界面调用的入口。登录时根据 grantType 选择“账号密码”或“图形验证码”
 * 认证方式；登录成功后返回令牌和用户信息，后续请求都要带令牌；同时提供当前用户的权限菜单、
 * 退出登录、获取验证码图片等接口。</p>
 *
 * <p>在系统里的角色：上游是浏览器/管理后台，下游通过 {@code Map<String, IAuthService>} 分发到
 * PasswordAuthServiceImpl 或 CaptchaAuthServiceImpl；登录接口挂了 {@code @RateLimit} 限流。</p>
 *
 * @author hguanchao
 */
@Slf4j
@RestController
@Tag(name = "认证服务", description = "认证服务API接口控制器")
public class AuthController {
    private final ICaptchaAuthService captchaAuthService;
    private final Map<String, IAuthService> authServices;

    /**
     * 构造认证控制器
     *
     * @param captchaAuthService 图形验证码认证服务
     * @param authServices       按授权类型索引的认证服务集合，如 password、captcha
     */
    public AuthController(ICaptchaAuthService captchaAuthService, Map<String, IAuthService> authServices) {
        this.captchaAuthService = captchaAuthService;
        this.authServices = authServices;
    }

    @PostMapping("/login")
    @RateLimit(permits = 30, interval = 60)
    @Operation(summary = "认证服务-登录", description = "传入账号和密码")
    public R<AuthInfo> login(@RequestParam String grantType, @RequestParam String account,
                             @RequestParam String password, @RequestParam(required = false) String tenantId) {
        IAuthService authService = authServices.get(grantType);
        if (authService == null) {
            throw new AuthException("登录失败，授权类型不正确");
        }
        return R.data(authService.login(tenantId, account, password));
    }

    @GetMapping("/permissions")
    @Operation(summary = "认证服务-获取当前用户权限菜单")
    public R<List<AuthPerm>> permissions(@RequestParam String grantType) {
        IAuthService authService = authServices.get(grantType);
        if (authService == null) {
            return R.success();
        }
        return R.data(authService.permissions());
    }

    @PostMapping("/logout")
    @Operation(summary = "认证服务-退出登录")
    public R<String> logout(HttpServletRequest request) {
        boolean isSuccess = AuthUtil.logout(request);
        return isSuccess ? R.success("退出成功") : R.fail("退出失败");
    }

    @GetMapping("/captcha")
    @RateLimit(permits = 30, interval = 60)
    @Operation(summary = "认证服务-获取验证码")
    public R<Map<String, String>> captcha(HttpServletRequest request) {
        return R.data(captchaAuthService.graphicsCaptcha(request));
    }
}
