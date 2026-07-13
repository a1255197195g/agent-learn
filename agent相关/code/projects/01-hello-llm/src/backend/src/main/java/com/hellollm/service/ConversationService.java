package com.hellollm.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.hellollm.model.dto.request.CreateConversationRequest;
import com.hellollm.model.dto.request.UpdateConversationRequest;
import com.hellollm.model.dto.response.ConversationDetailResponse;
import com.hellollm.model.dto.response.ConversationListResponse;
import com.hellollm.model.dto.response.ConversationResponse;
import com.hellollm.model.entity.Conversation;
import com.hellollm.model.entity.Message;
import com.hellollm.repository.ConversationRepository;
import com.hellollm.repository.MessageRepository;
import com.hellollm.repository.UserRepository;
import com.hellollm.common.ResultCode;
import com.hellollm.exception.BusinessException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class ConversationService {

    private final ConversationRepository conversationRepository;
    private final MessageRepository messageRepository;
    private final UserRepository userRepository;

    public ConversationService(ConversationRepository conversationRepository, MessageRepository messageRepository, UserRepository userRepository) {
        this.conversationRepository = conversationRepository;
        this.messageRepository = messageRepository;
        this.userRepository = userRepository;
    }

    @Transactional
    public ConversationResponse createConversation(String username, CreateConversationRequest request) {
        Long userId = userRepository.findUserIdByUsername(username);
        if (userId == null) {
            throw new BusinessException(ResultCode.USER_NOT_EXIST);
        }
        
        Conversation conversation = Conversation.builder()
                .uuid(UUID.randomUUID().toString())
                .userId(userId)
                .title(request.getTitle() != null ? request.getTitle() : "新对话")
                .systemPrompt(request.getSystemPrompt())
                .currentModel(request.getModel() != null ? request.getModel() : "gpt-3.5-turbo")
                .currentTemperature(request.getTemperature() != null ? request.getTemperature() : new java.math.BigDecimal("0.70"))
                .currentTopP(request.getTopP())
                .currentMaxTokens(request.getMaxTokens())
                .messageCount(0)
                .totalTokens(0)
                .status(1)
                .isPinned(false)
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .build();

        conversationRepository.insert(conversation);

        return ConversationResponse.builder()
                .id(conversation.getUuid())
                .title(conversation.getTitle())
                .currentModel(conversation.getCurrentModel())
                .currentTemperature(conversation.getCurrentTemperature())
                .currentTopP(conversation.getCurrentTopP())
                .currentMaxTokens(conversation.getCurrentMaxTokens())
                .isPinned(conversation.getIsPinned())
                .createdAt(conversation.getCreatedAt())
                .build();
    }

    public ConversationListResponse getConversationList(String username, Integer page, Integer size, Integer status) {
        Long userId = userRepository.findUserIdByUsername(username);
        if (userId == null) {
            throw new BusinessException(ResultCode.USER_NOT_EXIST);
        }
        
        Page<Conversation> pageParam = new Page<>(page != null ? page : 1, size != null ? size : 20);
        IPage<Conversation> conversationPage = conversationRepository.findByUserId(pageParam, userId);

        List<ConversationListResponse.ConversationItem> items = conversationPage.getRecords().stream()
                .map(conv -> {
                    Message lastMessage = messageRepository.findLastByConversationId(conv.getId());
                    return ConversationListResponse.ConversationItem.builder()
                            .id(conv.getUuid())
                            .title(conv.getTitle())
                            .currentModel(conv.getCurrentModel())
                            .currentTemperature(conv.getCurrentTemperature())
                            .messageCount(conv.getMessageCount())
                            .totalTokens(conv.getTotalTokens())
                            .isPinned(conv.getIsPinned())
                            .createdAt(conv.getCreatedAt())
                            .updatedAt(conv.getUpdatedAt())
                            .lastMessage(lastMessage != null ? lastMessage.getContent() : null)
                            .build();
                })
                .collect(Collectors.toList());

        return ConversationListResponse.builder()
                .total(conversationPage.getTotal())
                .current((int) conversationPage.getCurrent())
                .size((int) conversationPage.getSize())
                .list(items)
                .build();
    }

    public ConversationDetailResponse getConversationDetail(String username, String conversationId) {
        Long userId = userRepository.findUserIdByUsername(username);
        if (userId == null) {
            throw new BusinessException(ResultCode.USER_NOT_EXIST);
        }
        
        Conversation conversation = conversationRepository.findByUuid(conversationId);
        if (conversation == null || !conversation.getUserId().equals(userId)) {
            throw new BusinessException(ResultCode.CONVERSATION_NOT_FOUND);
        }

        List<Message> messages = messageRepository.findAllByConversationIdOrderByCreatedAt(conversation.getId());

        List<ConversationDetailResponse.MessageItem> messageItems = messages.stream()
                .map(msg -> ConversationDetailResponse.MessageItem.builder()
                        .id(msg.getUuid())
                        .role(msg.getRole())
                        .content(msg.getContent())
                        .model(msg.getModel())
                        .temperature(msg.getTemperature())
                        .promptTokens(msg.getPromptTokens())
                        .completionTokens(msg.getCompletionTokens())
                        .totalTokens(msg.getTotalTokens())
                        .createdAt(msg.getCreatedAt())
                        .build())
                .collect(Collectors.toList());

        return ConversationDetailResponse.builder()
                .id(conversation.getUuid())
                .title(conversation.getTitle())
                .systemPrompt(conversation.getSystemPrompt())
                .currentModel(conversation.getCurrentModel())
                .currentTemperature(conversation.getCurrentTemperature())
                .currentTopP(conversation.getCurrentTopP())
                .currentMaxTokens(conversation.getCurrentMaxTokens())
                .messageCount(conversation.getMessageCount())
                .totalTokens(conversation.getTotalTokens())
                .isPinned(conversation.getIsPinned())
                .createdAt(conversation.getCreatedAt())
                .updatedAt(conversation.getUpdatedAt())
                .messages(messageItems)
                .build();
    }

    @Transactional
    public ConversationResponse updateConversation(String username, String conversationId, UpdateConversationRequest request) {
        Long userId = userRepository.findUserIdByUsername(username);
        if (userId == null) {
            throw new BusinessException(ResultCode.USER_NOT_EXIST);
        }
        
        Conversation conversation = conversationRepository.findByUuid(conversationId);
        if (conversation == null || !conversation.getUserId().equals(userId)) {
            throw new BusinessException(ResultCode.CONVERSATION_NOT_FOUND);
        }

        if (request.getTitle() != null) {
            conversation.setTitle(request.getTitle());
        }
        if (request.getSystemPrompt() != null) {
            conversation.setSystemPrompt(request.getSystemPrompt());
        }
        if (request.getModel() != null) {
            conversation.setCurrentModel(request.getModel());
        }
        if (request.getTemperature() != null) {
            conversation.setCurrentTemperature(request.getTemperature());
        }
        if (request.getTopP() != null) {
            conversation.setCurrentTopP(request.getTopP());
        }
        if (request.getMaxTokens() != null) {
            conversation.setCurrentMaxTokens(request.getMaxTokens());
        }
        if (request.getIsPinned() != null) {
            conversation.setIsPinned(request.getIsPinned());
        }

        conversation.setUpdatedAt(LocalDateTime.now());
        conversationRepository.updateById(conversation);

        return ConversationResponse.builder()
                .id(conversation.getUuid())
                .title(conversation.getTitle())
                .currentModel(conversation.getCurrentModel())
                .currentTemperature(conversation.getCurrentTemperature())
                .currentTopP(conversation.getCurrentTopP())
                .currentMaxTokens(conversation.getCurrentMaxTokens())
                .isPinned(conversation.getIsPinned())
                .createdAt(conversation.getCreatedAt())
                .build();
    }

    @Transactional
    public void deleteConversation(String username, String conversationId) {
        Long userId = userRepository.findUserIdByUsername(username);
        if (userId == null) {
            throw new BusinessException(ResultCode.USER_NOT_EXIST);
        }
        
        Conversation conversation = conversationRepository.findByUuid(conversationId);
        if (conversation == null || !conversation.getUserId().equals(userId)) {
            throw new BusinessException(ResultCode.CONVERSATION_NOT_FOUND);
        }

        conversation.setDeletedAt(LocalDateTime.now());
        conversationRepository.updateById(conversation);
    }

    public Conversation getConversationByUuid(String uuid) {
        return conversationRepository.findByUuid(uuid);
    }
}
