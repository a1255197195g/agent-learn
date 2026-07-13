package com.hellollm.model.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum ModelEnum {
    // OpenAI
    GPT_3_5_TURBO("gpt-3.5-turbo", "openai", 16385, 0.002, 0.002),
    GPT_4("gpt-4", "openai", 8192, 0.03, 0.06),
    GPT_4_TURBO("gpt-4-turbo", "openai", 128000, 0.01, 0.03),
    GPT_4_O("gpt-4o", "openai", 128000, 0.005, 0.015),

    // Anthropic
    CLAUDE_3_OPUS("claude-3-opus", "anthropic", 200000, 0.015, 0.075),
    CLAUDE_3_SONNET("claude-3-sonnet", "anthropic", 200000, 0.003, 0.015),
    CLAUDE_3_HAIKU("claude-3-haiku", "anthropic", 200000, 0.00025, 0.00125),
    CLAUDE_3_5_SONNET("claude-3-5-sonnet", "anthropic", 200000, 0.003, 0.015),

    // 阿里云通义
    QWEN_TURBO("qwen-turbo", "dashscope", 128000, 0.002, 0.004),
    QWEN_PLUS("qwen-plus", "dashscope", 128000, 0.004, 0.012),
    QWEN_MAX("qwen-max", "dashscope", 128000, 0.02, 0.06),

    // DeepSeek（输入缓存命中：$0.14/1M；缓存未命中：$0.27/1M；输出：$1.10/1M；约人民币计价）
    DEEPSEEK_CHAT("deepseek-chat", "deepseek", 64000, 0.00027, 0.0011),
    DEEPSEEK_REASONER("deepseek-reasoner", "deepseek", 64000, 0.00055, 0.00219);

    private final String code;
    private final String provider;
    private final Integer maxTokens;
    private final Double inputPrice;
    private final Double outputPrice;

    public static ModelEnum fromCode(String code) {
        for (ModelEnum model : values()) {
            if (model.getCode().equals(code)) {
                return model;
            }
        }
        throw new IllegalArgumentException("Unknown model: " + code);
    }

    public static ModelEnum fromCodeOrDefault(String code, ModelEnum defaultModel) {
        try {
            return fromCode(code);
        } catch (IllegalArgumentException e) {
            return defaultModel;
        }
    }

    public Double calculateCost(int promptTokens, int completionTokens) {
        return (promptTokens / 1000.0) * inputPrice +
               (completionTokens / 1000.0) * outputPrice;
    }
}
