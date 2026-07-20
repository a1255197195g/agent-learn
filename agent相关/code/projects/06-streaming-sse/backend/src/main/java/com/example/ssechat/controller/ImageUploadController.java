package com.example.ssechat.controller;

import com.example.ssechat.common.AppException;
import com.example.ssechat.common.ErrorCode;
import com.example.ssechat.common.Result;
import com.example.ssechat.domain.DocImagePO;
import com.example.ssechat.dto.UploadImageResponse;
import com.example.ssechat.mapper.DocImageMapper;
import com.example.ssechat.mapper.DocKnowledgeBaseMemberMapper;
import com.example.ssechat.service.FileStorageService;
import com.example.ssechat.util.UserContext;
import lombok.RequiredArgsConstructor;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.Set;
import java.util.UUID;

@RestController
@RequestMapping("/api/rag/images")
@RequiredArgsConstructor
public class ImageUploadController {

    private static final Set<String> ALLOWED_TYPES = Set.of("image/png", "image/jpeg", "image/gif", "image/webp");
    private static final long MAX_SIZE = 5 * 1024 * 1024L;

    private final FileStorageService fileStorageService;
    private final DocKnowledgeBaseMemberMapper memberMapper;
    private final DocImageMapper imageMapper;

    @PostMapping("/upload")
    public Result<UploadImageResponse> upload(
            @RequestParam("file") MultipartFile file,
            @RequestParam("knowledgeBaseId") Long knowledgeBaseId) throws IOException {

        if (UserContext.getUserIdOrNull() == null) throw new AppException(ErrorCode.UNAUTHORIZED);
        if (!ALLOWED_TYPES.contains(file.getContentType())) {
            throw new AppException(ErrorCode.BAD_REQUEST, "不支持的图片格式，仅支持 png/jpeg/gif/webp");
        }
        if (file.getSize() > MAX_SIZE) {
            throw new AppException(ErrorCode.BAD_REQUEST, "图片大小不能超过5MB");
        }
        if (memberMapper.existsCount(knowledgeBaseId, UserContext.getUserId()) == 0) {
            throw new AppException(ErrorCode.FORBIDDEN, "无权向该知识库上传图片");
        }

        String ext = StringUtils.getFilenameExtension(file.getOriginalFilename());
        String storageKey = "kb/%d/%s%s".formatted(
                knowledgeBaseId,
                UUID.randomUUID(),
                ext != null ? "." + ext : "");

        String url = fileStorageService.upload(storageKey, file.getInputStream(),
                file.getSize(), file.getContentType());

        DocImagePO image = new DocImagePO();
        image.setKnowledgeBaseId(knowledgeBaseId);
        image.setStorageKey(storageKey);
        image.setUrl(url);
        image.setStatus("UPLOADED");
        image.setUploaderId(UserContext.getUserId());
        imageMapper.insert(image);

        return Result.ok(new UploadImageResponse(url));
    }
}
