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
@TableName("llm_api_log")
public class ApiLog {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String uuid;

    private Long userId;

    private Long conversationId;

    private Long messageId;

    private String provider;

    private String model;

    private String apiEndpoint;

    private Integer requestTokens;

    private Integer responseTokens;

    private Integer statusCode;

    private String errorCode;

    private String errorMessage;

    private Integer latencyMs;

    private BigDecimal estimatedCost;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime createdAt;
}
