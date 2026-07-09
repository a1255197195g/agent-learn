package com.hellollm.model.dto.request;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class UpdateConversationRequest {

    private String title;

    private String systemPrompt;

    private String model;

    private BigDecimal temperature;

    private BigDecimal topP;

    private Integer maxTokens;

    private Boolean isPinned;
}
