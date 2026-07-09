package com.hellollm.common;

public class Constants {

    public static final String JWT_SECRET = "hello-llm-secret-key-change-in-production-env";
    public static final Long JWT_EXPIRATION = 86400000L;

    public static final String DEFAULT_MODEL = "gpt-3.5-turbo";
    public static final Double DEFAULT_TEMPERATURE = 0.7;
    public static final Integer DEFAULT_MAX_TOKENS = 4096;

    public static final Integer DEFAULT_PAGE = 1;
    public static final Integer DEFAULT_PAGE_SIZE = 20;
    public static final Integer MAX_PAGE_SIZE = 100;

    public static final String REDIS_PREFIX_USER = "user:";
    public static final String REDIS_PREFIX_TOKEN = "token:";
    public static final String REDIS_PREFIX_CONVERSATION = "conversation:";

    private Constants() {
        throw new IllegalStateException("Constant class");
    }
}
