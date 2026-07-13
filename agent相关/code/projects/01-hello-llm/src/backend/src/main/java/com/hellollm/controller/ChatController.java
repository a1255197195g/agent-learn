package com.hellollm.controller;

import com.hellollm.model.dto.request.ChatRequest;
import com.hellollm.model.dto.response.ConversationListResponse;
import com.hellollm.repository.MessageRepository;
import com.hellollm.service.ChatService;
import com.hellollm.service.ConversationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.MediaType;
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
    public com.hellollm.common.Result<com.hellollm.model.dto.response.ChatResponse> chat(
            @Valid @RequestBody ChatRequest request,
            Authentication authentication) {
        String username = getUsername(authentication);
        var response = chatService.chat(username, request);
        return com.hellollm.common.Result.success(response);
    }

    @GetMapping(value = "/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    @Operation(summary = "流式发送消息")
    public Flux<String> chatStream(
            @RequestParam(required = false) String conversationId,
            @RequestParam String content,
            @RequestParam(required = false) String model,
            @RequestParam(required = false) Double temperature,
            @RequestParam(required = false) Double topP,
            @RequestParam(required = false) Integer maxTokens,
            @RequestParam(required = false) String systemPrompt,
            Authentication authentication) {
        String username = getUsername(authentication);
        
        ChatRequest request = new ChatRequest();
        request.setConversationId(conversationId);
        request.setContent(content);
        request.setModel(model);
        request.setTemperature(temperature != null ? java.math.BigDecimal.valueOf(temperature) : null);
        request.setTopP(topP != null ? java.math.BigDecimal.valueOf(topP) : null);
        request.setMaxTokens(maxTokens);
        request.setSystemPrompt(systemPrompt);
        
        return chatService.chatStream(username, request);
    }

    @DeleteMapping("/messages/{messageUuid}")
    @Operation(summary = "删除一条用户消息及其对应回复")
    public com.hellollm.common.Result<Void> deleteMessage(
            @PathVariable String messageUuid,
            Authentication authentication) {
        String username = getUsername(authentication);
        chatService.deleteMessagePair(username, messageUuid);
        return com.hellollm.common.Result.success();
    }

    @GetMapping("/conversations/{conversationId}/messages")
    @Operation(summary = "获取消息历史")
    public com.hellollm.common.Result<ConversationListResponse> getMessages(
            @PathVariable String conversationId,
            @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer size,
            Authentication authentication) {
        String username = getUsername(authentication);
        var conversation = conversationService.getConversationDetail(username, conversationId);

        List<ConversationListResponse.ConversationItem> messages = conversation.getMessages().stream()
                .map(m -> ConversationListResponse.ConversationItem.builder()
                        .id(m.getId())
                        .lastMessage(m.getContent())
                        .build())
                .collect(Collectors.toList());

        return com.hellollm.common.Result.success(ConversationListResponse.builder()
                .total((long) messages.size())
                .current(page != null ? page : 1)
                .size(size != null ? size : 50)
                .list(messages)
                .build());
    }

    private String getUsername(Authentication authentication) {
        Map<String, Object> principal = (Map<String, Object>) authentication.getPrincipal();
        return (String) principal.get("username");
    }
}
