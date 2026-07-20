package com.example.ssechat.dto;

import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@Builder
public class KnowledgeBaseVO {
    private Long id;
    private String name;
    private String description;
    private Long creatorId;
    private String roleCode;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
