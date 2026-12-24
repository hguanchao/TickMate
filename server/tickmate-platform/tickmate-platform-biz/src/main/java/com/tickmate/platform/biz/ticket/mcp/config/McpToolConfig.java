package com.tickmate.platform.biz.ticket.mcp.config;

import com.tickmate.platform.biz.ticket.mcp.McpTicketTools;
import org.springframework.ai.tool.ToolCallbackProvider;
import org.springframework.ai.tool.method.MethodToolCallbackProvider;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * MCP Server 配置：把 @Tool 注解的工具方法注册为 MCP ToolCallback
 *
 * <p>通俗说明：spring-ai-starter-mcp-server-webmvc 自动装配 SSE 端点（/sse + /mcp/**），
 * 这里只负责把 MCP 专用工具集（只读查询 + 预览，HITL 边界）挂到回调提供器上；
 * 鉴权由 McpApiKeyFilter 承担。</p>
 *
 * @author hguanchao
 */
@Configuration
public class McpToolConfig {

    /**
     * MCP 工具回调提供器
     *
     * @param mcpTicketTools MCP 工具集
     * @return 回调提供器
     */
    @Bean
    public ToolCallbackProvider mcpToolCallbackProvider(McpTicketTools mcpTicketTools) {
        return MethodToolCallbackProvider.builder()
                .toolObjects(mcpTicketTools)
                .build();
    }
}
