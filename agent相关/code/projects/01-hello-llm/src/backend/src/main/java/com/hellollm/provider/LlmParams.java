package com.hellollm.provider;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class LlmParams {

    private String model;
    private BigDecimal temperature;
    private BigDecimal topP;
    private Integer maxTokens;
    private String systemPrompt;
    private String apiKey;

    public static LlmParamsBuilder builder() {
        return new LlmParamsBuilder();
    }

    public static LlmParams of(String model, BigDecimal temperature, BigDecimal topP, Integer maxTokens) {
        return LlmParams.builder()
                .model(model)
                .temperature(temperature)
                .topP(topP)
                .maxTokens(maxTokens)
                .build();
    }
}
