package com.example.ssechat.dto;

/**
 * 会话身份上下文：统一封装游客/登录用户的身份信息。
 * 由 SessionIdentityInterceptor 解析后存入 ThreadLocal。
 */
public record SessionIdentityContext(
        boolean loggedIn,   // 是否登录用户
        Long userId,        // 登录用户ID，游客为null
        String guestId      // 游客UUID，登录用户为null
) {}
