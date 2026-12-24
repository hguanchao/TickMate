package com.tickmate.common.web.filter;

import com.tickmate.common.core.context.ExecutionContext;
import com.tickmate.common.core.constant.SysConst;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

/**
 * 统一绑定一次 Web 请求的执行上下文，请求结束统一清理。
 */
@Component
@Order(1)
public class ExecutionContextFilter extends OncePerRequestFilter {

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        ExecutionContext.initTrace(request.getHeader(SysConst.TRACE_ID));
        try {
            filterChain.doFilter(request, response);
        } finally {
            ExecutionContext.clear();
        }
    }
}
