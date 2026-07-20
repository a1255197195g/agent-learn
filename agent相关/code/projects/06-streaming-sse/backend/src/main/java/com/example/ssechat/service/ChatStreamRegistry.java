package com.example.ssechat.service;

import org.springframework.stereotype.Component;

import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * 管理正在进行的 SSE 流式对话的取消标志（见开发文档 §6.11）。
 * key: messageId，value: 取消标志。
 */
@Component
public class ChatStreamRegistry {

    private final ConcurrentHashMap<String, AtomicBoolean> registry = new ConcurrentHashMap<>();

    public void register(String messageId) {
        registry.put(messageId, new AtomicBoolean(false));
    }

    public void cancel(String messageId) {
        AtomicBoolean flag = registry.get(messageId);
        if (flag != null) flag.set(true);
    }

    public boolean isCancelled(String messageId) {
        AtomicBoolean flag = registry.get(messageId);
        return flag != null && flag.get();
    }

    public void remove(String messageId) {
        registry.remove(messageId);
    }
}
