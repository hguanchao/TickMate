package com.tickmate.common.web.filter;

import com.tickmate.common.core.constant.SysConst;
import com.tickmate.common.core.context.TraceContext;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

/**
 * Web链路追踪过滤器：初始化 traceId 并写入响应头与 MDC
 *
 * @author hguanchao
 */
@Order(Ordered.HIGHEST_PRECEDENCE)
public class TraceIdFilter extends OncePerRequestFilter {

    /**
     * 初始化链路 id，写入响应头，并在请求处理完成后清理线程上下文
     *
     * @param request     请求
     * @param response    响应
     * @param filterChain 过滤器链
     * @throws ServletException 过滤器链处理异常时抛出
     * @throws IOException      读写异常时抛出
     */
    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {
        String traceId = TraceContext.initTrace(request.getHeader(SysConst.TRACE_ID));
        response.setHeader(SysConst.TRACE_ID, traceId);
        try {
            filterChain.doFilter(request, response);
        } finally {
            // 无论请求成功还是异常都清理，避免线程池复用导致 traceId 串号
            TraceContext.clear();
        }
    }
}
