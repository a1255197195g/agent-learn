package com.example.ssechat.dto;

import lombok.Data;

/**
 * 流式对话请求体。
 * conversationId 为 null 时代表"新会话首条消息"，后端负责懒创建并回填。
 */
@Data
public class ChatStreamRequest {
    private String message;
    private Long conversationId;
}
