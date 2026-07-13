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
@TableName("llm_user")
public class User {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String uuid;

    private String username;

    private String email;

    @TableField("password_hash")
    private String passwordHash;

    @TableField("openai_api_key")
    private String openaiApiKey;

    @TableField("anthropic_api_key")
    private String anthropicApiKey;

    @TableField("dashscope_api_key")
    private String dashscopeApiKey;

    @TableField("deepseek_api_key")
    private String deepseekApiKey;

    @TableField("default_model")
    private String defaultModel;

    @TableField("default_temperature")
    private BigDecimal defaultTemperature;

    private Integer status;

    @TableField("last_login_at")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime lastLoginAt;

    @TableField("created_at")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime createdAt;

    @TableField("updated_at")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime updatedAt;

    @TableField("deleted_at")
    @TableLogic
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime deletedAt;
}
