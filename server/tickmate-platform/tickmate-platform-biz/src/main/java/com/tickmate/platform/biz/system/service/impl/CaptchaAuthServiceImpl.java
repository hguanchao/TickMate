package com.tickmate.platform.biz.system.service.impl;

import com.tickmate.platform.biz.system.service.IAuthService;
import com.tickmate.platform.biz.system.service.ICaptchaAuthService;
import com.tickmate.common.cache.utils.RedisUtil;
import com.tickmate.common.core.constant.IntConst;
import com.tickmate.common.core.constant.SysConst;
import com.tickmate.common.core.exception.ServiceException;
import com.tickmate.common.core.utils.CollUtil;
import com.tickmate.common.core.utils.ObjUtil;
import com.tickmate.common.core.utils.StrUtil;
import com.tickmate.common.security.model.AuthInfo;
import com.tickmate.common.security.model.AuthPerm;
import com.tickmate.common.web.utils.WebUtil;
import com.wf.captcha.SpecCaptcha;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import jakarta.servlet.http.HttpServletRequest;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

/**
 * 图形验证码认证服务：先校验验证码，再复用密码认证完成登录
 *
 * <p>通俗说明：为了防止机器人暴力尝试密码，登录前要求先输入图片上的验证码。验证码按客户端 IP
 * 缓存在 Redis 中，有效期 3 分钟；校验通过后把登录交给密码认证服务处理，登录成功后验证码立即作废，
 * 防止同一个验证码被重复使用。</p>
 *
 * <p>在系统里的角色：AuthController 在 grantType=captcha 时调用它；同时提供生成验证码图片的接口，
 * 依赖 RedisUtil 存验证码、依赖 PasswordAuthServiceImpl 完成真正的账号密码校验。</p>
 *
 * @author hguanchao
 */
@Slf4j
@Service("captcha")
public class CaptchaAuthServiceImpl implements IAuthService, ICaptchaAuthService {
    @Autowired
    private PasswordAuthServiceImpl passwordAuthService;

    /** 存放图形验证码的请求头名称 */
    public static final String CAPTCHA_CODE = "Captcha-Code";
    /** 图形验证码在 Redis 中的缓存键前缀，后接客户端 IP */
    public static final String GRAPHICS_CAPTCHA_CACHE_KEY = SysConst.PLATFORM_CACHE_PREFIX + "graphicsCaptcha:";

    /**
     * 验证码登录：先校验请求头中的图形验证码，再交由密码认证完成登录
     *
     * @param tenantId 租户id
     * @param account  登录账号
     * @param password 登录密码
     * @return 登录成功后的认证信息
     */
    @Override
    public AuthInfo login(String tenantId, String account, String password) {
        HttpServletRequest request = WebUtil.getRequest();
        String code = request.getHeader(CAPTCHA_CODE);
        // 验证码按客户端 IP 缓存，校验时同样按 IP 取回比对
        String key = GRAPHICS_CAPTCHA_CACHE_KEY + WebUtil.getIp(request);
        if (StrUtil.isBlank(code) || !ObjUtil.equals(code, RedisUtil.get(key))) {
            throw new ServiceException("验证码不正确或已过期");
        }
        AuthInfo authInfo = passwordAuthService.login(tenantId, account, password);
        if (authInfo != null) {
            // 登录成功后验证码一次性失效，防止被重复使用
            RedisUtil.del(key);
        }
        return authInfo;
    }

    /**
     * 获取当前登录用户的权限菜单
     *
     * @return 权限菜单列表
     */
    @Override
    public List<AuthPerm> permissions() {
        return passwordAuthService.permissions();
    }

    /**
     * 生成图形验证码并缓存到 Redis（有效期 3 分钟）
     *
     * @param request 当前 HTTP 请求，用于按客户端 IP 缓存验证码
     * @return 包含验证码图片 base64 的键值映射
     */
    @Override
    public Map<String, String> graphicsCaptcha(HttpServletRequest request) {
        try {
            SpecCaptcha specCaptcha = new SpecCaptcha(130, 48, 4);
            // 统一转小写存储，校验时忽略大小写差异
            String captchaCode = specCaptcha.text().toLowerCase();
            String key = GRAPHICS_CAPTCHA_CACHE_KEY + WebUtil.getIp(request);
            RedisUtil.set(key, captchaCode, IntConst.THREE, TimeUnit.MINUTES);
            return CollUtil.asMap("captcha", specCaptcha.toBase64());
        } catch (Exception e) {
            log.error("===> 获取验证码失败，失败原因：{}", e.getMessage(), e);
            throw new ServiceException("获取验证码失败");
        }
    }
}
