package com.example.ssechat.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.ssechat.common.AppException;
import com.example.ssechat.common.ErrorCode;
import com.example.ssechat.domain.DocDocumentPO;
import com.example.ssechat.dto.CreateDocumentRequest;
import com.example.ssechat.dto.DocumentVO;
import com.example.ssechat.dto.SaveDocumentRequest;
import com.example.ssechat.mapper.DocDocumentMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class DocumentService {

    private final DocDocumentMapper documentMapper;
    private final KnowledgeBaseService kbService;
    private final DocImageService imageService;
    private final RagIngestionService ragIngestionService;

    @Transactional
    public DocumentVO create(CreateDocumentRequest req, Long userId) {
        kbService.requireMember(req.getKnowledgeBaseId(), userId);

        DocDocumentPO doc = new DocDocumentPO();
        doc.setKnowledgeBaseId(req.getKnowledgeBaseId());
        doc.setTitle(req.getTitle());
        doc.setContentMarkdown(req.getContentMarkdown() != null ? req.getContentMarkdown() : "");
        doc.setIsPublic(req.getIsPublic() != null ? req.getIsPublic() : 0);
        doc.setChunkSize(req.getChunkSize() != null ? req.getChunkSize() : 500);
        doc.setChunkOverlap(req.getChunkOverlap() != null ? req.getChunkOverlap() : 50);
        doc.setCurrentVersion(1);
        doc.setEmbeddingStatus("PENDING");
        doc.setCreatorId(userId);
        documentMapper.insert(doc);
        return toVO(doc);
    }

    @Transactional
    public DocumentVO save(Long docId, SaveDocumentRequest req, Long userId) {
        DocDocumentPO doc = requireDocument(docId);
        kbService.requireMember(doc.getKnowledgeBaseId(), userId);

        doc.setTitle(req.getTitle());
        doc.setContentMarkdown(req.getContentMarkdown() != null ? req.getContentMarkdown() : "");
        doc.setIsPublic(req.getIsPublic() != null ? req.getIsPublic() : doc.getIsPublic());
        doc.setChunkSize(req.getChunkSize() != null ? req.getChunkSize() : doc.getChunkSize());
        doc.setChunkOverlap(req.getChunkOverlap() != null ? req.getChunkOverlap() : doc.getChunkOverlap());
        doc.setCurrentVersion(doc.getCurrentVersion() + 1);
        doc.setEmbeddingStatus("PENDING");
        documentMapper.updateById(doc);

        imageService.syncImageReferences(docId, doc.getContentMarkdown());
        return toVO(doc);
    }

    public void ingest(Long docId, Long userId) {
        DocDocumentPO doc = requireDocument(docId);
        kbService.requireMember(doc.getKnowledgeBaseId(), userId);
        ragIngestionService.ingestAsync(doc);
    }

    public DocumentVO getById(Long docId, Long userId) {
        DocDocumentPO doc = requireDocument(docId);
        kbService.requireMember(doc.getKnowledgeBaseId(), userId);
        return toVO(doc);
    }

    public List<DocumentVO> listByKnowledgeBase(Long kbId, Long userId) {
        kbService.requireMember(kbId, userId);
        return documentMapper.selectList(
                new LambdaQueryWrapper<DocDocumentPO>()
                        .eq(DocDocumentPO::getKnowledgeBaseId, kbId)
                        .orderByDesc(DocDocumentPO::getUpdateTime))
                .stream().map(this::toVO).collect(Collectors.toList());
    }

    @Transactional
    public void delete(Long docId, Long userId) {
        DocDocumentPO doc = requireDocument(docId);
        kbService.requireMember(doc.getKnowledgeBaseId(), userId);
        documentMapper.deleteById(docId);
    }

    private DocDocumentPO requireDocument(Long docId) {
        DocDocumentPO doc = documentMapper.selectById(docId);
        if (doc == null) throw new AppException(ErrorCode.NOT_FOUND, "文档不存在");
        return doc;
    }

    private DocumentVO toVO(DocDocumentPO doc) {
        return DocumentVO.builder()
                .id(doc.getId())
                .knowledgeBaseId(doc.getKnowledgeBaseId())
                .title(doc.getTitle())
                .contentMarkdown(doc.getContentMarkdown())
                .isPublic(doc.getIsPublic())
                .chunkSize(doc.getChunkSize())
                .chunkOverlap(doc.getChunkOverlap())
                .currentVersion(doc.getCurrentVersion())
                .embeddingStatus(doc.getEmbeddingStatus())
                .creatorId(doc.getCreatorId())
                .createTime(doc.getCreateTime())
                .updateTime(doc.getUpdateTime())
                .build();
    }
}
