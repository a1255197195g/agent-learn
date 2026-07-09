package com.hellollm.model.dto.request;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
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
public class UpdateSettingsRequest {

    private String defaultModel;

    @Min(value = 0, message = "温度最小值为0")
    @Max(value = 2, message = "温度最大值为2")
    private BigDecimal defaultTemperature;

    @Min(value = 0, message = "top_p最小值为0")
    @Max(value = 1, message = "top_p最大值为1")
    private BigDecimal defaultTopP;

    private Integer defaultMaxTokens;

    private Map<String, String> apiKeys;
}
