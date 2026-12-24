package com.tickmate.common.security.context;

import com.tickmate.common.security.model.AuthUser;

/**
 * 非 Servlet 线程（虚拟线程、Worker、MCP 通道）使用的显式用户上下文。
 */
public final class UserContext {

    private static final ThreadLocal<AuthUser> HOLDER = new ThreadLocal<>();

    private UserContext() {
    }

    public static void bind(AuthUser user) {
        if (user == null) {
            HOLDER.remove();
        } else {
            HOLDER.set(user);
        }
    }

    public static AuthUser get() {
        return HOLDER.get();
    }

    public static void clear() {
        HOLDER.remove();
    }
}
