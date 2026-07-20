package com.example.ssechat.dto;

import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@Builder
public class DocumentVO {
    private Long id;
    private Long knowledgeBaseId;
    private String title;
    private String contentMarkdown;
    private Integer isPublic;
    private Integer chunkSize;
    private Integer chunkOverlap;
    private Integer currentVersion;
    private String embeddingStatus;
    private Long creatorId;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
