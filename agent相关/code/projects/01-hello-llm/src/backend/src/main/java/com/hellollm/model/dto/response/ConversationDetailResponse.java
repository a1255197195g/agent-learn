package com.hellollm.model.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ConversationDetailResponse {

    private String id;
    private String title;
    private String systemPrompt;
    private String currentModel;
    private BigDecimal currentTemperature;
    private BigDecimal currentTopP;
    private Integer currentMaxTokens;
    private Integer messageCount;
    private Integer totalTokens;
    private Boolean isPinned;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private List<MessageItem> messages;

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class MessageItem {
        private String id;
        private String role;
        private String content;
        private String model;
        private BigDecimal temperature;
        private Integer promptTokens;
        private Integer completionTokens;
        private Integer totalTokens;
        private LocalDateTime createdAt;
    }
}
