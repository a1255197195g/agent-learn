package com.example.ssechat.config;

import com.example.ssechat.assistant.ChatAssistant;
import com.example.ssechat.memory.RoutingChatMemoryStore;
import com.example.ssechat.tool.WeatherTool;
import dev.langchain4j.mcp.client.DefaultMcpClient;
import dev.langchain4j.mcp.client.McpClient;
import dev.langchain4j.mcp.McpToolProvider;
import dev.langchain4j.mcp.client.transport.McpTransport;
import dev.langchain4j.mcp.client.transport.http.StreamableHttpMcpTransport;
import dev.langchain4j.memory.chat.MessageWindowChatMemory;
import dev.langchain4j.model.chat.StreamingChatModel;
import dev.langchain4j.model.openai.OpenAiStreamingChatModel;
import dev.langchain4j.rag.content.retriever.ContentRetriever;
import dev.langchain4j.service.AiServices;
import dev.langchain4j.service.tool.ToolProvider;
import dev.langchain4j.memory.chat.ChatMemoryProvider;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Lazy;

import java.util.Optional;

@Configuration
@RequiredArgsConstructor
public class AiAssistantConfig {

    @Value("${ai.api-key}")
    private String apiKey;

    @Value("${ai.base-url}")
    private String baseUrl;

    @Value("${ai.model-name}")
    private String modelName;

    @Value("${mcp.us-zipcode.url:http://192.168.0.160:8010/mcp}")
    private String mcpUrl;

    private final RoutingChatMemoryStore chatMemoryStore;
    private final WeatherTool weatherTool;

    @Lazy
    @Bean(destroyMethod = "close")
    public McpClient usZipcodeMcpClient() {
        StreamableHttpMcpTransport transport = new StreamableHttpMcpTransport.Builder()
                .url(mcpUrl)
                .build();
        // Force HTTP/1.1: Java HttpClient defaults to HTTP/2 and sends Upgrade: h2c headers,
        // which MCP servers based on Uvicorn/Starlette reject with 400.
        try {
            java.lang.reflect.Field f = transport.getClass().getDeclaredField("httpClient");
            f.setAccessible(true);
            f.set(transport, java.net.http.HttpClient.newBuilder()
                    .version(java.net.http.HttpClient.Version.HTTP_1_1)
                    .build());
        } catch (Exception e) {
            throw new RuntimeException("Failed to force HTTP/1.1 on MCP transport", e);
        }
        return new DefaultMcpClient.Builder()
                .transport(transport)
                .build();
    }

    @Lazy
    @Bean
    public ToolProvider mcpToolProvider(McpClient usZipcodeMcpClient) {
        return McpToolProvider.builder()
                .mcpClients(usZipcodeMcpClient)
                .build();
    }

    @Bean
    public StreamingChatModel streamingChatModel() {
        return OpenAiStreamingChatModel.builder()
                .apiKey(apiKey)
                .baseUrl(baseUrl)
                .modelName(modelName)
                .build();
    }

    @Bean
    public ChatMemoryProvider chatMemoryProvider() {
        return memoryId -> MessageWindowChatMemory.builder()
                .id(memoryId)
                .maxMessages(20)
                .chatMemoryStore(chatMemoryStore)
                .build();
    }

    @Bean
    public ChatAssistant chatAssistant(StreamingChatModel model, ChatMemoryProvider memoryProvider,
                                       @Lazy ToolProvider mcpToolProvider,
                                       @Autowired(required = false) ContentRetriever contentRetriever) {
        var builder = AiServices.builder(ChatAssistant.class)
                .streamingChatModel(model)
                .chatMemoryProvider(memoryProvider)
                .tools(weatherTool)
                .toolProvider(mcpToolProvider);
        if (contentRetriever != null) {
            builder.contentRetriever(contentRetriever);
        }
        return builder.build();
    }
}
