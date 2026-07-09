package com.hellollm.provider;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import okhttp3.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Flux;

import java.io.IOException;
import java.math.BigDecimal;
import java.time.Duration;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.TimeUnit;

@Component
public class AnthropicProvider implements LlmProvider {

    private static final Logger log = LoggerFactory.getLogger(AnthropicProvider.class);
    private static final MediaType JSON = MediaType.get("application/json; charset=utf-8");

    private final OkHttpClient client;
    private final String apiKey;
    private final String baseUrl;
    private final ObjectMapper objectMapper;

    public AnthropicProvider(
            @Value("${hello-llm.llm.anthropic.api-key:}") String apiKey,
            @Value("${hello-llm.llm.anthropic.base-url:https://api.anthropic.com}") String baseUrl,
            @Value("${hello-llm.llm.anthropic.timeout:120000}") long timeout) {
        this.apiKey = apiKey;
        this.baseUrl = baseUrl;
        this.client = new OkHttpClient.Builder()
                .connectTimeout(timeout, TimeUnit.MILLISECONDS)
                .readTimeout(timeout, TimeUnit.MILLISECONDS)
                .writeTimeout(timeout, TimeUnit.MILLISECONDS)
                .build();
        this.objectMapper = new ObjectMapper();
    }

    @Override
    public LlmResponse chat(List<LlmMessage> messages, LlmParams params) {
        long startTime = System.currentTimeMillis();

        try {
            String model = params.getModel() != null ? params.getModel() : getDefaultModel();
            String systemPrompt = params.getSystemPrompt();
            float temperature = params.getTemperature() != null ? params.getTemperature().floatValue() : 0.7f;
            int maxTokens = params.getMaxTokens() != null ? params.getMaxTokens() : 4096;

            StringBuilder contentBuilder = new StringBuilder();
            for (LlmMessage msg : messages) {
                if ("system".equals(msg.getRole())) {
                    systemPrompt = systemPrompt == null ? msg.getContent() : systemPrompt + "\n" + msg.getContent();
                } else {
                    contentBuilder.append(String.format("<%s>%s</%s>",
                            msg.getRole(), msg.getContent(), msg.getRole()));
                }
            }

            okhttp3.RequestBody body = okhttp3.RequestBody.create(JSON, "{}");

            Request.Builder requestBuilder = new Request.Builder()
                    .url(baseUrl + "/v1/messages")
                    .addHeader("x-api-key", apiKey)
                    .addHeader("anthropic-version", "2023-06-01")
                    .addHeader("content-type", "application/json")
                    .post(body);

            Response response = client.newCall(requestBuilder.build()).execute();
            String responseBody = response.body().string();

            if (!response.isSuccessful()) {
                log.error("Anthropic API error: {} - {}", response.code(), responseBody);
                throw new RuntimeException("Anthropic API error: " + response.code());
            }

            JsonNode jsonNode = objectMapper.readTree(responseBody);
            String content = jsonNode.get("content").get(0).get("text").asText();

            return LlmResponse.builder()
                    .content(content)
                    .model(model)
                    .promptTokens(jsonNode.has("usage") ? jsonNode.get("usage").get("input_tokens").asInt() : 0)
                    .completionTokens(jsonNode.has("usage") ? jsonNode.get("usage").get("output_tokens").asInt() : 0)
                    .totalTokens(0)
                    .finishReason("stop")
                    .latencyMs(System.currentTimeMillis() - startTime)
                    .build();

        } catch (IOException e) {
            log.error("Anthropic API error: {}", e.getMessage());
            throw new RuntimeException("Anthropic API error: " + e.getMessage());
        }
    }

    @Override
    public Flux<String> streamChat(List<LlmMessage> messages, LlmParams params) {
        return Flux.create(sink -> {
            sink.error(new RuntimeException("Anthropic streaming not implemented yet"));
        });
    }

    @Override
    public List<String> getSupportedModels() {
        return Arrays.asList(
                "claude-3-opus",
                "claude-3-sonnet",
                "claude-3-haiku",
                "claude-3.5-sonnet"
        );
    }

    @Override
    public String getDefaultModel() {
        return "claude-3.5-sonnet";
    }

    @Override
    public String getProvider() {
        return "anthropic";
    }
}
