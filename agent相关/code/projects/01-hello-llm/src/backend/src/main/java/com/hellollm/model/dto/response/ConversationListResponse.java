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
public class ConversationListResponse {

    private Long total;
    private Integer current;
    private Integer size;
    private List<ConversationItem> list;

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class ConversationItem {
        private String id;
        private String title;
        private String currentModel;
        private BigDecimal currentTemperature;
        private Integer messageCount;
        private Integer totalTokens;
        private Boolean isPinned;
        private LocalDateTime createdAt;
        private LocalDateTime updatedAt;
        private String lastMessage;
    }
}
