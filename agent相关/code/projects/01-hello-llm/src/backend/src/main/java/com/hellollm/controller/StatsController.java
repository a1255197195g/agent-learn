package com.hellollm.controller;

import com.hellollm.common.Result;
import com.hellollm.model.dto.response.CostStatsResponse;
import com.hellollm.model.dto.response.TokenStatsResponse;
import com.hellollm.service.StatsService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.Map;

@RestController
@RequestMapping("/v1/stats")
@Tag(name = "统计", description = "使用统计接口")
public class StatsController {

    private final StatsService statsService;

    public StatsController(StatsService statsService) {
        this.statsService = statsService;
    }

    @GetMapping("/tokens")
    @Operation(summary = "Token使用统计")
    public Result<TokenStatsResponse> getTokenStats(
            @RequestParam @DateTimeFormat(pattern = "yyyy-MM-dd") LocalDate startDate,
            @RequestParam @DateTimeFormat(pattern = "yyyy-MM-dd") LocalDate endDate,
            @RequestParam(required = false, defaultValue = "day") String groupBy,
            Authentication authentication) {
        Long userId = getUserId(authentication);
        TokenStatsResponse response = statsService.getTokenStats(userId, startDate, endDate, groupBy);
        return Result.success(response);
    }

    @GetMapping("/cost")
    @Operation(summary = "费用统计")
    public Result<CostStatsResponse> getCostStats(
            @RequestParam @DateTimeFormat(pattern = "yyyy-MM-dd") LocalDate startDate,
            @RequestParam @DateTimeFormat(pattern = "yyyy-MM-dd") LocalDate endDate,
            Authentication authentication) {
        Long userId = getUserId(authentication);
        CostStatsResponse response = statsService.getCostStats(userId, startDate, endDate);
        return Result.success(response);
    }

    private Long getUserId(Authentication authentication) {
        Map<String, Object> principal = (Map<String, Object>) authentication.getPrincipal();
        return (Long) principal.get("userId");
    }
}
