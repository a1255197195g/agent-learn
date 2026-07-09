package com.hellollm.service;

import com.hellollm.model.dto.response.TokenStatsResponse;
import com.hellollm.model.dto.response.CostStatsResponse;
import com.hellollm.model.enums.ModelEnum;
import com.hellollm.model.enums.ProviderEnum;
import com.hellollm.repository.ApiLogRepository;
import com.hellollm.model.entity.ApiLog;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class StatsService {

    private final ApiLogRepository apiLogRepository;

    public StatsService(ApiLogRepository apiLogRepository) {
        this.apiLogRepository = apiLogRepository;
    }

    public TokenStatsResponse getTokenStats(Long userId, LocalDate startDate, LocalDate endDate, String groupBy) {
        LocalDateTime startDateTime = startDate.atStartOfDay();
        LocalDateTime endDateTime = endDate.plusDays(1).atStartOfDay();

        QueryWrapper<ApiLog> queryWrapper = new QueryWrapper<>();
        queryWrapper.eq("user_id", userId);
        queryWrapper.between("created_at", startDateTime, endDateTime);
        List<ApiLog> logs = apiLogRepository.selectList(queryWrapper);

        int totalPromptTokens = logs.stream().mapToInt(l -> l.getRequestTokens() != null ? l.getRequestTokens() : 0).sum();
        int totalCompletionTokens = logs.stream().mapToInt(l -> l.getResponseTokens() != null ? l.getResponseTokens() : 0).sum();

        Map<String, Integer> byModel = logs.stream()
                .collect(Collectors.groupingBy(
                        ApiLog::getModel,
                        Collectors.summingInt(l -> (l.getRequestTokens() != null ? l.getRequestTokens() : 0) +
                                (l.getResponseTokens() != null ? l.getResponseTokens() : 0))
                ));

        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd");
        List<TokenStatsResponse.DailyToken> byDay = logs.stream()
                .collect(Collectors.groupingBy(
                        l -> l.getCreatedAt().format(formatter),
                        Collectors.summingInt(l -> (l.getRequestTokens() != null ? l.getRequestTokens() : 0) +
                                (l.getResponseTokens() != null ? l.getResponseTokens() : 0))
                ))
                .entrySet().stream()
                .sorted(Map.Entry.comparingByKey())
                .map(e -> TokenStatsResponse.DailyToken.builder()
                        .date(e.getKey())
                        .tokens(e.getValue())
                        .build())
                .collect(Collectors.toList());

        return TokenStatsResponse.builder()
                .total(TokenStatsResponse.TokenTotal.builder()
                        .promptTokens(totalPromptTokens)
                        .completionTokens(totalCompletionTokens)
                        .totalTokens(totalPromptTokens + totalCompletionTokens)
                        .build())
                .byModel(byModel)
                .byDay(byDay)
                .build();
    }

    public CostStatsResponse getCostStats(Long userId, LocalDate startDate, LocalDate endDate) {
        LocalDateTime startDateTime = startDate.atStartOfDay();
        LocalDateTime endDateTime = endDate.plusDays(1).atStartOfDay();

        QueryWrapper<ApiLog> queryWrapper = new QueryWrapper<>();
        queryWrapper.eq("user_id", userId);
        queryWrapper.between("created_at", startDateTime, endDateTime);
        List<ApiLog> logs = apiLogRepository.selectList(queryWrapper);

        BigDecimal totalCost = BigDecimal.ZERO;
        Map<String, BigDecimal> byModel = new HashMap<>();
        Map<String, BigDecimal> byProvider = new HashMap<>();

        for (ApiLog log : logs) {
            try {
                ModelEnum modelEnum = ModelEnum.fromCodeOrDefault(log.getModel(), ModelEnum.GPT_3_5_TURBO);
                double cost = modelEnum.calculateCost(
                        log.getRequestTokens() != null ? log.getRequestTokens() : 0,
                        log.getResponseTokens() != null ? log.getResponseTokens() : 0
                );
                BigDecimal costBD = BigDecimal.valueOf(cost).setScale(6, RoundingMode.HALF_UP);
                totalCost = totalCost.add(costBD);

                byModel.merge(log.getModel(), costBD, BigDecimal::add);

                ProviderEnum provider = ProviderEnum.fromModel(log.getModel());
                byProvider.merge(provider.getCode(), costBD, BigDecimal::add);
            } catch (Exception e) {
                // Ignore unknown models
            }
        }

        return CostStatsResponse.builder()
                .totalCost(totalCost.setScale(2, RoundingMode.HALF_UP))
                .currency("USD")
                .byModel(byModel)
                .byProvider(byProvider)
                .build();
    }
}
