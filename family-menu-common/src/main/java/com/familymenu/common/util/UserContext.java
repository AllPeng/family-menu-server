package com.familymenu.common.util;

/**
 * 当前登录用户上下文。
 * <p>
 * 由 Web 层认证拦截器在请求进入时写入用户 ID，请求结束后清理。
 */
public final class UserContext {

    private static final ThreadLocal<Long> CURRENT_USER_ID = new ThreadLocal<>();

    private UserContext() {
    }

    public static void setUserId(Long userId) {
        CURRENT_USER_ID.set(userId);
    }

    public static Long getUserId() {
        return CURRENT_USER_ID.get();
    }

    public static void clear() {
        CURRENT_USER_ID.remove();
    }
}
