package com.example.ssechat.common;

import lombok.Getter;

@Getter
public enum ErrorCode {

    // 通用
    SUCCESS(200, "成功"),
    BAD_REQUEST(400, "请求参数错误"),
    UNAUTHORIZED(401, "未登录，请先登录"),
    FORBIDDEN(403, "无权限"),
    NOT_FOUND(404, "资源不存在"),
    INTERNAL_ERROR(500, "服务器内部错误"),

    // 用户 / 认证
    USERNAME_EXISTS(1001, "用户名已被注册"),
    USER_NOT_FOUND(1002, "用户不存在"),
    PASSWORD_WRONG(1003, "用户名或密码错误"),
    USER_DISABLED(1004, "账号已被禁用"),

    // 会话
    CONVERSATION_NOT_FOUND(2001, "会话不存在"),
    ;

    private final int code;
    private final String message;

    ErrorCode(int code, String message) {
        this.code = code;
        this.message = message;
    }
}
