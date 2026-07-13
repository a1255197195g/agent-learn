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
        String username = getUsername(authentication);
        SettingsResponse response = settingsService.getSettings(username);
        return Result.success(response);
    }

    @PutMapping
    @Operation(summary = "更新用户设置")
    public Result<Void> updateSettings(
            @RequestBody UpdateSettingsRequest request,
            Authentication authentication) {
        String username = getUsername(authentication);
        settingsService.updateSettings(username, request);
        return Result.success();
    }

    private String getUsername(Authentication authentication) {
        Map<String, Object> principal = (Map<String, Object>) authentication.getPrincipal();
        return (String) principal.get("username");
    }
}
