package com.example.ssechat.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.ssechat.common.AppException;
import com.example.ssechat.common.ErrorCode;
import com.example.ssechat.domain.ChatConversationPO;
import com.example.ssechat.domain.ChatMessagePO;
import com.example.ssechat.dto.ChatMessageVO;
import com.example.ssechat.dto.ConversationVO;
import com.example.ssechat.dto.ToolTraceVO;
import com.example.ssechat.mapper.ChatConversationMapper;
import com.example.ssechat.mapper.ChatMessageMapper;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 历史消息持久化与查询服务（仅登录用户）。
 * 负责 chat_conversation / chat_message 表的读写，
 * 与 LangChain4j 记忆存储（chat_memory 表）完全解耦。
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class ChatHistoryService {

    private final ChatConversationMapper conversationMapper;
    private final ChatMessageMapper messageMapper;
    private final ObjectMapper objectMapper;

    /**
     * 懒创建会话（见文档4.7）：仅在第一条消息发出时才真正建库。
     * 使用 ASSIGN_ID 雪花算法，insert 后 id 自动回填到 po 对象。
     */
    public Long createConversation(Long userId, String firstMessage) {
        ChatConversationPO po = new ChatConversationPO();
        po.setUserId(userId);
        po.setTitle("新会话");
        po.setCreateTime(LocalDateTime.now());
        po.setUpdateTime(LocalDateTime.now());
        conversationMapper.insert(po);
        return po.getId();
    }

    /** 查询用户的会话列表（按最近更新时间降序） */
    public List<ConversationVO> listConversations(Long userId) {
        LambdaQueryWrapper<ChatConversationPO> wrapper = new LambdaQueryWrapper<ChatConversationPO>()
                .eq(ChatConversationPO::getUserId, userId)
                .orderByDesc(ChatConversationPO::getUpdateTime);
        return conversationMapper.selectList(wrapper).stream().map(po -> {
            ConversationVO vo = new ConversationVO();
            vo.setId(po.getId());
            vo.setTitle(po.getTitle());
            vo.setUpdateTime(po.getUpdateTime());
            return vo;
        }).collect(Collectors.toList());
    }

    /** 查询某会话的完整消息列表（按创建时间升序） */
    public List<ChatMessageVO> listMessages(Long conversationId) {
        LambdaQueryWrapper<ChatMessagePO> wrapper = new LambdaQueryWrapper<ChatMessagePO>()
                .eq(ChatMessagePO::getConversationId, conversationId)
                .orderByAsc(ChatMessagePO::getCreateTime);
        return messageMapper.selectList(wrapper).stream().map(this::toVO).collect(Collectors.toList());
    }

    /** 校验会话归属，防止越权访问 */
    public void checkOwnership(Long userId, Long conversationId) {
        ChatConversationPO po = conversationMapper.selectById(conversationId);
        if (po == null) {
            throw new AppException(ErrorCode.CONVERSATION_NOT_FOUND);
        }
        if (!po.getUserId().equals(userId)) {
            throw new AppException(ErrorCode.FORBIDDEN);
        }
    }

    /**
     * 异步保存一轮对话（用户消息 + AI 回复 + 工具调用轨迹）到 chat_message 表。
     * @Async 保证不阻塞 SSE 主流程。
     */
    @Async
    public void saveRoundAsync(Long conversationId, String userMessage,
                               String aiReply, List<Map<String, Object>> toolTrace,
                               boolean truncated) {
        try {
            LocalDateTime now = LocalDateTime.now();

            ChatMessagePO userMsg = new ChatMessagePO();
            userMsg.setConversationId(conversationId);
            userMsg.setRole("user");
            userMsg.setContent(userMessage);
            userMsg.setCreateTime(now);
            messageMapper.insert(userMsg);

            ChatMessagePO assistantMsg = new ChatMessagePO();
            assistantMsg.setConversationId(conversationId);
            assistantMsg.setRole("assistant");
            assistantMsg.setContent(aiReply);
            assistantMsg.setTruncated(truncated);
            if (!toolTrace.isEmpty()) {
                assistantMsg.setToolCalls(objectMapper.writeValueAsString(toolTrace));
            }
            assistantMsg.setCreateTime(now.plusNanos(1000));
            messageMapper.insert(assistantMsg);

            // 更新会话的最近更新时间
            ChatConversationPO conv = new ChatConversationPO();
            conv.setId(conversationId);
            conv.setUpdateTime(LocalDateTime.now());
            conversationMapper.updateById(conv);
        } catch (Exception e) {
            log.error("异步保存对话历史失败，conversationId={}", conversationId, e);
        }
    }

    private ChatMessageVO toVO(ChatMessagePO po) {
        ChatMessageVO vo = new ChatMessageVO();
        vo.setId(po.getId());
        vo.setRole(po.getRole());
        vo.setContent(po.getContent());
        vo.setTruncated(po.getTruncated());
        vo.setCreateTime(po.getCreateTime());
        if (po.getToolCalls() != null) {
            try {
                vo.setToolCalls(objectMapper.readValue(po.getToolCalls(), new TypeReference<>() {}));
            } catch (Exception e) {
                log.warn("工具调用轨迹反序列化失败", e);
                vo.setToolCalls(new ArrayList<>());
            }
        } else {
            vo.setToolCalls(new ArrayList<>());
        }
        return vo;
    }
}
