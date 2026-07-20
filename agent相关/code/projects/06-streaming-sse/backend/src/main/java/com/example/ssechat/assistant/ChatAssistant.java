package com.example.ssechat.assistant;

import dev.langchain4j.service.MemoryId;
import dev.langchain4j.service.SystemMessage;
import dev.langchain4j.service.TokenStream;
import dev.langchain4j.service.UserMessage;

/**
 * AI 助手接口：LangChain4j 通过 AiServices 动态代理生成实现类。
 * 返回类型 TokenStream 代表流式模式。
 */
public interface ChatAssistant {

    @SystemMessage("""
            你是一个专业、友好的 AI 助手。
            当用户的问题涉及天气、订单查询等信息时，请调用提供的工具获取真实数据后再回答，
            不要凭空编造工具能力范围之外的信息。
            """)
    TokenStream chat(@MemoryId String memoryId, @UserMessage String userMessage);
}
