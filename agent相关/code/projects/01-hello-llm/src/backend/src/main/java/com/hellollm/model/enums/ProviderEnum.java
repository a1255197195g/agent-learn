package com.hellollm.model.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum ProviderEnum {
    OPENAI("openai", "OpenAI", "https://api.openai.com/v1"),
    ANTHROPIC("anthropic", "Anthropic Claude", "https://api.anthropic.com"),
    DASHSCOPE("dashscope", "阿里云通义千问", "https://dashscope.aliyuncs.com/api/v1"),
    DEEPSEEK("deepseek", "DeepSeek", "https://api.deepseek.com/v1");

    private final String code;
    private final String name;
    private final String baseUrl;

    public static ProviderEnum fromCode(String code) {
        for (ProviderEnum provider : values()) {
            if (provider.getCode().equals(code)) {
                return provider;
            }
        }
        throw new IllegalArgumentException("Unknown provider: " + code);
    }

    public static ProviderEnum fromModel(String model) {
        if (model == null) {
            return OPENAI;
        }
        if (model.startsWith("gpt") || model.startsWith("o1") || model.startsWith("o3")) {
            return OPENAI;
        } else if (model.startsWith("claude")) {
            return ANTHROPIC;
        } else if (model.startsWith("qwen")) {
            return DASHSCOPE;
        } else if (model.startsWith("deepseek")) {
            return DEEPSEEK;
        }
        return OPENAI;
    }
}
