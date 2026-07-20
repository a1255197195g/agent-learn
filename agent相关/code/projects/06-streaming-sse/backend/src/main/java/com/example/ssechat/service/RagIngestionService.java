package com.example.ssechat.service;

import com.example.ssechat.domain.DocChunkMappingPO;
import com.example.ssechat.domain.DocDocumentPO;
import com.example.ssechat.mapper.DocChunkMappingMapper;
import com.example.ssechat.mapper.DocDocumentMapper;
import dev.langchain4j.data.document.Document;
import dev.langchain4j.data.document.DocumentSplitter;
import dev.langchain4j.data.document.Metadata;
import dev.langchain4j.data.document.splitter.DocumentSplitters;
import dev.langchain4j.data.embedding.Embedding;
import dev.langchain4j.data.segment.TextSegment;
import dev.langchain4j.model.embedding.EmbeddingModel;
import dev.langchain4j.store.embedding.EmbeddingStore;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
@Slf4j
public class RagIngestionService {

    private final EmbeddingStore<TextSegment> embeddingStore;
    private final EmbeddingModel embeddingModel;
    private final DocChunkMappingMapper chunkMappingMapper;
    private final DocDocumentMapper documentMapper;

    @Async
    public void ingestAsync(DocDocumentPO doc) {
        try {
            documentMapper.updateEmbeddingStatus(doc.getId(), "PROCESSING");

            // 1. 清理旧向量，避免新旧内容同时被检索到
            List<String> oldVectorIds = chunkMappingMapper.listVectorIdsByDocumentId(doc.getId());
            if (!oldVectorIds.isEmpty()) {
                embeddingStore.removeAll(oldVectorIds);
                chunkMappingMapper.deleteByDocumentId(doc.getId());
            }

            // 2. 切片
            DocumentSplitter splitter = DocumentSplitters.recursive(doc.getChunkSize(), doc.getChunkOverlap());
            Document document = Document.from(doc.getContentMarkdown(),
                    Metadata.from(Map.of(
                            "documentId", String.valueOf(doc.getId()),
                            "title", doc.getTitle(),
                            "knowledgeBaseId", String.valueOf(doc.getKnowledgeBaseId()),
                            "isPublic", String.valueOf(doc.getIsPublic()),
                            "version", String.valueOf(doc.getCurrentVersion())
                    )));
            List<TextSegment> segments = splitter.split(document);

            if (segments.isEmpty()) {
                documentMapper.updateEmbeddingStatus(doc.getId(), "SUCCESS");
                return;
            }

            // 3+4. 向量化并写入pgvector
            List<String> vectorIds = new ArrayList<>();
            for (int i = 0; i < segments.size(); i++) {
                TextSegment segment = segments.get(i);
                segment.metadata().put("chunkIndex", String.valueOf(i));
                Embedding embedding = embeddingModel.embed(segment).content();
                String vectorId = embeddingStore.add(embedding, segment);
                vectorIds.add(vectorId);
            }

            // 5. 回写映射表
            List<DocChunkMappingPO> mappings = new ArrayList<>();
            for (int i = 0; i < vectorIds.size(); i++) {
                DocChunkMappingPO m = new DocChunkMappingPO();
                m.setDocumentId(doc.getId());
                m.setChunkIndex(i);
                m.setVectorId(vectorIds.get(i));
                mappings.add(m);
            }
            for (DocChunkMappingPO mapping : mappings) {
                chunkMappingMapper.insert(mapping);
            }
            documentMapper.updateEmbeddingStatus(doc.getId(), "SUCCESS");

        } catch (Exception e) {
            log.error("文档[{}]向量化失败", doc.getId(), e);
            documentMapper.updateEmbeddingStatus(doc.getId(), "FAILED");
        }
    }
}
