package com.tickmate.platform.biz.system.service;

import jakarta.servlet.http.HttpServletRequest;
import java.util.Map;

/**
 * 验证码服务接口
 * <p>
 * 定义图形验证码生成方法，供登录页面获取验证码，并在验证码登录时校验。
 *
 * @author hguanchao
 */
public interface ICaptchaAuthService {

    /**
     * 认证管理-获取图形验证码
     *
     * @param request 请求体
     * @return Map 验证码base64
     */
    Map<String, String> graphicsCaptcha(HttpServletRequest request);
}
