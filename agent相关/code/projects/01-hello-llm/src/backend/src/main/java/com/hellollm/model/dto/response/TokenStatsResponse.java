package com.hellollm.model.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.Map;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class TokenStatsResponse {

    private TokenTotal total;
    private Map<String, Integer> byModel;
    private List<DailyToken> byDay;

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class TokenTotal {
        private Integer promptTokens;
        private Integer completionTokens;
        private Integer totalTokens;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class DailyToken {
        private String date;
        private Integer tokens;
    }
}
