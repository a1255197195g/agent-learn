package com.example.ssechat.controller;

import com.example.ssechat.dto.ChatMessageVO;
import com.example.ssechat.dto.ConversationVO;
import com.example.ssechat.service.ChatHistoryService;
import com.example.ssechat.util.UserContext;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** 历史会话相关接口，仅登录用户可用 */
@RestController
@RequestMapping("/api/chat")
@RequiredArgsConstructor
public class ChatHistoryController {

    private final ChatHistoryService chatHistoryService;

    @GetMapping("/conversations")
    public List<ConversationVO> listConversations() {
        return chatHistoryService.listConversations(UserContext.getUserId());
    }

    @GetMapping("/conversations/{id}/messages")
    public List<ChatMessageVO> listMessages(@PathVariable Long id) {
        Long userId = UserContext.getUserId();
        chatHistoryService.checkOwnership(userId, id);
        return chatHistoryService.listMessages(id);
    }
}
