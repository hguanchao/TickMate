package com.tickmate.common.security.utils;

import com.tickmate.common.cache.utils.CacheUtil;
import com.tickmate.common.cache.utils.RedisUtil;
import com.tickmate.common.core.constant.IntConst;
import com.tickmate.common.core.constant.SysConst;
import com.tickmate.common.core.exception.AuthException;
import com.tickmate.common.core.utils.BeanUtil;
import com.tickmate.common.core.utils.CryptoUtil;
import com.tickmate.common.core.utils.CollUtil;
import com.tickmate.common.core.utils.ObjUtil;
import com.tickmate.common.core.utils.StrUtil;
import com.tickmate.common.security.config.props.SecurityProperties;
import com.tickmate.common.security.context.UserContext;
import com.tickmate.common.security.model.AuthInfo;
import com.tickmate.common.security.model.AuthPerm;
import com.tickmate.common.security.model.AuthUser;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Component;
import org.springframework.util.Assert;
import org.springframework.web.context.request.RequestAttributes;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

/**
 * 认证工具类
 *
 * @author hguanchao
 */
@Slf4j
@Component
public class AuthUtil {
    /** 安全配置：令牌头名称、令牌前缀、密钥与有效期等 */
    private static SecurityProperties properties;
    /** Redis 模板，用于维护用户会话索引集合 */
    private static RedisTemplate<String, Object> redisTemplate;

    /** 令牌剩余有效期低于该值（秒）时触发自动续签 */
    private static final Long RENEW_THRESHOLD = 10 * 60L;
    /** 登录令牌缓存键前缀：令牌 -> AuthUser */
    private static final String LOGIN_TOKEN_CACHE_KEY = SysConst.PLATFORM_CACHE_PREFIX + "login:token:";
    /** 用户会话索引键前缀：用户id -> 该用户签发的所有令牌集合 */
    private static final String LOGIN_SESSION_CACHE_KEY = SysConst.PLATFORM_CACHE_PREFIX + "login:session:";
    /** 请求属性中缓存当前登录用户的键名 */
    private static final String AUTH_USER_ATTRIBUTE = AuthUtil.class.getName() + ".AUTH_USER";
    /** 用户权限在 Spring Cache 中的缓存名称 */
    private static final String PERMISSION_CACHE_NAME = "user:permissions";

    /**
     * 构造认证工具，仅在首次赋值静态依赖，避免多容器场景相互覆盖
     *
     * @param properties    安全配置
     * @param redisTemplate Redis 模板
     */
    public AuthUtil(SecurityProperties properties, RedisTemplate<String, Object> redisTemplate) {
        if (AuthUtil.properties == null) {
            AuthUtil.properties = properties;
        }
        if (AuthUtil.redisTemplate == null) {
            AuthUtil.redisTemplate = redisTemplate;
        }
    }

    /**
     * 登录：生成加密令牌并写入 Redis，同时把令牌加入用户会话索引
     *
     * @param authUser 登录成功的用户信息
     * @return 返回给前端的认证信息（含访问令牌与请求头说明）
     */
    public static AuthInfo login(AuthUser authUser) {
        AuthInfo authInfo = BeanUtil.copy(authUser, AuthInfo.class);
        authInfo.setUserId(authUser.getId());
        authInfo.setTokenHeader(properties.getTokenHeader());
        authInfo.setTokenPrefix(properties.getTokenPrefix());
        // 令牌明文由账号 + UUID 组成，加密后返回前端；Redis 使用明文令牌作为缓存键后缀
        String token = authUser.getAccount() + ":" + UUID.randomUUID();
        authInfo.setAccessToken(CryptoUtil.aesEncode(token, properties.getSecretKey()));
        String key = LOGIN_TOKEN_CACHE_KEY + token;
        boolean isSuccess = RedisUtil.set(key, authUser, properties.getTokenTimeout());
        if (!isSuccess) {
            throw new AuthException("登录失败");
        }
        bindSession(authUser.getId(), token);
        return authInfo;
    }

    /**
     * 判断当前请求是否已登录（从请求上下文获取请求对象）
     *
     * @return 是否已登录
     */
    public static boolean isLogin() {
        return isLogin(getRequest());
    }

    /**
     * 判断请求是否携带有效登录令牌：有效时把用户信息挂到请求属性并处理续签
     *
     * @param request 请求，可为 null
     * @return 是否已登录
     */
    public static boolean isLogin(HttpServletRequest request) {
        if (request == null) {
            return false;
        }
        String token = parseToken(request);
        if (StrUtil.isBlank(token)) {
            return false;
        }
        AuthUser authUser = RedisUtil.get(LOGIN_TOKEN_CACHE_KEY + token);
        if (authUser == null || IntConst.ZERO.equals(authUser.getStatus())) {
            return false;
        }
        request.setAttribute(AUTH_USER_ATTRIBUTE, authUser);
        if (!properties.isAutoRenew()) {
            return true;
        }
        // 续签token
        return renewToken(token, authUser);
    }

    /**
     * 退出登录：删除令牌缓存并同步从用户会话索引中移除
     *
     * @param request 请求，可为 null
     * @return 是否注销成功（无令牌时视为成功）
     */
    public static boolean logout(HttpServletRequest request) {
        if (request == null) {
            return false;
        }
        String token = parseToken(request);
        if (StrUtil.isBlank(token)) {
            return true;
        }
        String key = LOGIN_TOKEN_CACHE_KEY + token;
        AuthUser authUser = RedisUtil.get(key);
        boolean isDeleted = Boolean.TRUE.equals(RedisUtil.del(key));
        if (isDeleted && authUser != null) {
            unbindSession(authUser.getId(), token);
        }
        return isDeleted;
    }

    /**
     * 解析Token
     *
     * @param token 令牌字符串
     * @return String 解析后的Token
     */
    public static String parseToken(String token) {
        if (StrUtil.isBlank(token)) {
            return null;
        }
        String tokenPrefix = properties.getTokenPrefix();
        if (StrUtil.startWithIgnoreCase(token, tokenPrefix)) {
            token = token.substring(tokenPrefix.length());
        }
        return CryptoUtil.aesDecode(token.trim(), properties.getSecretKey());
    }

    /**
     * 解析Token
     *
     * @param request 请求体
     * @return String 解析后的Token
     */
    public static String parseToken(HttpServletRequest request) {
        return request == null ? null : parseToken(request.getHeader(properties.getTokenHeader()));
    }

    /**
     * 续签Token
     *
     * @param token Token
     * @return boolean 是否续签成功
     */
    private static boolean renewToken(String token, AuthUser authUser) {
        String key = LOGIN_TOKEN_CACHE_KEY + token;
        Long expiration = RedisUtil.getExpire(key);
        if (expiration == null || expiration <= 0) {
            return false;
        }
        if (expiration >= RENEW_THRESHOLD) {
            // 剩余有效期充足，无需续签
            return true;
        }
        // 临近过期，延长令牌缓存有效期并刷新会话索引的过期时间
        boolean isRenewed = Boolean.TRUE.equals(RedisUtil.expire(key, properties.getRefreshTimeout()));
        if (isRenewed && authUser != null) {
            bindSession(authUser.getId(), token);
        }
        return isRenewed;
    }

    /**
     * 获取用户信息
     *
     * @return AuthUser
     */
    public static AuthUser getUser() {
        AuthUser contextUser = UserContext.get();
        if (contextUser != null) {
            return contextUser;
        }
        RequestAttributes attributes = RequestContextHolder.getRequestAttributes();
        if (!(attributes instanceof ServletRequestAttributes)) {
            return null;
        }
        return getUser(((ServletRequestAttributes) attributes).getRequest());
    }

    /**
     * 获取用户信息
     *
     * @return AuthUser
     */
    public static AuthUser getUser(HttpServletRequest request) {
        if (request == null) {
            return null;
        }
        Object cached = request.getAttribute(AUTH_USER_ATTRIBUTE);
        if (cached instanceof AuthUser authUser) {
            return authUser;
        }
        String token = parseToken(request);
        if (StrUtil.isBlank(token)) {
            return null;
        }
        return RedisUtil.get(LOGIN_TOKEN_CACHE_KEY + token);
    }

    /**
     * 撤销指定用户已签发的全部会话
     *
     * @param userId 用户id
     */
    public static void revokeAll(Long userId) {
        if (userId == null) {
            return;
        }
        // 会话索引里记录了该用户签发过的所有令牌，逐个删除令牌缓存即可让全部会话失效
        Set<Object> sessions = redisTemplate.opsForSet().members(LOGIN_SESSION_CACHE_KEY + userId);
        if (CollUtil.isNotEmpty(sessions)) {
            String[] keys = sessions.stream()
                    .map(item -> LOGIN_TOKEN_CACHE_KEY + StrUtil.toStr(item)).toArray(String[]::new);
            if (!Boolean.TRUE.equals(RedisUtil.del(keys))) {
                return;
            }
        }
        redisTemplate.delete(LOGIN_SESSION_CACHE_KEY + userId);
    }

    /**
     * 记录“用户 -> 已签发令牌”的会话索引，便于后续按用户批量注销全部登录会话
     *
     * @param userId 用户 id
     * @param token  登录令牌
     */
    private static void bindSession(Long userId, String token) {
        if (userId == null || token == null) {
            return;
        }
        try {
            String key = LOGIN_SESSION_CACHE_KEY + userId;
            redisTemplate.opsForSet().add(key, token);
            redisTemplate.expire(key, properties.getRefreshTimeout(), TimeUnit.SECONDS);
        } catch (Exception e) {
            log.error("Failed to bind session index, userId={}", userId, e);
        }
    }

    /**
     * 从用户会话索引中移除某个令牌（退出登录或令牌失效时调用）
     *
     * @param userId 用户 id
     * @param token  登录令牌
     */
    private static void unbindSession(Long userId, String token) {
        if (userId == null || token == null) {
            return;
        }
        try {
            redisTemplate.opsForSet().remove(LOGIN_SESSION_CACHE_KEY + userId, token);
        } catch (Exception e) {
            log.error("Failed to unbind session index, userId={}", userId, e);
        }
    }

    /**
     * 获取用户id
     *
     * @return Long 用户id
     */
    public static Long getUserId() {
        AuthUser authUser = getUser();
        return authUser == null ? null : authUser.getId();
    }

    /**
     * 根据当前用户id从缓存获取权限列表
     *
     * @return List<AuthPerm> 权限列表
     */
    public static List<AuthPerm> getPermissions() {
        Long userId = getUserId();
        if (userId == null) {
            return Collections.emptyList();
        }
        Object value = CacheUtil.get(PERMISSION_CACHE_NAME, "", userId);
        if (!(value instanceof Collection)) {
            return Collections.emptyList();
        }
        List<AuthPerm> permissions = new ArrayList<>();
        for (Object item : (Collection<?>) value) {
            if (item instanceof AuthPerm) {
                permissions.add((AuthPerm) item);
            } else if (item != null) {
                // 缓存元素经过 JSON 反序列化后可能变成 Map 等类型，统一转回 AuthPerm
                permissions.add(BeanUtil.copy(item, AuthPerm.class));
            }
        }
        return permissions;
    }

    /**
     * 获取租户id
     *
     * @return String 租户id
     */
    public static String getTenantId() {
        AuthUser authUser = getUser();
        return authUser == null ? null : authUser.getTenantId();
    }

    /**
     * 获取用户账号
     *
     * @return String 用户账号
     */
    public static String getAccount() {
        AuthUser authUser = getUser();
        return authUser == null ? null : authUser.getAccount();
    }

    /**
     * 判断用户是否为超级管理员
     *
     * @return 用户是否为超级管理员
     */
    public static boolean isSuper() {
        AuthUser authUser = getUser();
        return authUser != null && ObjUtil.equals(IntConst.ONE, authUser.getIsSuper());
    }

    /**
     * 获取 HttpServletRequest
     *
     * @return {HttpServletRequest}
     */
    public static HttpServletRequest getRequest() {
        RequestAttributes requestAttributes = RequestContextHolder.getRequestAttributes();
        Assert.notNull(requestAttributes, "The RequestAttributes is null");
        HttpServletRequest request = ((ServletRequestAttributes) requestAttributes).getRequest();
        Assert.notNull(request, "The HttpServletRequest is null");
        return request;
    }
}
