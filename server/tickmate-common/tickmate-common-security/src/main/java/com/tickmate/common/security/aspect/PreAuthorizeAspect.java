package com.tickmate.common.security.aspect;

import com.tickmate.common.core.constant.IntConst;
import com.tickmate.common.core.exception.AuthException;
import com.tickmate.common.core.http.HttpStatus;
import com.tickmate.common.security.provider.PermissionProvider;
import com.tickmate.common.security.annotation.PreAuthorize;
import com.tickmate.common.security.model.AuthPerm;
import com.tickmate.common.security.model.AuthUser;
import com.tickmate.common.security.utils.AuthUtil;
import com.tickmate.common.security.utils.PermUtil;
import java.lang.reflect.Method;
import java.util.List;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.reflect.MethodSignature;
import org.springframework.aop.support.AopUtils;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.core.annotation.AnnotatedElementUtils;

/**
 * 接口权限校验切面
 *
 * <p>鉴权只对显式声明生效，不做默认拒绝：方法级注解优先于类级，两级都没有时直接放行。
 * 超级管理员最先短路，避免菜单漏配权限导致管理员被自己的注解拦在门外。
 *
 * @author hguanchao
 */
@Aspect
public class PreAuthorizeAspect {
    private final ObjectProvider<PermissionProvider> permissionProvider;

    /**
     * 构造权限校验切面
     *
     * @param permissionProvider 权限加载扩展点提供者，未注册实现时回退到会话缓存
     */
    public PreAuthorizeAspect(ObjectProvider<PermissionProvider> permissionProvider) {
        this.permissionProvider = permissionProvider;
    }

    /**
     * 校验调用方是否持有方法或所在类声明的权限
     *
     * @param point 连接点
     * @return 原方法的返回值
     * @throws Throwable 原方法抛出的异常
     */
    @Around("@annotation(com.tickmate.common.security.annotation.PreAuthorize)"
            + " || @within(com.tickmate.common.security.annotation.PreAuthorize)")
    public Object around(ProceedingJoinPoint point) throws Throwable {
        PreAuthorize annotation = resolve(point);
        if (annotation == null) {
            return point.proceed();
        }
        AuthUser user = AuthUtil.getUser();
        if (user == null) {
            // 命中注解却取不到会话，说明接口落在免登录名单里，按未登录拒绝而不是按无权限拒绝
            throw new AuthException(HttpStatus.UN_AUTHORIZED, "请先登录");
        }
        if (!IntConst.ONE.equals(user.getIsSuper())
            && !matches(permissions(user), annotation.value())) {
            throw new AuthException(HttpStatus.FORBIDDEN, "无操作权限");
        }
        return point.proceed();
    }

    /**
     * 解析生效的权限注解
     *
     * @param point 连接点
     * @return 权限注解，两级都不存在时返回 null
     */
    private PreAuthorize resolve(ProceedingJoinPoint point) {
        Object target = point.getTarget();
        if (target == null) {
            return null;
        }
        MethodSignature signature = (MethodSignature) point.getSignature();
        Class<?> targetClass = target.getClass();
        Method method = AopUtils.getMostSpecificMethod(signature.getMethod(), targetClass);
        PreAuthorize onMethod = AnnotatedElementUtils.findMergedAnnotation(method, PreAuthorize.class);
        return onMethod != null ? onMethod : AnnotatedElementUtils.findMergedAnnotation(targetClass, PreAuthorize.class);
    }

    /**
     * 获取当前用户权限，优先使用带缓存的权限加载实现
     *
     * @param user 当前用户
     * @return 权限列表
     */
    private List<AuthPerm> permissions(AuthUser user) {
        PermissionProvider provider = permissionProvider.getIfAvailable();
        if (provider != null) {
            return provider.userPermissions(user.getId());
        }
        return AuthUtil.getPermissions();
    }

    /**
     * 判断持有的权限中是否存在满足所需标识的一项
     *
     * @param permissions 用户持有的权限
     * @param required    所需的权限标识数组
     * @return 是否满足
     */
    private boolean matches(List<AuthPerm> permissions, String[] required) {
        return PermUtil.matches(permissions, required);
    }
}
