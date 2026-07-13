package com.hellollm.controller;

import com.hellollm.common.Result;
import com.hellollm.model.dto.request.CreateConversationRequest;
import com.hellollm.model.dto.request.UpdateConversationRequest;
import com.hellollm.model.dto.response.ConversationDetailResponse;
import com.hellollm.model.dto.response.ConversationListResponse;
import com.hellollm.model.dto.response.ConversationResponse;
import com.hellollm.service.ConversationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/v1/conversations")
@Tag(name = "会话", description = "对话会话管理接口")
public class ConversationController {

    private final ConversationService conversationService;

    public ConversationController(ConversationService conversationService) {
        this.conversationService = conversationService;
    }

    @PostMapping
    @Operation(summary = "创建会话")
    public Result<ConversationResponse> createConversation(
            @RequestBody CreateConversationRequest request,
            Authentication authentication) {
        String username = getUsername(authentication);
        ConversationResponse response = conversationService.createConversation(username, request);
        return Result.success(response);
    }

    @GetMapping
    @Operation(summary = "获取会话列表")
    public Result<ConversationListResponse> getConversationList(
            @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer size,
            @RequestParam(required = false) Integer status,
            Authentication authentication) {
        String username = getUsername(authentication);
        ConversationListResponse response = conversationService.getConversationList(username, page, size, status);
        return Result.success(response);
    }

    @GetMapping("/{conversationId}")
    @Operation(summary = "获取会话详情")
    public Result<ConversationDetailResponse> getConversationDetail(
            @PathVariable String conversationId,
            Authentication authentication) {
        String username = getUsername(authentication);
        ConversationDetailResponse response = conversationService.getConversationDetail(username, conversationId);
        return Result.success(response);
    }

    @PutMapping("/{conversationId}")
    @Operation(summary = "更新会话")
    public Result<ConversationResponse> updateConversation(
            @PathVariable String conversationId,
            @RequestBody UpdateConversationRequest request,
            Authentication authentication) {
        String username = getUsername(authentication);
        ConversationResponse response = conversationService.updateConversation(username, conversationId, request);
        return Result.success(response);
    }

    @DeleteMapping("/{conversationId}")
    @Operation(summary = "删除会话")
    public Result<Void> deleteConversation(
            @PathVariable String conversationId,
            Authentication authentication) {
        String username = getUsername(authentication);
        conversationService.deleteConversation(username, conversationId);
        return Result.success();
    }

    private String getUsername(Authentication authentication) {
        Map<String, Object> principal = (Map<String, Object>) authentication.getPrincipal();
        return (String) principal.get("username");
    }
}
