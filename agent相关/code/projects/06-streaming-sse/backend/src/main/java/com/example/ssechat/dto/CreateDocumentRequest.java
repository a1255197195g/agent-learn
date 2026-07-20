package com.example.ssechat.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Data;

@Data
public class CreateDocumentRequest {

    @NotNull
    private Long knowledgeBaseId;

    @NotBlank
    private String title;

    private String contentMarkdown = "";

    private Integer isPublic = 0;

    @Positive
    private Integer chunkSize = 500;

    @Positive
    private Integer chunkOverlap = 50;
}
