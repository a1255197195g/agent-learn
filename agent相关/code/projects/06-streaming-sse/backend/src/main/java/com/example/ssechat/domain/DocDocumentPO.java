package com.example.ssechat.domain;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("doc_document")
public class DocDocumentPO {

    @TableId(type = IdType.AUTO)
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
