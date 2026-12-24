package com.tickmate.common.security.context;

import com.tickmate.common.core.context.ExecutionContext;
import com.tickmate.common.security.model.AuthUser;

/**
 * 用户上下文门面，实际数据保存在统一 {@link ExecutionContext}。
 */
public final class UserContext {

    private UserContext() {
    }

    public static void bind(AuthUser user) {
        ExecutionContext.Context context = ExecutionContext.bind();
        if (user == null) {
            context.setUserId(null);
            context.setTenantId(null);
            context.setAccount(null);
        } else {
            context.setUserId(user.getId());
            context.setTenantId(user.getTenantId());
            context.setAccount(user.getAccount());
        }
    }

    public static AuthUser get() {
        ExecutionContext.Context context = ExecutionContext.get();
        if (context == null || context.getUserId() == null) {
            return null;
        }
        AuthUser user = new AuthUser();
        user.setId(context.getUserId());
        user.setTenantId(context.getTenantId());
        user.setAccount(context.getAccount());
        user.setStatus(1);
        return user;
    }

    public static void clear() {
        ExecutionContext.Context context = ExecutionContext.get();
        if (context != null) {
            context.setUserId(null);
            context.setTenantId(null);
            context.setAccount(null);
        }
    }
}
