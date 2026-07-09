package com.hellollm.model.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ConversationResponse {

    private String id;
    private String title;
    private String currentModel;
    private BigDecimal currentTemperature;
    private BigDecimal currentTopP;
    private Integer currentMaxTokens;
    private Boolean isPinned;
    private LocalDateTime createdAt;
}
