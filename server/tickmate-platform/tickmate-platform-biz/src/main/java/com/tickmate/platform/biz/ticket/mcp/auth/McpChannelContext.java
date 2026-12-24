package com.tickmate.platform.biz.ticket.mcp.auth;

import com.tickmate.common.core.context.ExecutionContext;
import com.tickmate.common.core.exception.ServiceException;

/**
 * MCP 调用通道上下文：API Key 鉴权通过后由 Filter 绑定，请求结束清理
 *
 * <p>通俗说明：MCP 调用没有登录态，用静态 API Key 标识外部调用方（需求文档 4.4）；
 * 鉴权通过后把"渠道 + 绑定的服务账号"放进 ThreadLocal，工具层取用并要求
 * 所有 MCP 工具必须经本通道调用（防 REST 直调绕过）。</p>
 *
 * @author hguanchao
 */
public final class McpChannelContext {

    /**
     * 通道信息
     *
     * @param channel 渠道标识（ts_order.channel 同款：MCP/MATPS）
     * @param userId  绑定的服务账号 userId（预览单归属）
     */
    public record Channel(String channel, Long userId) {
    }

    /** 工具类禁止外部实例化 */
    private McpChannelContext() {
    }

    /**
     * 绑定调用通道（Filter 鉴权通过后调用）
     *
     * @param channel 渠道标识
     * @param userId  服务账号
     */
    public static void bind(String channel, Long userId) {
        ExecutionContext.Context context = ExecutionContext.bind();
        context.setChannel(channel);
        context.setChannelUserId(userId);
    }

    /**
     * 当前通道
     *
     * @return 通道信息，非 MCP 请求返回 null
     */
    public static Channel current() {
        ExecutionContext.Context context = ExecutionContext.get();
        return context == null || context.getChannel() == null
                ? null : new Channel(context.getChannel(), context.getChannelUserId());
    }

    /**
     * 当前绑定的服务账号
     *
     * @return userId
     */
    public static Long userId() {
        Channel channel = current();
        if (channel == null || channel.userId() == null) {
            throw new ServiceException("MCP 通道未绑定服务账号，请检查 tickmate.mcp 配置");
        }
        return channel.userId();
    }

    /**
     * 要求必须经 MCP 通道调用（REST 直调 MCP 工具即抛错，边界自证）
     */
    public static void requireChannel() {
        if (current() == null) {
            throw new ServiceException("该工具仅允许经 MCP 协议调用");
        }
    }

    /**
     * 清理线程上下文（Filter finally 必须调用）
     */
    public static void clear() {
        ExecutionContext.Context context = ExecutionContext.get();
        if (context != null) {
            context.setChannel(null);
            context.setChannelUserId(null);
        }
    }
}
