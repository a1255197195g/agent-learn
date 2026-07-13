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
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

@Component
public class DeepSeekProvider implements LlmProvider {

    private static final Logger log = LoggerFactory.getLogger(DeepSeekProvider.class);
    private static final MediaType JSON = MediaType.get("application/json; charset=utf-8");
    private static final MediaType STREAM_TEXT = MediaType.get("text/event-stream; charset=utf-8");

    private final OkHttpClient client;
    private final ObjectMapper objectMapper;
    private final String defaultApiKey;
    private final String defaultBaseUrl;

    public DeepSeekProvider(
            @Value("${hello-llm.llm.deepseek.api-key:}") String defaultApiKey,
            @Value("${hello-llm.llm.deepseek.base-url:https://api.deepseek.com/v1}") String defaultBaseUrl,
            @Value("${hello-llm.llm.deepseek.timeout:120000}") long timeout) {
        this.defaultApiKey = defaultApiKey;
        this.defaultBaseUrl = defaultBaseUrl;
        this.client = new OkHttpClient.Builder()
                .connectTimeout(timeout, TimeUnit.MILLISECONDS)
                .readTimeout(timeout, TimeUnit.MILLISECONDS)
                .writeTimeout(timeout, TimeUnit.MILLISECONDS)
                .build();
        this.objectMapper = new ObjectMapper();
    }

    private String getEffectiveApiKey(LlmParams params) {
        return params.getApiKey() != null && !params.getApiKey().isEmpty() ? params.getApiKey() : defaultApiKey;
    }

    @Override
    public LlmResponse chat(List<LlmMessage> messages, LlmParams params) {
        long startTime = System.currentTimeMillis();
        String effectiveApiKey = getEffectiveApiKey(params);
        String effectiveBaseUrl = defaultBaseUrl;

        try {
            String model = params.getModel() != null ? params.getModel() : getDefaultModel();
            String requestBody = buildRequestBody(model, messages, params, false);

            Request request = new Request.Builder()
                    .url(effectiveBaseUrl + "/chat/completions")
                    .header("Authorization", "Bearer " + effectiveApiKey)
                    .post(RequestBody.create(requestBody, JSON))
                    .build();

            try (Response response = client.newCall(request).execute()) {
                String responseBody = response.body().string();

                if (!response.isSuccessful()) {
                    log.error("DeepSeek API error: {} - {}", response.code(), responseBody);
                    throw new RuntimeException("DeepSeek API error: " + response.code());
                }

                JsonNode root = objectMapper.readTree(responseBody);
                JsonNode choices = root.get("choices");

                String content = "";
                String finishReason = "stop";

                if (choices != null && choices.size() > 0) {
                    JsonNode choice = choices.get(0);
                    JsonNode message = choice.get("message");
                    if (message != null && message.has("content") && !message.get("content").isNull()) {
                        content = message.get("content").asText();
                    }
                    if (choice.has("finish_reason") && !choice.get("finish_reason").isNull()) {
                        finishReason = choice.get("finish_reason").asText();
                    }
                }

                int promptTokens = 0;
                int completionTokens = 0;
                int totalTokens = 0;
                JsonNode usage = root.get("usage");
                if (usage != null) {
                    if (usage.has("prompt_tokens")) promptTokens = usage.get("prompt_tokens").asInt();
                    if (usage.has("completion_tokens")) completionTokens = usage.get("completion_tokens").asInt();
                    if (usage.has("total_tokens")) totalTokens = usage.get("total_tokens").asInt();
                }

                return LlmResponse.builder()
                        .content(content)
                        .model(model)
                        .promptTokens(promptTokens)
                        .completionTokens(completionTokens)
                        .totalTokens(totalTokens)
                        .finishReason(finishReason)
                        .latencyMs(System.currentTimeMillis() - startTime)
                        .build();
            }

        } catch (IOException e) {
            log.error("DeepSeek API error: {}", e.getMessage());
            throw new RuntimeException("DeepSeek API error: " + e.getMessage());
        }
    }

    @Override
    public Flux<String> streamChat(List<LlmMessage> messages, LlmParams params) {
        String effectiveApiKey = getEffectiveApiKey(params);
        String effectiveBaseUrl = defaultBaseUrl;
        
        return Flux.create(sink -> {
            try {
                String model = params.getModel() != null ? params.getModel() : getDefaultModel();
                String requestBody = buildRequestBody(model, messages, params, true);

                Request request = new Request.Builder()
                        .url(effectiveBaseUrl + "/chat/completions")
                        .header("Authorization", "Bearer " + effectiveApiKey)
                        .header("Accept", "text/event-stream")
                        .post(RequestBody.create(requestBody, JSON))
                        .build();

                client.newCall(request).enqueue(new Callback() {
                    @Override
                    public void onFailure(Call call, IOException e) {
                        sink.error(e);
                    }

                    @Override
                    public void onResponse(Call call, Response response) throws IOException {
                        try (ResponseBody body = response.body()) {
                            if (!response.isSuccessful()) {
                                sink.error(new RuntimeException("DeepSeek API error: " + response.code()));
                                return;
                            }

                            if (body != null) {
                                try (java.io.BufferedReader reader = new java.io.BufferedReader(
                                        new java.io.InputStreamReader(body.byteStream(), java.nio.charset.StandardCharsets.UTF_8))) {
                                    String line;
                                    while ((line = reader.readLine()) != null) {
                                        if (line.startsWith("data: ")) {
                                            String data = line.substring(6);
                                            if ("[DONE]".equals(data)) {
                                                sink.complete();
                                                return;
                                            }
                                            try {
                                                JsonNode root = objectMapper.readTree(data);
                                                JsonNode choices = root.get("choices");
                                                if (choices != null && choices.size() > 0) {
                                                    JsonNode delta = choices.get(0).get("delta");
                                                    if (delta != null && delta.has("content") && !delta.get("content").isNull()) {
                                                        String content = delta.get("content").asText();
                                                        sink.next(content);
                                                    }
                                                }
                                            } catch (Exception e) {
                                                log.warn("Failed to parse SSE data: {}", data);
                                            }
                                        }
                                    }
                                }
                                sink.complete();
                            }
                        }
                    }
                });
            } catch (Exception e) {
                sink.error(e);
            }
        });
    }

    private String buildRequestBody(String model, List<LlmMessage> messages, LlmParams params, boolean stream) throws IOException {
        StringBuilder sb = new StringBuilder();
        sb.append("{");
        sb.append("\"model\":\"").append(model).append("\",");
        sb.append("\"stream\":").append(stream).append(",");
        sb.append("\"messages\":[");

        if (params.getSystemPrompt() != null && !params.getSystemPrompt().isEmpty()) {
            sb.append("{\"role\":\"system\",\"content\":\"")
                    .append(escapeJson(params.getSystemPrompt()))
                    .append("\"},");
        }

        String messageList = messages.stream()
                .map(m -> "{\"role\":\"" + m.getRole() + "\",\"content\":\"" + escapeJson(m.getContent()) + "\"}")
                .collect(Collectors.joining(","));
        sb.append(messageList);

        sb.append("]");

        if (params.getTemperature() != null) {
            sb.append(",\"temperature\":").append(params.getTemperature());
        }
        if (params.getTopP() != null) {
            sb.append(",\"top_p\":").append(params.getTopP());
        }
        if (params.getMaxTokens() != null) {
            sb.append(",\"max_tokens\":").append(params.getMaxTokens());
        }

        sb.append("}");
        return sb.toString();
    }

    private String escapeJson(String text) {
        if (text == null) return "";
        return text.replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\n", "\\n")
                .replace("\r", "\\r")
                .replace("\t", "\\t");
    }

    @Override
    public List<String> getSupportedModels() {
        return Arrays.asList(
                "deepseek-chat",
                "deepseek-reasoner"
        );
    }

    @Override
    public String getDefaultModel() {
        return "deepseek-chat";
    }

    @Override
    public String getProvider() {
        return "deepseek";
    }
}
