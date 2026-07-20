package com.example.ssechat.controller;

import com.example.ssechat.common.AppException;
import com.example.ssechat.common.ErrorCode;
import com.example.ssechat.common.Result;
import com.example.ssechat.dto.LoginRequest;
import com.example.ssechat.dto.RegisterRequest;
import com.example.ssechat.dto.UserInfoVO;
import com.example.ssechat.service.UserService;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.Arrays;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private static final String SESSION_COOKIE = "session_token";
    private static final int SESSION_MAX_AGE = 7 * 24 * 3600;

    private final UserService userService;

    @PostMapping("/register")
    public Result<UserInfoVO> register(@Valid @RequestBody RegisterRequest req) {
        return Result.ok(userService.register(req));
    }

    @PostMapping("/login")
    public Result<UserInfoVO> login(@Valid @RequestBody LoginRequest req,
                                    HttpServletResponse response) {
        String token = userService.login(req);
        UserInfoVO user = userService.getUserByToken(token);
        writeSessionCookie(response, token, SESSION_MAX_AGE);
        return Result.ok(user);
    }

    @PostMapping("/logout")
    public Result<Void> logout(HttpServletRequest request, HttpServletResponse response) {
        String token = readCookie(request, SESSION_COOKIE);
        if (token != null) {
            userService.logout(token);
        }
        writeSessionCookie(response, "", 0);
        return Result.ok();
    }

    @GetMapping("/me")
    public Result<UserInfoVO> me(HttpServletRequest request) {
        String token = readCookie(request, SESSION_COOKIE);
        if (token == null) throw new AppException(ErrorCode.UNAUTHORIZED);
        UserInfoVO user = userService.getUserByToken(token);
        if (user == null) throw new AppException(ErrorCode.UNAUTHORIZED);
        return Result.ok(user);
    }

    private void writeSessionCookie(HttpServletResponse response, String value, int maxAge) {
        Cookie cookie = new Cookie(SESSION_COOKIE, value);
        cookie.setPath("/");
        cookie.setHttpOnly(true);
        cookie.setMaxAge(maxAge);
        response.addCookie(cookie);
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
