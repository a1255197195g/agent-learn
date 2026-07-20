package com.example.ssechat.config;

import dev.langchain4j.data.segment.TextSegment;
import dev.langchain4j.model.embedding.EmbeddingModel;
import dev.langchain4j.model.openai.OpenAiEmbeddingModel;
import dev.langchain4j.store.embedding.EmbeddingStore;
import dev.langchain4j.store.embedding.pgvector.PgVectorEmbeddingStore;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class PgVectorConfig {

    @Bean
    public EmbeddingStore<TextSegment> embeddingStore(
            @Value("${pgvector.host}") String host,
            @Value("${pgvector.port}") int port,
            @Value("${pgvector.database}") String database,
            @Value("${pgvector.user}") String user,
            @Value("${pgvector.password}") String password) {
        return PgVectorEmbeddingStore.builder()
                .host(host)
                .port(port)
                .database(database)
                .user(user)
                .password(password)
                .table("rag_embeddings")
                .dimension(1024)
                .createTable(true)
                .build();
    }

    @Bean
    public EmbeddingModel embeddingModel(
            @Value("${ai.embedding-api-key}") String apiKey,
            @Value("${ai.embedding-base-url}") String baseUrl,
            @Value("${ai.embedding-model-name}") String modelName) {
        return OpenAiEmbeddingModel.builder()
                .apiKey(apiKey)
                .baseUrl(baseUrl)
                .modelName(modelName)
                .build();
    }
}
