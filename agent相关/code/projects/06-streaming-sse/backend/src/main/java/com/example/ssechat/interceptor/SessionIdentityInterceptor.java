package com.example.ssechat.interceptor;

import com.example.ssechat.dto.SessionIdentityContext;
import com.example.ssechat.service.UserService;
import com.example.ssechat.util.SessionIdentityHolder;
import com.example.ssechat.util.UserContext;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import java.util.Arrays;
import java.util.UUID;

/**
 * 会话身份拦截器：
 * 1. 读取 session_token Cookie，查 Redis 获取 userId → 登录用户；
 * 2. 未登录则使用 guest_id Cookie（无则生成）作为游客身份。
 */
@Component
@RequiredArgsConstructor
public class SessionIdentityInterceptor implements HandlerInterceptor {

    private static final String SESSION_COOKIE = "session_token";
    private static final String GUEST_COOKIE_NAME = "guest_id";
    private static final int GUEST_COOKIE_MAX_AGE = 7 * 24 * 3600;

    private final UserService userService;

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        String sessionToken = readCookie(request, SESSION_COOKIE);
        if (sessionToken != null) {
            Long userId = userService.getUserIdByToken(sessionToken);
            if (userId != null) {
                UserContext.setUserId(userId);
                SessionIdentityHolder.set(new SessionIdentityContext(true, userId, null));
                return true;
            }
        }

        // 游客：从 Cookie 取 guestId，没有则生成并写回
        String guestId = readCookie(request, GUEST_COOKIE_NAME);
        if (guestId == null) {
            guestId = UUID.randomUUID().toString().replace("-", "");
            Cookie cookie = new Cookie(GUEST_COOKIE_NAME, guestId);
            cookie.setPath("/");
            cookie.setMaxAge(GUEST_COOKIE_MAX_AGE);
            cookie.setHttpOnly(true);
            response.addCookie(cookie);
        }
        SessionIdentityHolder.set(new SessionIdentityContext(false, null, guestId));
        return true;
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response,
                                Object handler, Exception ex) {
        SessionIdentityHolder.clear();
        UserContext.clear();
    }

    private String readCookie(HttpServletRequest request, String name) {
        if (request.getCookies() == null) return null;
        return Arrays.stream(request.getCookies())
                .filter(c -> name.equals(c.getName()))
                .map(Cookie::getValue)
                .findFirst()
                .orElse(null);
    }
}
