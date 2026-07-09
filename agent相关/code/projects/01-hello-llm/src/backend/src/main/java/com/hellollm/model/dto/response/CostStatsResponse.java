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
public class CostStatsResponse {

    private BigDecimal totalCost;
    private String currency;
    private Map<String, BigDecimal> byModel;
    private Map<String, BigDecimal> byProvider;
}
