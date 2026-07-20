package com.example.ssechat.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.ssechat.domain.DocImagePO;
import com.example.ssechat.mapper.DocImageMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
@RequiredArgsConstructor
@Slf4j
public class DocImageService {

    private static final Pattern MARKDOWN_IMAGE_PATTERN = Pattern.compile("!\\[[^\\]]*]\\(([^)]+)\\)");

    private final DocImageMapper imageMapper;
    private final FileStorageService fileStorageService;

    @Transactional
    public void syncImageReferences(Long documentId, String contentMarkdown) {
        Set<String> referencedUrls = new HashSet<>();
        Matcher matcher = MARKDOWN_IMAGE_PATTERN.matcher(contentMarkdown);
        while (matcher.find()) {
            referencedUrls.add(matcher.group(1));
        }

        if (!referencedUrls.isEmpty()) {
            imageMapper.markUsed(documentId, referencedUrls);
        }
        // 之前引用过、这次不再出现的图片退回UPLOADED，等待定时清理
        imageMapper.markUnusedExcept(documentId, referencedUrls);
    }

    @Scheduled(cron = "0 0 3 * * ?")
    public void cleanupOrphanImages() {
        LocalDateTime threshold = LocalDateTime.now().minusHours(24);
        List<DocImagePO> orphans = imageMapper.listOrphans(threshold);
        for (DocImagePO image : orphans) {
            try {
                fileStorageService.delete(image.getStorageKey());
                imageMapper.deleteById(image.getId());
            } catch (Exception e) {
                log.error("清理孤儿图片失败: id={}", image.getId(), e);
            }
        }
        if (!orphans.isEmpty()) {
            log.info("清理孤儿图片 {} 张", orphans.size());
        }
    }
}
