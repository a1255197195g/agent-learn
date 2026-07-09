package com.hellollm.controller;

import com.hellollm.common.Result;
import com.hellollm.model.dto.request.UpdateSettingsRequest;
import com.hellollm.model.dto.response.SettingsResponse;
import com.hellollm.service.SettingsService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/v1/settings")
@Tag(name = "设置", description = "用户设置接口")
public class SettingsController {

    private final SettingsService settingsService;

    public SettingsController(SettingsService settingsService) {
        this.settingsService = settingsService;
    }

    @GetMapping
    @Operation(summary = "获取用户设置")
    public Result<SettingsResponse> getSettings(Authentication authentication) {
        Long userId = getUserId(authentication);
        SettingsResponse response = settingsService.getSettings(userId);
        return Result.success(response);
    }

    @PutMapping
    @Operation(summary = "更新用户设置")
    public Result<Void> updateSettings(
            @RequestBody UpdateSettingsRequest request,
            Authentication authentication) {
        Long userId = getUserId(authentication);
        settingsService.updateSettings(userId, request);
        return Result.success();
    }

    private Long getUserId(Authentication authentication) {
        Map<String, Object> principal = (Map<String, Object>) authentication.getPrincipal();
        return (Long) principal.get("userId");
    }
}
