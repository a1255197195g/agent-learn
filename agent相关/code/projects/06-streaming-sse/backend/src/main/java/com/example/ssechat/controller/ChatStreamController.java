package com.example.ssechat.controller;

import com.example.ssechat.assistant.ChatAssistant;
import com.example.ssechat.dto.ChatEventData;
import com.example.ssechat.dto.ChatStreamRequest;
import com.example.ssechat.dto.SessionIdentityContext;
import com.example.ssechat.dto.StopRequest;
import com.example.ssechat.service.ChatHistoryService;
import com.example.ssechat.service.ChatStreamRegistry;
import com.example.ssechat.service.TitleGenerationService;
import com.example.ssechat.util.SessionIdentityHolder;
import com.fasterxml.jackson.databind.ObjectMapper;
import dev.langchain4j.service.TokenStream;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * 流式对话 Controller。
 * 使用 SseEmitter 异步推送，配合 LangChain4j 的 TokenStream 回调，
 * 将文本片段/工具调用/结束事件统一封装为 ChatEventData（JSON）下发前端。
 */
@RestController
@RequestMapping("/api/chat")
@RequiredArgsConstructor
@Slf4j
public class ChatStreamController {

    private final ChatAssistant chatAssistant;
    private final ChatHistoryService chatHistoryService;
    private final TitleGenerationService titleGenerationService;
    private final ChatStreamRegistry chatStreamRegistry;
    private final ObjectMapper objectMapper;

    @PostMapping(value = "/stream", produces = "text/event-stream;charset=UTF-8")
    public SseEmitter stream(@RequestBody ChatStreamRequest request) {
        SseEmitter emitter = new SseEmitter(0L);

        SessionIdentityContext identity = SessionIdentityHolder.get();

        // 懒创建标记：conversationId 为空表示新会话的第一轮
        boolean isFirstRound = identity.loggedIn() && request.getConversationId() == null;

        // 解析 memoryId；登录用户若无 conversationId，在此懒创建会话
        String memoryId = resolveMemoryId(identity, request);

        if (isFirstRound) {
            // 新会话已在 resolveMemoryId 中建库，推送 conversation_created 事件
            sendEvent(emitter, ChatEventData.builder()
                    .type("conversation_created")
                    .sessionId(memoryId)
                    .data(Map.of("conversationId", request.getConversationId()))
                    .build());
        }

        String messageId = UUID.randomUUID().toString();
        sendEvent(emitter, ChatEventData.builder()
                .type("message_start")
                .sessionId(memoryId)
                .data(Map.of("messageId", messageId))
                .build());

        StringBuilder fullContent = new StringBuilder();
        List<Map<String, Object>> toolTrace = new ArrayList<>();

        chatStreamRegistry.register(messageId);
        AtomicBoolean finalized = new AtomicBoolean(false);

        TokenStream tokenStream = chatAssistant.chat(memoryId, request.getMessage());

        tokenStream
            .onPartialResponse(partialText -> {
                if (chatStreamRegistry.isCancelled(messageId)) {
                    doFinalize(emitter, messageId, memoryId, request, fullContent, toolTrace,
                               identity, isFirstRound, finalized, true);
                    return;
                }
                fullContent.append(partialText);
                sendEvent(emitter, ChatEventData.builder()
                        .type("token")
                        .sessionId(memoryId)
                        .data(Map.of("content", partialText))
                        .build());
            })
            // 工具即将执行前触发（要求 LangChain4j >= 1.2.0，见文档4.4）
            .beforeToolExecution(bte -> {
                String toolName = bte.request().name();
                String arguments = bte.request().arguments();
                log.info("[SSE] beforeToolExecution fired: tool={}, args={}", toolName, arguments);
                sendEvent(emitter, ChatEventData.builder()
                        .type("tool_call")
                        .sessionId(memoryId)
                        .data(Map.of("toolName", toolName != null ? toolName : "",
                                "arguments", arguments != null ? arguments : "{}"))
                        .build());
            })
            // 工具执行完成后触发（各版本均支持）
            .onToolExecuted(toolExecution -> {
                String toolName = toolExecution.request().name();
                String arguments = toolExecution.request().arguments();
                String result = toolExecution.result();
                log.info("[SSE] onToolExecuted fired: tool={}, result={}", toolName, result);
                sendEvent(emitter, ChatEventData.builder()
                        .type("tool_result")
                        .sessionId(memoryId)
                        .data(Map.of("toolName", toolName, "result", result))
                        .build());
                toolTrace.add(Map.of("toolName", toolName, "arguments", arguments, "result", result));
            })
            // 整轮回复完全结束
            .onCompleteResponse(chatResponse -> {
                doFinalize(emitter, messageId, memoryId, request, fullContent, toolTrace,
                           identity, isFirstRound, finalized, false);
            })
            .onError(throwable -> {
                log.error("SSE 流式对话出错", throwable);
                chatStreamRegistry.remove(messageId);
                sendEvent(emitter, ChatEventData.builder()
                        .type("error")
                        .sessionId(memoryId)
                        .data(Map.of("message", throwable.getMessage() != null
                                ? throwable.getMessage() : "未知错误"))
                        .build());
                emitter.completeWithError(throwable);
            })
            .start();

        return emitter;
    }

    @PostMapping("/stop")
    public ResponseEntity<Void> stop(@RequestBody StopRequest req) {
        chatStreamRegistry.cancel(req.getMessageId());
        return ResponseEntity.ok().build();
    }

    private void doFinalize(SseEmitter emitter, String messageId, String memoryId,
                            ChatStreamRequest request, StringBuilder fullContent,
                            List<Map<String, Object>> toolTrace, SessionIdentityContext identity,
                            boolean isFirstRound, AtomicBoolean finalized, boolean truncated) {
        if (!finalized.compareAndSet(false, true)) return;
        chatStreamRegistry.remove(messageId);

        sendEvent(emitter, ChatEventData.builder()
                .type("message_end")
                .sessionId(memoryId)
                .data(Map.of("messageId", messageId,
                             "fullContent", fullContent.toString(),
                             "truncated", truncated))
                .build());

        if (!truncated && isFirstRound && request.getConversationId() != null) {
            String title = titleGenerationService.generateWithTimeout(
                    request.getMessage(), fullContent.toString());
            titleGenerationService.updateConversationTitle(request.getConversationId(), title);
            sendEvent(emitter, ChatEventData.builder()
                    .type("conversation_title_updated")
                    .sessionId(memoryId)
                    .data(Map.of("conversationId", request.getConversationId(), "title", title))
                    .build());
        }

        try { emitter.complete(); } catch (Exception ignored) {}

        if (identity.loggedIn() && request.getConversationId() != null && fullContent.length() > 0) {
            chatHistoryService.saveRoundAsync(
                    request.getConversationId(), request.getMessage(),
                    fullContent.toString(), toolTrace, truncated);
        }
    }

    private void sendEvent(SseEmitter emitter, ChatEventData event) {
        try {
            emitter.send(SseEmitter.event()
                    .data(event, MediaType.APPLICATION_JSON));
        } catch (IOException e) {
            emitter.completeWithError(e);
        }
    }

    private String resolveMemoryId(SessionIdentityContext identity, ChatStreamRequest request) {
        if (identity.loggedIn()) {
            Long conversationId = request.getConversationId();
            if (conversationId == null) {
                // 懒创建：第一条消息时才真正建库
                conversationId = chatHistoryService.createConversation(
                        identity.userId(), request.getMessage());
                request.setConversationId(conversationId);
            }
            return "user_conv:" + conversationId;
        }
        return "guest:" + identity.guestId();
    }
}
