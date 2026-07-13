package com.hellollm.service;

import com.hellollm.model.dto.request.UpdateSettingsRequest;
import com.hellollm.model.dto.response.SettingsResponse;
import com.hellollm.model.entity.User;
import com.hellollm.repository.UserRepository;
import com.hellollm.common.ResultCode;
import com.hellollm.exception.BusinessException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

@Service
public class SettingsService {

    private final UserRepository userRepository;

    public SettingsService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    public SettingsResponse getSettings(String username) {
        User user = userRepository.findByUsername(username);
        if (user == null) {
            throw new BusinessException(ResultCode.USER_NOT_EXIST);
        }

        Map<String, String> apiKeys = new HashMap<>();
        apiKeys.put("openai", maskApiKey(user.getOpenaiApiKey()));
        apiKeys.put("anthropic", maskApiKey(user.getAnthropicApiKey()));
        apiKeys.put("dashscope", maskApiKey(user.getDashscopeApiKey()));
        apiKeys.put("deepseek", maskApiKey(user.getDeepseekApiKey()));

        return SettingsResponse.builder()
                .defaultModel(user.getDefaultModel() != null ? user.getDefaultModel() : "gpt-3.5-turbo")
                .defaultTemperature(user.getDefaultTemperature())
                .defaultMaxTokens(null)
                .apiKeys(apiKeys)
                .build();
    }

    @Transactional
    public void updateSettings(String username, UpdateSettingsRequest request) {
        User user = userRepository.findByUsername(username);
        if (user == null) {
            throw new BusinessException(ResultCode.USER_NOT_EXIST);
        }

        if (request.getDefaultModel() != null) {
            user.setDefaultModel(request.getDefaultModel());
        }
        if (request.getDefaultTemperature() != null) {
            user.setDefaultTemperature(request.getDefaultTemperature());
        }
        if (request.getApiKeys() != null) {
            String openaiKey = request.getApiKeys().get("openai");
            String anthropicKey = request.getApiKeys().get("anthropic");
            String dashscopeKey = request.getApiKeys().get("dashscope");
            String deepseekKey = request.getApiKeys().get("deepseek");

            if (openaiKey != null && !openaiKey.isEmpty()) {
                user.setOpenaiApiKey(openaiKey);
            }
            if (anthropicKey != null && !anthropicKey.isEmpty()) {
                user.setAnthropicApiKey(anthropicKey);
            }
            if (dashscopeKey != null && !dashscopeKey.isEmpty()) {
                user.setDashscopeApiKey(dashscopeKey);
            }
            if (deepseekKey != null && !deepseekKey.isEmpty()) {
                user.setDeepseekApiKey(deepseekKey);
            }
        }

        user.setUpdatedAt(LocalDateTime.now());
        userRepository.updateSettingsByUsername(
            username,
            user.getDefaultModel(),
            user.getDefaultTemperature(),
            user.getOpenaiApiKey(),
            user.getAnthropicApiKey(),
            user.getDashscopeApiKey(),
            user.getDeepseekApiKey()
        );
    }

    private String maskApiKey(String apiKey) {
        if (apiKey == null || apiKey.isEmpty()) {
            return null;
        }
        if (apiKey.length() <= 10) {
            return apiKey.substring(0, 3) + "****";
        }
        return apiKey.substring(0, 6) + "****" + apiKey.substring(apiKey.length() - 4);
    }
}
