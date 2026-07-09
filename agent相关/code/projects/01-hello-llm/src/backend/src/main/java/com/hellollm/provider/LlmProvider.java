package com.hellollm.provider;

import reactor.core.publisher.Flux;

import java.util.List;

public interface LlmProvider {

    LlmResponse chat(List<LlmMessage> messages, LlmParams params);

    Flux<String> streamChat(List<LlmMessage> messages, LlmParams params);

    List<String> getSupportedModels();

    String getDefaultModel();

    String getProvider();
}
