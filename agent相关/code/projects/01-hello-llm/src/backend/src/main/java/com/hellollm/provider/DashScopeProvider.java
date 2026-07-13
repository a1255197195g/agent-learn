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
import java.time.Duration;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.TimeUnit;

@Component
public class DashScopeProvider implements LlmProvider {

    private static final Logger log = LoggerFactory.getLogger(DashScopeProvider.class);
    private static final MediaType JSON = MediaType.get("application/json; charset=utf-8");

    private final OkHttpClient client;
    private final String apiKey;
    private final String baseUrl;
    private final ObjectMapper objectMapper;

    public DashScopeProvider(
            @Value("${hello-llm.llm.dashscope.api-key:}") String apiKey,
            @Value("${hello-llm.llm.dashscope.base-url:https://dashscope.aliyuncs.com/api/v1}") String baseUrl,
            @Value("${hello-llm.llm.dashscope.timeout:120000}") long timeout) {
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

            StringBuilder inputContent = new StringBuilder();
            for (LlmMessage msg : messages) {
                inputContent.append(String.format("<%s>%s</%s>", msg.getRole(), msg.getContent(), msg.getRole()));
            }

            String requestBody = objectMapper.writeValueAsString(new DashScopeRequest(
                    model,
                    inputContent.toString(),
                    params.getTemperature() != null ? params.getTemperature().floatValue() : 0.7f,
                    params.getTopP() != null ? params.getTopP().floatValue() : 0.9f,
                    params.getMaxTokens() != null ? params.getMaxTokens() : 2048
            ));

            RequestBody body = RequestBody.create(JSON, requestBody);

            Request request = new Request.Builder()
                    .url(baseUrl + "/services/aigc/text-generation/generation")
                    .addHeader("Authorization", "Bearer " + apiKey)
                    .addHeader("Content-Type", "application/json")
                    .post(body)
                    .build();

            try (Response response = client.newCall(request).execute()) {
                String responseBody = response.body().string();

                if (!response.isSuccessful()) {
                    log.error("DashScope API error: {} - {}", response.code(), responseBody);
                    throw new RuntimeException("DashScope API error: " + response.code());
                }

                JsonNode jsonNode = objectMapper.readTree(responseBody);
                JsonNode output = jsonNode.get("output");
                JsonNode usage = jsonNode.get("usage");

                return LlmResponse.builder()
                        .content(output.get("text").asText())
                        .model(model)
                        .promptTokens(usage != null ? usage.get("input_tokens").asInt() : 0)
                        .completionTokens(usage != null ? usage.get("output_tokens").asInt() : 0)
                        .totalTokens(usage != null ? usage.get("total_tokens").asInt() : 0)
                        .finishReason("stop")
                        .latencyMs(System.currentTimeMillis() - startTime)
                        .build();
            }

        } catch (IOException e) {
            log.error("DashScope API error: {}", e.getMessage());
            throw new RuntimeException("DashScope API error: " + e.getMessage());
        }
    }

    @Override
    public Flux<String> streamChat(List<LlmMessage> messages, LlmParams params) {
        return Flux.create(sink -> {
            sink.error(new RuntimeException("DashScope streaming not implemented yet"));
        });
    }

    @Override
    public List<String> getSupportedModels() {
        return Arrays.asList(
                "qwen-turbo",
                "qwen-plus",
                "qwen-max"
        );
    }

    @Override
    public String getDefaultModel() {
        return "qwen-turbo";
    }

    @Override
    public String getProvider() {
        return "dashscope";
    }

    private static class DashScopeRequest {
        public String model;
        public InputWrapper input;
        public Parameters parameters;

        public DashScopeRequest(String model, String inputContent, float temperature, float topP, int maxTokens) {
            this.model = model;
            this.input = new InputWrapper(inputContent);
            this.parameters = new Parameters(temperature, topP, maxTokens);
        }

        static class InputWrapper {
            public String prompt;
            public InputWrapper(String prompt) {
                this.prompt = prompt;
            }
        }

        static class Parameters {
            public float temperature;
            public float top_p;
            public int max_tokens;

            public Parameters(float temperature, float topP, int maxTokens) {
                this.temperature = temperature;
                this.top_p = topP;
                this.max_tokens = maxTokens;
            }
        }
    }
}
