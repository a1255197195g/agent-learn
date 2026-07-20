package com.example.ssechat.controller;

import com.example.ssechat.common.AppException;
import com.example.ssechat.common.ErrorCode;
import com.example.ssechat.common.Result;
import com.example.ssechat.dto.CreateDocumentRequest;
import com.example.ssechat.dto.DocumentVO;
import com.example.ssechat.dto.SaveDocumentRequest;
import com.example.ssechat.service.DocumentService;
import com.example.ssechat.util.UserContext;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/rag/documents")
@RequiredArgsConstructor
public class DocumentController {

    private final DocumentService documentService;

    @PostMapping
    public Result<DocumentVO> create(@Valid @RequestBody CreateDocumentRequest req) {
        requireLogin();
        return Result.ok(documentService.create(req, UserContext.getUserId()));
    }

    @GetMapping
    public Result<List<DocumentVO>> listByKb(@RequestParam Long knowledgeBaseId) {
        requireLogin();
        return Result.ok(documentService.listByKnowledgeBase(knowledgeBaseId, UserContext.getUserId()));
    }

    @GetMapping("/{id}")
    public Result<DocumentVO> getById(@PathVariable Long id) {
        requireLogin();
        return Result.ok(documentService.getById(id, UserContext.getUserId()));
    }

    @PutMapping("/{id}")
    public Result<DocumentVO> save(@PathVariable Long id, @Valid @RequestBody SaveDocumentRequest req) {
        requireLogin();
        return Result.ok(documentService.save(id, req, UserContext.getUserId()));
    }

    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        requireLogin();
        documentService.delete(id, UserContext.getUserId());
        return Result.ok();
    }

    @PostMapping("/{id}/ingest")
    public Result<Void> ingest(@PathVariable Long id) {
        requireLogin();
        documentService.ingest(id, UserContext.getUserId());
        return Result.ok();
    }

    private void requireLogin() {
        if (UserContext.getUserIdOrNull() == null) {
            throw new AppException(ErrorCode.UNAUTHORIZED);
        }
    }
}
