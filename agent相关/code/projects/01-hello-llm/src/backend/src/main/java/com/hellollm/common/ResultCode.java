package com.hellollm.common;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum ResultCode {

    SUCCESS(0, "success"),

    // 参数错误 40xxx
    PARAM_ERROR(40001, "参数错误"),
    PARAM_MISSING(40002, "缺少必需参数"),
    PARAM_INVALID(40003, "参数格式错误"),

    // 认证错误 401xx
    UNAUTHORIZED(40101, "未认证"),
    TOKEN_EXPIRED(40102, "Token 已过期"),
    TOKEN_INVALID(40103, "Token 无效"),
    PASSWORD_ERROR(40104, "密码错误"),
    USER_NOT_EXIST(40105, "用户不存在"),
    USER_DISABLED(40106, "用户已被禁用"),
    USERNAME_EXISTS(40107, "用户名已存在"),
    EMAIL_EXISTS(40108, "邮箱已被注册"),

    // 权限错误 403xx
    FORBIDDEN(40301, "无权限访问"),

    // 资源错误 404xx
    RESOURCE_NOT_FOUND(40401, "资源不存在"),
    CONVERSATION_NOT_FOUND(40402, "会话不存在"),
    MESSAGE_NOT_FOUND(40403, "消息不存在"),

    // 业务错误 42xxx
    API_KEY_NOT_CONFIG(42001, "API Key 未配置"),
    API_KEY_INVALID(42002, "API Key 无效"),
    MODEL_NOT_SUPPORTED(42003, "模型不支持"),
    QUOTA_EXCEEDED(42004, "配额超限"),
    RATE_LIMITED(42005, "请求过于频繁"),

    // 服务器错误 50xxx
    INTERNAL_ERROR(50001, "服务器内部错误"),
    SERVICE_UNAVAILABLE(50002, "服务暂不可用"),
    LLM_PROVIDER_ERROR(50003, "LLM 提供商错误");

    private final Integer code;
    private final String message;
}
