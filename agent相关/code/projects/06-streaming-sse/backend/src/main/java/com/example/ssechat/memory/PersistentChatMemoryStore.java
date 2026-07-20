package com.example.ssechat.memory;

import com.example.ssechat.domain.ChatMemoryPO;
import com.example.ssechat.mapper.ChatMemoryMapper;
import dev.langchain4j.data.message.ChatMessage;
import dev.langchain4j.store.memory.chat.ChatMemoryStore;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

import static dev.langchain4j.data.message.ChatMessageDeserializer.messagesFromJson;
import static dev.langchain4j.data.message.ChatMessageSerializer.messagesToJson;

/**
 * 登录用户的会话记忆持久化实现（DB 版本）。
 * 仅负责"喂给大模型的上下文"，与用于前端展示的 chat_message 表完全解耦。
 */
@Component
@RequiredArgsConstructor
public class PersistentChatMemoryStore implements ChatMemoryStore {

    private final ChatMemoryMapper chatMemoryMapper;

    @Override
    public List<ChatMessage> getMessages(Object memoryId) {
        ChatMemoryPO po = chatMemoryMapper.selectById((String) memoryId);
        if (po == null || po.getMessages() == null) {
            return new ArrayList<>();
        }
        return messagesFromJson(po.getMessages());
    }

    @Override
    public void updateMessages(Object memoryId, List<ChatMessage> messages) {
        ChatMemoryPO po = new ChatMemoryPO();
        po.setMemoryId((String) memoryId);
        po.setMessages(messagesToJson(messages));
        chatMemoryMapper.upsert(po);
    }

    @Override
    public void deleteMessages(Object memoryId) {
        chatMemoryMapper.deleteById((String) memoryId);
    }
}
