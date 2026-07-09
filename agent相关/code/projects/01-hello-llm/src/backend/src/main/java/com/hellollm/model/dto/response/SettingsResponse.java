package com.hellollm.model.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.Map;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SettingsResponse {

    private String defaultModel;
    private BigDecimal defaultTemperature;
    private BigDecimal defaultTopP;
    private Integer defaultMaxTokens;
    private Map<String, String> apiKeys;
}
