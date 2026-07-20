package com.example.ssechat.memory;

import dev.langchain4j.data.message.ChatMessage;
import dev.langchain4j.store.memory.chat.ChatMemoryStore;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * 路由型 ChatMemoryStore：根据 memoryId 前缀区分登录用户（DB）和游客（Redis）。
 * - "user_conv:" 前缀 → PersistentChatMemoryStore（DB 持久化）
 * - "guest:"     前缀 → RedisChatMemoryStore（Redis + TTL）
 */
@Component
@RequiredArgsConstructor
public class RoutingChatMemoryStore implements ChatMemoryStore {

    private final PersistentChatMemoryStore userStore;
    private final RedisChatMemoryStore guestStore;

    private ChatMemoryStore route(Object memoryId) {
        return ((String) memoryId).startsWith("guest:") ? guestStore : userStore;
    }

    @Override
    public List<ChatMessage> getMessages(Object memoryId) {
        return route(memoryId).getMessages(memoryId);
    }

    @Override
    public void updateMessages(Object memoryId, List<ChatMessage> messages) {
        route(memoryId).updateMessages(memoryId, messages);
    }

    @Override
    public void deleteMessages(Object memoryId) {
        route(memoryId).deleteMessages(memoryId);
    }
}
