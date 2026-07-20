package com.example.ssechat.util;

import com.example.ssechat.dto.SessionIdentityContext;

/**
 * 会话身份 ThreadLocal 持有器。
 * 由 SessionIdentityInterceptor 在每次请求预处理时写入，
 * afterCompletion 中清理，防止内存泄漏。
 */
public class SessionIdentityHolder {

    private static final ThreadLocal<SessionIdentityContext> HOLDER = new ThreadLocal<>();

    public static void set(SessionIdentityContext context) {
        HOLDER.set(context);
    }

    public static SessionIdentityContext get() {
        return HOLDER.get();
    }

    public static void clear() {
        HOLDER.remove();
    }
}
