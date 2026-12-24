package com.tickmate.common.security.filter;

import com.tickmate.common.core.http.R;
import com.tickmate.common.core.utils.JsonUtil;
import com.tickmate.common.core.utils.StrUtil;
import com.tickmate.common.security.config.props.SecurityProperties;
import com.tickmate.common.security.utils.AuthUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Component;
import org.springframework.util.AntPathMatcher;

import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;

import static com.tickmate.common.core.http.HttpStatus.UN_AUTHORIZED;

/**
 * 鉴权认证
 *
 * <p>通俗说明：每个进入平台的 HTTP 请求都会先经过这个过滤器。它从请求头取出登录令牌，
 * 到 Redis 校验令牌是否有效并刷新过期时间（自动续签），然后把当前用户的身份信息放入上下文，
 * 后续业务代码就能通过 AuthUtil 直接拿到当前用户 id、租户、权限等；令牌无效则拒绝请求。</p>
 *
 * <p>在系统里的角色：位于所有业务接口之前的安全入口，依赖 AuthUtil/Redis 维护的会话数据，
 * 白名单接口（登录、验证码等）会直接放行。</p>
 *
 * @author hguanchao
 */
@Component
public class AuthFilter implements Filter {
    @Autowired
    private SecurityProperties properties;
    private final AntPathMatcher antPathMatcher = new AntPathMatcher();

    /**
     * 鉴权过滤：白名单路径直接放行，其余请求校验令牌并把未登录或失效结果写回 401 响应
     *
     * @param servletRequest  请求
     * @param servletResponse 响应
     * @param chain           过滤器链
     * @throws IOException      写出响应失败时抛出
     * @throws ServletException 过滤器链处理异常时抛出
     */
    @Override
    public void doFilter(ServletRequest servletRequest, ServletResponse servletResponse, FilterChain chain) throws IOException, ServletException {
        HttpServletRequest request = (HttpServletRequest) servletRequest;
        HttpServletResponse response = (HttpServletResponse) servletResponse;
        if (excludePath(request.getRequestURI())) {
            chain.doFilter(request, response);
            return;
        }
        String token = request.getHeader(properties.getTokenHeader());
        if (StrUtil.isBlank(token)) {
            write(response, R.fail(UN_AUTHORIZED, "缺失访问令牌，请重新登录"));
            return;
        }
        try {
            boolean isLogin = AuthUtil.isLogin(request);
            if (!isLogin) {
                write(response, R.fail(UN_AUTHORIZED, "访问令牌已失效，请重新登录"));
                return;
            }
        } catch (Exception e) {
            // 令牌解析、Redis 访问等异常统一按认证失败处理，避免暴露内部错误
            write(response, R.fail(UN_AUTHORIZED, "认证失败，请重新登录"));
            return;
        }
        chain.doFilter(request, response);
    }


    /**
     * 排除不需要鉴权认证的请求路径
     *
     * @param path 请求路径
     * @return 不需要鉴权认证的请求路径
     */
    private boolean excludePath(String path) {
        return properties.getExcludePath().stream().anyMatch(pattern -> antPathMatcher.match(pattern, path));
    }

    /**
     * 将统一响应结果以 JSON 形式写出到 Servlet 响应
     *
     * @param response Servlet 响应
     * @param result   统一响应结果
     * @throws IOException 写出失败时抛出
     */
    private void write(HttpServletResponse response, R<?> result) throws IOException {
        response.setStatus(result.getCode());
        response.setHeader(HttpHeaders.CONTENT_TYPE, "application/json;charset=UTF-8");
        response.getWriter().print(JsonUtil.toJson(result));
    }
}
