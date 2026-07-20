package com.example.ssechat.config;

import dev.langchain4j.model.chat.ChatModel;
import dev.langchain4j.model.openai.OpenAiChatModel;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * 专用于生成会话标题的非流式模型配置。
 * 与主对话模型（streamingChatModel）完全独立，选用轻量快速模型，
 * 并限制 maxTokens 控制成本与延迟。
 */
@Configuration
public class TitleModelConfig {

    @Value("${ai.api-key}")
    private String apiKey;

    @Value("${ai.base-url}")
    private String baseUrl;

    @Value("${ai.title-model-name}")
    private String titleModelName;

    @Bean
    public ChatModel titleChatModel() {
        return OpenAiChatModel.builder()
                .apiKey(apiKey)
                .baseUrl(baseUrl)
                .modelName(titleModelName)
                .maxTokens(30)       // 标题很短，限制输出长度省钱
                .temperature(0.3)    // 低温度，输出更稳定
                .build();
    }
}
