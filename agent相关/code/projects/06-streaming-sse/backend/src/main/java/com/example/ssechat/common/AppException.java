package com.example.ssechat.common;

import lombok.Getter;

@Getter
public class AppException extends RuntimeException {

    private final int code;

    public AppException(ErrorCode errorCode) {
        super(errorCode.getMessage());
        this.code = errorCode.getCode();
    }

    public AppException(ErrorCode errorCode, String message) {
        super(message);
        this.code = errorCode.getCode();
    }
}
