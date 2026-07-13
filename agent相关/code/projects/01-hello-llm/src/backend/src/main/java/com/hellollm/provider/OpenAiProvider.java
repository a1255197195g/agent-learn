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
import java.util.stream.Collectors;

@Component
public class OpenAiProvider implements LlmProvider {

    private static final Logger log = LoggerFactory.getLogger(OpenAiProvider.class);
    private static final MediaType JSON = MediaType.get("application/json; charset=utf-8");

    private final OkHttpClient client;
    private final ObjectMapper objectMapper;
    private final String apiKey;
    private final String baseUrl;

    public OpenAiProvider(
            @Value("${hello-llm.llm.openai.api-key:}") String apiKey,
            @Value("${hello-llm.llm.openai.base-url:https://api.openai.com/v1}") String baseUrl,
            @Value("${hello-llm.llm.openai.timeout:120000}") long timeout) {
        this.apiKey = apiKey;
        this.baseUrl = baseUrl;

        this.client = new OkHttpClient.Builder()
                .connectTimeout(Duration.ofMillis(timeout))
                .readTimeout(Duration.ofMillis(timeout))
                .writeTimeout(Duration.ofMillis(timeout))
                .build();

        this.objectMapper = new ObjectMapper();
    }

    @Override
    public LlmResponse chat(List<LlmMessage> messages, LlmParams params) {
        long startTime = System.currentTimeMillis();

        try {
            String model = params.getModel() != null ? params.getModel() : getDefaultModel();

            String requestBody = buildRequestBody(model, messages, params, false);

            Request request = new Request.Builder()
                    .url(baseUrl + "/chat/completions")
                    .header("Authorization", "Bearer " + apiKey)
                    .post(RequestBody.create(requestBody, JSON))
                    .build();

            try (Response response = client.newCall(request).execute()) {
                String responseBody = response.body().string();

                if (!response.isSuccessful()) {
                    log.error("OpenAI API error: {} - {}", response.code(), responseBody);
                    throw new RuntimeException("OpenAI API error: " + response.code());
                }

                JsonNode root = objectMapper.readTree(responseBody);
                JsonNode choices = root.get("choices");

                String content = "";
                String finishReason = "stop";

                if (choices != null && choices.size() > 0) {
                    JsonNode choice = choices.get(0);
                    JsonNode message = choice.get("message");
                    if (message != null && message.has("content")) {
                        content = message.get("content").asText();
                    }
                    if (choice.has("finish_reason")) {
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
            log.error("OpenAI API error: {}", e.getMessage());
            throw new RuntimeException("OpenAI API error: " + e.getMessage());
        }
    }

    @Override
    public Flux<String> streamChat(List<LlmMessage> messages, LlmParams params) {
        return Flux.create(sink -> {
            try {
                String model = params.getModel() != null ? params.getModel() : getDefaultModel();
                String requestBody = buildRequestBody(model, messages, params, true);

                Request request = new Request.Builder()
                        .url(baseUrl + "/chat/completions")
                        .header("Authorization", "Bearer " + apiKey)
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
                                sink.error(new RuntimeException("OpenAI API error: " + response.code()));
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

        // Add system prompt if present
        if (params.getSystemPrompt() != null && !params.getSystemPrompt().isEmpty()) {
            sb.append("{\"role\":\"system\",\"content\":\"").append(escapeJson(params.getSystemPrompt())).append("\"},");
        }

        // Add messages
        String messageList = messages.stream()
                .map(m -> "{\"role\":\"" + m.getRole() + "\",\"content\":\"" + escapeJson(m.getContent()) + "\"}")
                .collect(Collectors.joining(","));
        sb.append(messageList);

        sb.append("]");

        // Add optional parameters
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
                "gpt-3.5-turbo",
                "gpt-4",
                "gpt-4-turbo",
                "gpt-4o"
        );
    }

    @Override
    public String getDefaultModel() {
        return "gpt-3.5-turbo";
    }

    @Override
    public String getProvider() {
        return "openai";
    }
}
