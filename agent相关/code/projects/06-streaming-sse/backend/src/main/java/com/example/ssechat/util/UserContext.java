package com.example.ssechat.util;

/**
 * 用户上下文工具类：从 ThreadLocal 取当前请求的登录用户ID。
 * 由 SessionIdentityInterceptor 在请求进入时填入。
 */
public class UserContext {

    private static final ThreadLocal<Long> USER_ID_HOLDER = new ThreadLocal<>();

    public static void setUserId(Long userId) {
        USER_ID_HOLDER.set(userId);
    }

    /** 获取当前登录用户ID，未登录返回 null */
    public static Long getUserIdOrNull() {
        return USER_ID_HOLDER.get();
    }

    /** 获取当前登录用户ID，未登录时抛出异常 */
    public static Long getUserId() {
        Long userId = USER_ID_HOLDER.get();
        if (userId == null) {
            throw new IllegalStateException("当前请求未登录");
        }
        return userId;
    }

    public static void clear() {
        USER_ID_HOLDER.remove();
    }
}
