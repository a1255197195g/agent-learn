package com.hellollm.provider;

import com.theokanning.openai.client.OpenAiApi;
import com.theokanning.openai.client.OpenAiClient;
import com.theokanning.openai.service.OpenAiService;
import com.theokanning.openai.chat.ChatCompletionRequest;
import com.theokanning.openai.chat.ChatCompletionChoice;
import com.theokanning.openai.chat.ChatMessage;
import com.theokanning.openai.chat.ChatMessageRole;
import okhttp3.OkHttpClient;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import retrofit2.HttpException;
import reactor.core.publisher.Flux;

import java.time.Duration;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

@Component
public class OpenAiProvider implements LlmProvider {

    private static final Logger log = LoggerFactory.getLogger(OpenAiProvider.class);

    private final OpenAiService openAiService;
    private final String apiKey;

    public OpenAiProvider(
            @Value("${hello-llm.llm.openai.api-key:}") String apiKey,
            @Value("${hello-llm.llm.openai.timeout:120000}") long timeout) {
        this.apiKey = apiKey;

        OkHttpClient client = new OkHttpClient.Builder()
                .connectTimeout(Duration.ofMillis(timeout))
                .readTimeout(Duration.ofMillis(timeout))
                .writeTimeout(Duration.ofMillis(timeout))
                .build();

        OpenAiApi api = OpenAiService.buildClient(OpenAiApi.builder()
                .apiKey(apiKey)
                .build(), client);

        this.openAiService = new OpenAiService(api);
    }

    @Override
    public LlmResponse chat(List<LlmMessage> messages, LlmParams params) {
        long startTime = System.currentTimeMillis();

        try {
            ChatCompletionRequest request = ChatCompletionRequest.builder()
                    .model(params.getModel() != null ? params.getModel() : getDefaultModel())
                    .messages(convertMessages(messages, params.getSystemPrompt()))
                    .temperature(params.getTemperature() != null ? params.getTemperature().floatValue() : 0.7f)
                    .topP(params.getTopP() != null ? params.getTopP().floatValue() : 1.0f)
                    .maxTokens(params.getMaxTokens() != null ? params.getMaxTokens() : 4096)
                    .build();

            List<ChatCompletionChoice> choices = openAiService.createChatCompletion(request)
                    .getChoices();

            if (choices == null || choices.isEmpty()) {
                return LlmResponse.builder()
                        .content("")
                        .model(params.getModel())
                        .finishReason("stop")
                        .latencyMs(System.currentTimeMillis() - startTime)
                        .build();
            }

            ChatCompletionChoice choice = choices.get(0);
            com.theokanning.openai.Usage usage = choice.getMessage();

            return LlmResponse.builder()
                    .content(choice.getMessage().getContent())
                    .model(request.getModel())
                    .promptTokens(0)
                    .completionTokens(0)
                    .totalTokens(0)
                    .finishReason(choice.getFinishReason())
                    .latencyMs(System.currentTimeMillis() - startTime)
                    .build();

        } catch (HttpException e) {
            log.error("OpenAI API error: {}", e.getMessage());
            throw new RuntimeException("OpenAI API error: " + e.getMessage());
        }
    }

    @Override
    public Flux<String> streamChat(List<LlmMessage> messages, LlmParams params) {
        return Flux.create(sink -> {
            try {
                ChatCompletionRequest request = ChatCompletionRequest.builder()
                        .model(params.getModel() != null ? params.getModel() : getDefaultModel())
                        .messages(convertMessages(messages, params.getSystemPrompt()))
                        .temperature(params.getTemperature() != null ? params.getTemperature().floatValue() : 0.7f)
                        .topP(params.getTopP() != null ? params.getTopP().floatValue() : 1.0f)
                        .maxTokens(params.getMaxTokens() != null ? params.getMaxTokens() : 4096)
                        .stream(true)
                        .build();

                openAiService.streamChatCompletion(request)
                        .doOnError(e -> sink.error(e))
                        .doOnComplete(sink::complete)
                        .subscribe(
                                chunk -> {
                                    if (chunk.getChoices() != null && !chunk.getChoices().isEmpty()) {
                                        String content = chunk.getChoices().get(0).getDelta().getContent();
                                        if (content != null && !content.isEmpty()) {
                                            sink.next(content);
                                        }
                                    }
                                },
                                sink::error
                        );
            } catch (Exception e) {
                sink.error(e);
            }
        });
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

    private List<ChatMessage> convertMessages(List<LlmMessage> messages, String systemPrompt) {
        List<ChatMessage> chatMessages = messages.stream()
                .map(m -> new ChatMessage(
                        ChatMessageRole.valueOf(m.getRole().toUpperCase()).value(),
                        m.getContent()))
                .collect(Collectors.toList());

        if (systemPrompt != null && !systemPrompt.isEmpty()) {
            chatMessages.add(0, new ChatMessage(ChatMessageRole.system.value(), systemPrompt));
        }

        return chatMessages;
    }
}
