package com.hellollm.controller;

import com.hellollm.common.Result;
import com.hellollm.model.dto.request.ChatRequest;
import com.hellollm.model.dto.response.ChatResponse;
import com.hellollm.model.dto.response.ConversationListResponse;
import com.hellollm.model.entity.Message;
import com.hellollm.repository.MessageRepository;
import com.hellollm.service.ChatService;
import com.hellollm.service.ConversationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Flux;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/v1/chat")
@Tag(name = "聊天", description = "聊天对话接口")
public class ChatController {

    private final ChatService chatService;
    private final ConversationService conversationService;
    private final MessageRepository messageRepository;

    public ChatController(ChatService chatService, ConversationService conversationService,
                         MessageRepository messageRepository) {
        this.chatService = chatService;
        this.conversationService = conversationService;
        this.messageRepository = messageRepository;
    }

    @PostMapping
    @Operation(summary = "发送消息")
    public Result<ChatResponse> chat(
            @Valid @RequestBody ChatRequest request,
            Authentication authentication) {
        Long userId = getUserId(authentication);
        ChatResponse response = chatService.chat(userId, request);
        return Result.success(response);
    }

    @GetMapping("/conversations/{conversationId}/messages")
    @Operation(summary = "获取消息历史")
    public Result<ConversationListResponse> getMessages(
            @PathVariable String conversationId,
            @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer size,
            Authentication authentication) {
        Long userId = getUserId(authentication);
        var conversation = conversationService.getConversationDetail(userId, conversationId);

        List<ConversationListResponse.ConversationItem> messages = conversation.getMessages().stream()
                .map(m -> ConversationListResponse.ConversationItem.builder()
                        .id(m.getId())
                        .lastMessage(m.getContent())
                        .build())
                .collect(Collectors.toList());

        return Result.success(ConversationListResponse.builder()
                .total((long) messages.size())
                .current(page != null ? page : 1)
                .size(size != null ? size : 50)
                .list(messages)
                .build());
    }

    private Long getUserId(Authentication authentication) {
        Map<String, Object> principal = (Map<String, Object>) authentication.getPrincipal();
        return (Long) principal.get("userId");
    }
}
