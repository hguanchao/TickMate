package com.tickmate.platform.biz.ticket.mcp.auth;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import com.tickmate.common.security.context.UserContext;
import com.tickmate.common.security.model.AuthUser;

import java.io.IOException;

/**
 * MCP 通道 API Key 鉴权过滤器（需求文档 4.4：静态 API Key，Header 传递）
 *
 * <p>通俗说明：/sse 与 /mcp/** 是 MCP 协议端点，只允许携带正确 X-API-Key 的外部
 * 智能体访问；鉴权通过后绑定渠道与服务账号，请求结束清理。API Key 不匹配返回 401。</p>
 *
 * @author hguanchao
 */
@Slf4j
@Component
@Order(1)
public class McpApiKeyFilter extends OncePerRequestFilter {

    /** API Key 请求头 */
    public static final String API_KEY_HEADER = "X-API-Key";

    /** 配置的 API Key（生产用环境变量注入） */
    @Value("${tickmate.mcp.api-key:}")
    private String apiKey;

    /** 渠道标识（当前部署只有一个外部调用方，随 Key 一同配置） */
    @Value("${tickmate.mcp.channel:MCP}")
    private String channel;

    /** 绑定的服务账号 userId（预览单归属） */
    @Value("${tickmate.mcp.binding-user-id:1}")
    private Long bindingUserId;

    @Value("${tickmate.mcp.tenant-id:000000}")
    private String tenantId;

    /**
     * MCP 端点鉴权：Key 缺失/不匹配一律 401；其余路径直接放行
     *
     * @param request     请求
     * @param response    响应
     * @param filterChain 过滤链
     */
    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        String path = request.getRequestURI();
        if (!isMcpPath(path)) {
            filterChain.doFilter(request, response);
            return;
        }
        String provided = request.getHeader(API_KEY_HEADER);
        if (apiKey == null || apiKey.isBlank() || !apiKey.equals(provided)) {
            log.warn("MCP 鉴权失败：path={}, keyMatch={}", path, apiKey != null && apiKey.equals(provided));
            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            response.setContentType("application/json;charset=UTF-8");
            response.getWriter().write("{\"code\":401,\"msg\":\"MCP API Key 无效\"}");
            return;
        }
        try {
            McpChannelContext.bind(channel, bindingUserId);
            UserContext.bind(mcpUser());
            filterChain.doFilter(request, response);
        } finally {
            UserContext.clear();
            McpChannelContext.clear();
        }
    }

    private AuthUser mcpUser() {
        AuthUser user = new AuthUser();
        user.setId(bindingUserId);
        user.setTenantId(tenantId);
        user.setAccount("mcp-service");
        user.setStatus(1);
        return user;
    }

    /**
     * 判断路径是否为 MCP 端点
     *
     * @param path 请求路径
     * @return true=MCP 端点
     */
    private boolean isMcpPath(String path) {
        return path.equals("/sse") || path.equals("/mcp") || path.startsWith("/mcp/");
    }
}
