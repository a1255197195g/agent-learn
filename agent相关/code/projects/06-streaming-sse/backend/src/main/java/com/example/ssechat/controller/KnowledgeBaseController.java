package com.example.ssechat.controller;

import com.example.ssechat.common.AppException;
import com.example.ssechat.common.ErrorCode;
import com.example.ssechat.common.Result;
import com.example.ssechat.dto.AddMemberRequest;
import com.example.ssechat.dto.CreateKnowledgeBaseRequest;
import com.example.ssechat.dto.KnowledgeBaseVO;
import com.example.ssechat.service.KnowledgeBaseService;
import com.example.ssechat.util.UserContext;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/rag/knowledge-bases")
@RequiredArgsConstructor
public class KnowledgeBaseController {

    private final KnowledgeBaseService kbService;

    @PostMapping
    public Result<KnowledgeBaseVO> create(@Valid @RequestBody CreateKnowledgeBaseRequest req) {
        requireLogin();
        return Result.ok(kbService.create(req, UserContext.getUserId()));
    }

    @GetMapping
    public Result<List<KnowledgeBaseVO>> listMine() {
        requireLogin();
        return Result.ok(kbService.listMyKnowledgeBases(UserContext.getUserId()));
    }

    @GetMapping("/{kbId}")
    public Result<KnowledgeBaseVO> getById(@PathVariable Long kbId) {
        requireLogin();
        return Result.ok(kbService.getById(kbId, UserContext.getUserId()));
    }

    @PostMapping("/{kbId}/members")
    public Result<Void> addMember(@PathVariable Long kbId, @Valid @RequestBody AddMemberRequest req) {
        requireLogin();
        kbService.addMember(kbId, req, UserContext.getUserId());
        return Result.ok();
    }

    @DeleteMapping("/{kbId}/members/{userId}")
    public Result<Void> removeMember(@PathVariable Long kbId, @PathVariable Long userId) {
        requireLogin();
        kbService.removeMember(kbId, userId, UserContext.getUserId());
        return Result.ok();
    }

    private void requireLogin() {
        if (UserContext.getUserIdOrNull() == null) {
            throw new AppException(ErrorCode.UNAUTHORIZED);
        }
    }
}
