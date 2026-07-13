package com.hellollm.service;

import com.hellollm.model.dto.request.ChatRequest;
import com.hellollm.model.dto.response.ChatResponse;
import com.hellollm.model.entity.ApiLog;
import com.hellollm.model.entity.Conversation;
import com.hellollm.model.entity.Message;
import com.hellollm.model.entity.User;
import com.hellollm.model.enums.ProviderEnum;
import com.hellollm.provider.LlmMessage;
import com.hellollm.provider.LlmParams;
import com.hellollm.provider.LlmProvider;
import com.hellollm.provider.LlmResponse;
import com.hellollm.repository.ApiLogRepository;
import com.hellollm.repository.ConversationRepository;
import com.hellollm.repository.MessageRepository;
import com.hellollm.repository.UserRepository;
import com.hellollm.common.ResultCode;
import com.hellollm.exception.BusinessException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import reactor.core.publisher.Flux;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

@Service
public class ChatService {

    private static final Logger log = LoggerFactory.getLogger(ChatService.class);

    private final UserRepository userRepository;
    private final ConversationRepository conversationRepository;
    private final MessageRepository messageRepository;
    private final ApiLogRepository apiLogRepository;
    private final Map<String, LlmProvider> providerMap = new ConcurrentHashMap<>();

    public ChatService(
            UserRepository userRepository,
            ConversationRepository conversationRepository,
            MessageRepository messageRepository,
            ApiLogRepository apiLogRepository,
            List<LlmProvider> providers) {
        this.userRepository = userRepository;
        this.conversationRepository = conversationRepository;
        this.messageRepository = messageRepository;
        this.apiLogRepository = apiLogRepository;

        providers.forEach(p -> providerMap.put(p.getProvider(), p));
    }

    @Transactional
    public ChatResponse chat(String username, ChatRequest request) {
        long startTime = System.currentTimeMillis();

        User user = userRepository.findByUsername(username);
        if (user == null) {
            throw new BusinessException(ResultCode.USER_NOT_EXIST);
        }
        
        Long userId = user.getId();

        String model = request.getModel() != null ? request.getModel() : user.getDefaultModel();
        BigDecimal temperature = request.getTemperature() != null ? request.getTemperature() : user.getDefaultTemperature();
        String systemPrompt = request.getSystemPrompt();

        Conversation conversation;
        if (request.getConversationId() != null) {
            conversation = conversationRepository.findByUuid(request.getConversationId());
            if (conversation == null || !conversation.getUserId().equals(userId)) {
                throw new BusinessException(ResultCode.CONVERSATION_NOT_FOUND);
            }
            if (systemPrompt == null) {
                systemPrompt = conversation.getSystemPrompt();
            }
        } else {
            conversation = createNewConversation(userId, model, temperature, systemPrompt);
        }

        List<Message> historyMessages = messageRepository.findAllByConversationIdOrderByCreatedAt(conversation.getId());

        List<LlmMessage> llmMessages = new ArrayList<>();
        for (Message msg : historyMessages) {
            if (!"system".equals(msg.getRole())) {
                llmMessages.add(LlmMessage.of(msg.getRole(), msg.getContent()));
            }
        }
        llmMessages.add(LlmMessage.user(request.getContent()));

        Message userMessage = saveUserMessage(userId, conversation.getId(), request.getContent(), model, temperature);
        String assistantUuid = UUID.randomUUID().toString();

        try {
            LlmProvider provider = selectProvider(model);
            ProviderEnum providerEnum = ProviderEnum.fromModel(model);
            String userApiKey = getUserApiKey(user, providerEnum);

            LlmParams params = LlmParams.builder()
                    .model(model)
                    .temperature(temperature)
                    .topP(request.getTopP())
                    .maxTokens(request.getMaxTokens())
                    .systemPrompt(systemPrompt)
                    .apiKey(userApiKey)
                    .build();

            LlmResponse llmResponse = provider.chat(llmMessages, params);

            Message assistantMessage = saveAssistantMessage(userId, conversation.getId(), assistantUuid,
                    llmResponse.getContent(), model, temperature, llmResponse);

            saveApiLog(userId, conversation.getId(), assistantMessage.getId(),
                    providerEnum.getCode(), model, llmResponse, startTime);

            updateConversationStats(conversation);

            return ChatResponse.builder()
                    .messageId(assistantUuid)
                    .conversationId(conversation.getUuid())
                    .content(llmResponse.getContent())
                    .model(model)
                    .temperature(temperature)
                    .tokenUsage(ChatResponse.TokenUsage.builder()
                            .promptTokens(llmResponse.getPromptTokens() != null ? llmResponse.getPromptTokens() : 0)
                            .completionTokens(llmResponse.getCompletionTokens() != null ? llmResponse.getCompletionTokens() : 0)
                            .totalTokens(llmResponse.getTotalTokens() != null ? llmResponse.getTotalTokens() : 0)
                            .build())
                    .finishReason(llmResponse.getFinishReason())
                    .latencyMs(llmResponse.getLatencyMs())
                    .createdAt(assistantMessage.getCreatedAt())
                    .build();

        } catch (Exception e) {
            log.error("Chat error: {}", e.getMessage());
            throw new BusinessException(ResultCode.LLM_PROVIDER_ERROR, e.getMessage());
        }
    }

    public Flux<String> chatStream(String username, ChatRequest request) {
        User user = userRepository.findByUsername(username);
        if (user == null) {
            throw new BusinessException(ResultCode.USER_NOT_EXIST);
        }
        
        Long userId = user.getId();

        String model = request.getModel() != null ? request.getModel() : user.getDefaultModel();
        BigDecimal temperature = request.getTemperature() != null ? request.getTemperature() : user.getDefaultTemperature();
        String systemPrompt = request.getSystemPrompt();

        Conversation conversation;
        if (request.getConversationId() != null) {
            conversation = conversationRepository.findByUuid(request.getConversationId());
            if (conversation == null || !conversation.getUserId().equals(userId)) {
                throw new BusinessException(ResultCode.CONVERSATION_NOT_FOUND);
            }
            if (systemPrompt == null) {
                systemPrompt = conversation.getSystemPrompt();
            }
        } else {
            conversation = createNewConversation(userId, model, temperature, systemPrompt);
        }

        List<Message> historyMessages = messageRepository.findAllByConversationIdOrderByCreatedAt(conversation.getId());

        List<LlmMessage> llmMessages = new ArrayList<>();
        for (Message msg : historyMessages) {
            if (!"system".equals(msg.getRole())) {
                llmMessages.add(LlmMessage.of(msg.getRole(), msg.getContent()));
            }
        }
        llmMessages.add(LlmMessage.user(request.getContent()));

        Message userMessage = saveUserMessage(userId, conversation.getId(), request.getContent(), model, temperature);

        LlmProvider provider = selectProvider(model);
        ProviderEnum providerEnum = ProviderEnum.fromModel(model);
        String userApiKey = getUserApiKey(user, providerEnum);

        LlmParams params = LlmParams.builder()
                .model(model)
                .temperature(temperature)
                .topP(request.getTopP())
                .maxTokens(request.getMaxTokens())
                .systemPrompt(systemPrompt)
                .apiKey(userApiKey)
                .build();

        String finalSystemPrompt = systemPrompt;
        return provider.streamChat(llmMessages, params)
                .map(chunk -> {
                    String jsonData = String.format("{\"event\":\"token\",\"content\":\"%s\"}", escapeJsonForSse(chunk));
                    return "data: " + jsonData + "\n\n";
                })
                .doOnComplete(() -> {
                    log.info("Stream completed for conversation: {}", conversation.getUuid());
                })
                .doOnError(e -> {
                    log.error("Stream error: {}", e.getMessage());
                })
                .concatWith(Flux.just("data: {\"event\":\"done\"}\n\n"));
    }

    private String escapeJsonForSse(String text) {
        if (text == null) return "";
        return text.replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\n", "\\n")
                .replace("\r", "\\r")
                .replace("\t", "\\t");
    }

    private Conversation createNewConversation(Long userId, String model, BigDecimal temperature, String systemPrompt) {
        Conversation conversation = Conversation.builder()
                .uuid(UUID.randomUUID().toString())
                .userId(userId)
                .title("新对话")
                .systemPrompt(systemPrompt)
                .currentModel(model)
                .currentTemperature(temperature)
                .messageCount(0)
                .totalTokens(0)
                .status(1)
                .isPinned(false)
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .build();

        conversationRepository.insert(conversation);
        return conversation;
    }

    private Message saveUserMessage(Long userId, Long conversationId, String content, String model, BigDecimal temperature) {
        Message message = Message.builder()
                .uuid(UUID.randomUUID().toString())
                .conversationId(conversationId)
                .userId(userId)
                .role("user")
                .content(content)
                .model(model)
                .temperature(temperature)
                .createdAt(LocalDateTime.now())
                .build();

        messageRepository.insert(message);
        return message;
    }

    private Message saveAssistantMessage(Long userId, Long conversationId, String uuid, String content,
                                        String model, BigDecimal temperature, LlmResponse response) {
        Message message = Message.builder()
                .uuid(uuid)
                .conversationId(conversationId)
                .userId(userId)
                .role("assistant")
                .content(content)
                .model(model)
                .temperature(temperature)
                .promptTokens(response.getPromptTokens() != null ? response.getPromptTokens() : 0)
                .completionTokens(response.getCompletionTokens() != null ? response.getCompletionTokens() : 0)
                .totalTokens(response.getTotalTokens() != null ? response.getTotalTokens() : 0)
                .createdAt(LocalDateTime.now())
                .build();

        messageRepository.insert(message);
        return message;
    }

    private void saveApiLog(Long userId, Long conversationId, Long messageId,
                            String provider, String model, LlmResponse response, long startTime) {
        ApiLog apiLog = ApiLog.builder()
                .uuid(UUID.randomUUID().toString())
                .userId(userId)
                .conversationId(conversationId)
                .messageId(messageId)
                .provider(provider)
                .model(model)
                .apiEndpoint("/v1/chat/completions")
                .requestTokens(response.getPromptTokens() != null ? response.getPromptTokens() : 0)
                .responseTokens(response.getCompletionTokens() != null ? response.getCompletionTokens() : 0)
                .statusCode(200)
                .latencyMs((int) (System.currentTimeMillis() - startTime))
                .createdAt(LocalDateTime.now())
                .build();

        apiLogRepository.insert(apiLog);
    }

    private void updateConversationStats(Conversation conversation) {
        Integer messageCount = messageRepository.countByConversationId(conversation.getId());
        Integer totalTokens = messageRepository.sumTokensByConversationId(conversation.getId());

        conversation.setMessageCount(messageCount != null ? messageCount : 0);
        conversation.setTotalTokens(totalTokens != null ? totalTokens : 0);
        conversation.setUpdatedAt(LocalDateTime.now());

        conversationRepository.updateById(conversation);
    }

    @Transactional
    public void deleteMessagePair(String username, String userMessageUuid) {
        User user = userRepository.findByUsername(username);
        if (user == null) {
            throw new BusinessException(ResultCode.USER_NOT_EXIST);
        }

        Message userMsg = messageRepository.findByUuid(userMessageUuid);
        if (userMsg == null || !"user".equals(userMsg.getRole())) {
            throw new BusinessException(ResultCode.MESSAGE_NOT_FOUND);
        }
        if (!userMsg.getUserId().equals(user.getId())) {
            throw new BusinessException(ResultCode.FORBIDDEN);
        }
        Long conversationId = userMsg.getConversationId();

        List<Message> all = messageRepository.findAllByConversationIdOrderByCreatedAt(conversationId);
        int deleted = 0;
        messageRepository.deleteById(userMsg.getId());
        deleted++;

        int userIdx = -1;
        for (int i = 0; i < all.size(); i++) {
            if (userMsg.getId().equals(all.get(i).getId())) {
                userIdx = i;
                break;
            }
        }
        if (userIdx >= 0 && userIdx + 1 < all.size()) {
            Message next = all.get(userIdx + 1);
            if ("assistant".equals(next.getRole()) && next.getCreatedAt() != null
                    && !next.getCreatedAt().isAfter(userMsg.getCreatedAt().plusMinutes(2))) {
                messageRepository.deleteById(next.getId());
                deleted++;
            }
        }

        log.info("Deleted {} message(s) for user={} userMsgUuid={}", deleted, username, userMessageUuid);

        Conversation conversation = conversationRepository.selectById(conversationId);
        if (conversation != null && conversation.getUserId().equals(user.getId())) {
            updateConversationStats(conversation);
        }
    }

    private LlmProvider selectProvider(String model) {
        ProviderEnum providerEnum = ProviderEnum.fromModel(model);
        LlmProvider provider = providerMap.get(providerEnum.getCode());
        if (provider == null) {
            provider = providerMap.get("openai");
        }
        if (provider == null) {
            throw new BusinessException(ResultCode.API_KEY_NOT_CONFIG);
        }
        return provider;
    }

    private String getUserApiKey(User user, ProviderEnum providerEnum) {
        switch (providerEnum) {
            case OPENAI:
                return user.getOpenaiApiKey();
            case ANTHROPIC:
                return user.getAnthropicApiKey();
            case DASHSCOPE:
                return user.getDashscopeApiKey();
            case DEEPSEEK:
                return user.getDeepseekApiKey();
            default:
                return null;
        }
    }
}
