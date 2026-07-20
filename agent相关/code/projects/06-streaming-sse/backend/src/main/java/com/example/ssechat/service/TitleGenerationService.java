package com.example.ssechat.service;

import com.example.ssechat.domain.ChatConversationPO;
import com.example.ssechat.mapper.ChatConversationMapper;
import dev.langchain4j.model.chat.ChatModel;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

/**
 * 会话智能标题生成服务（见文档4.8）。
 * 仅在新会话的第一轮对话完成后触发一次，之后不再重新生成。
 * 采用同步等待 + 超时兜底，保证能在关闭 SSE 连接前把标题一并推给前端。
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class TitleGenerationService {

    private final ChatModel titleChatModel;
    private final ChatConversationMapper conversationMapper;

    private static final String TITLE_PROMPT = """
            请根据下面的对话内容生成一个简短的会话标题。
            要求：
            1. 不超过12个汉字（或8个英文单词）；
            2. 直接概括对话主题，不要"关于xxx的对话"这种废话前缀；
            3. 不要标点符号、不要引号、不要句号；
            4. 只输出标题本身，禁止任何解释性文字。

            用户：%s
            助手：%s
            """;

    /**
     * 同步生成标题，带超时兜底（最多等待 1.5 秒）。
     */
    public String generateWithTimeout(String userMessage, String aiReply) {
        CompletableFuture<String> future = CompletableFuture.supplyAsync(() -> {
            String prompt = TITLE_PROMPT.formatted(truncate(userMessage, 200), truncate(aiReply, 300));
            String raw = titleChatModel.chat(prompt);
            return sanitize(raw);
        });
        try {
            return future.get(1500, TimeUnit.MILLISECONDS);
        } catch (Exception e) {
            log.warn("智能标题生成超时/失败，回退为截断标题: {}", e.getMessage());
            return truncate(userMessage, 16);
        }
    }

    /** 更新会话标题 */
    public void updateConversationTitle(Long conversationId, String title) {
        ChatConversationPO po = new ChatConversationPO();
        po.setId(conversationId);
        po.setTitle(title);
        conversationMapper.updateById(po);
    }

    private String sanitize(String title) {
        return title.replaceAll("[\"'\u201c\u201d\u3002.\\n]", "").trim();
    }

    private String truncate(String text, int max) {
        if (text == null) return "";
        return text.length() > max ? text.substring(0, max) : text;
    }
}
