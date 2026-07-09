package com.hellollm.model.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
@TableName("llm_message")
public class Message {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String uuid;

    private Long conversationId;

    private Long userId;

    private String role;

    private String content;

    private String model;

    private BigDecimal temperature;

    private BigDecimal topP;

    private Integer maxTokens;

    private Integer promptTokens;

    private Integer completionTokens;

    private Integer totalTokens;

    private Long parentMessageId;

    private String metadata;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime createdAt;
}
