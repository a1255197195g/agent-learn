# 项目 1：你好，LLM！- Java Model 类设计

---

## 一、项目结构

```
src/main/java/com/hellollm/
├── HelloLlmApplication.java
├── config/
│   └── AppConfig.java
├── model/
│   ├── entity/
│   │   ├── User.java
│   │   ├── Conversation.java
│   │   ├── Message.java
│   │   └── ApiLog.java
│   ├── dto/
│   │   ├── request/
│   │   │   ├── ChatRequest.java
│   │   │   ├── CreateConversationRequest.java
│   │   │   ├── LoginRequest.java
│   │   │   ├── RegisterRequest.java
│   │   │   ├── UpdateSettingsRequest.java
│   │   │   └── UpdateConversationRequest.java
│   │   └── response/
│   │       ├── ChatResponse.java
│   │       ├── ConversationListResponse.java
│   │       ├── ConversationDetailResponse.java
│   │       ├── MessageListResponse.java
│   │       ├── AuthResponse.java
│   │       ├── SettingsResponse.java
│   │       ├── TokenStatsResponse.java
│   │       └── CostStatsResponse.java
│   └── enums/
│       ├── RoleEnum.java
│       ├── ProviderEnum.java
│       └── ModelEnum.java
├── repository/
│   ├── UserRepository.java
│   ├── ConversationRepository.java
│   ├── MessageRepository.java
│   └── ApiLogRepository.java
├── service/
│   ├── ChatService.java
│   ├── ConversationService.java
│   ├── UserService.java
│   ├── AuthService.java
│   └── LlmProviderService.java
├── controller/
│   ├── ChatController.java
│   ├── ConversationController.java
│   ├── AuthController.java
│   └── SettingsController.java
└── common/
    ├── Result.java
    ├── ResultCode.java
    └── Constants.java
```

---

## 二、实体类 (Entity)

### 2.1 User.java

```java
package com.hellollm.model.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;
import lombok.Builder;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 用户实体类
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
@TableName("llm_user")
public class User {
    
    @TableId(type = IdType.AUTO)
    private Long id;
    
    /** 用户UUID */
    private String uuid;
    
    /** 用户名 */
    private String username;
    
    /** 邮箱 */
    private String email;
    
    /** 密码哈希 */
    private String passwordHash;
    
    /** OpenAI API Key */
    private String openaiApiKey;
    
    /** Anthropic API Key */
    private String anthropicApiKey;
    
    /** 阿里云通义 API Key */
    private String dashscopeApiKey;

    /** DeepSeek API Key */
    private String deepseekApiKey;

    /** 默认模型 */
    private String defaultModel;
    
    /** 默认温度 */
    private BigDecimal defaultTemperature;
    
    /** 状态：0-禁用 1-正常 */
    private Integer status;
    
    /** 最后登录时间 */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime lastLoginAt;
    
    /** 创建时间 */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime createdAt;
    
    /** 更新时间 */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime updatedAt;
    
    /** 删除时间（软删除） */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime deletedAt;
}
```

### 2.2 Conversation.java

```java
package com.hellollm.model.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;
import lombok.Builder;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 对话会话实体类
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
@TableName("llm_conversation")
public class Conversation {
    
    @TableId(type = IdType.AUTO)
    private Long id;
    
    /** 会话UUID */
    private String uuid;
    
    /** 用户ID */
    private Long userId;
    
    /** 对话标题 */
    private String title;
    
    /** 系统提示词 */
    private String systemPrompt;
    
    /** 当前使用模型 */
    private String currentModel;
    
    /** 当前温度 */
    private BigDecimal currentTemperature;
    
    /** 当前top_p */
    private BigDecimal currentTopP;
    
    /** 当前最大token数 */
    private Integer currentMaxTokens;
    
    /** 消息数量 */
    private Integer messageCount;
    
    /** 累计消耗tokens */
    private Integer totalTokens;
    
    /** 状态：0-已归档 1-进行中 */
    private Integer status;
    
    /** 是否置顶 */
    private Boolean isPinned;
    
    /** 创建时间 */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime createdAt;
    
    /** 更新时间 */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime updatedAt;
    
    /** 删除时间 */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime deletedAt;
    
    /** 消息列表（非数据库字段） */
    @TableField(exist = false)
    private List<Message> messages;
}
```

### 2.3 Message.java

```java
package com.hellollm.model.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;
import lombok.Builder;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 对话消息实体类
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
@TableName("llm_message")
public class Message {
    
    @TableId(type = IdType.AUTO)
    private Long id;
    
    /** 消息UUID */
    private String uuid;
    
    /** 会话ID */
    private Long conversationId;
    
    /** 用户ID（冗余优化） */
    private Long userId;
    
    /** 角色：system/user/assistant */
    private String role;
    
    /** 消息内容 */
    private String content;
    
    /** 使用的模型 */
    private String model;
    
    /** 温度参数 */
    private BigDecimal temperature;
    
    /** top_p参数 */
    private BigDecimal topP;
    
    /** 最大token数 */
    private Integer maxTokens;
    
    /** 输入token数 */
    private Integer promptTokens;
    
    /** 输出token数 */
    private Integer completionTokens;
    
    /** 总token数 */
    private Integer totalTokens;
    
    /** 父消息ID */
    private Long parentMessageId;
    
    /** 元数据（JSON字符串） */
    private String metadata;
    
    /** 创建时间 */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime createdAt;
}
```

### 2.4 ApiLog.java

```java
package com.hellollm.model.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;
import lombok.Builder;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * API调用日志实体类
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
@TableName("llm_api_log")
public class ApiLog {
    
    @TableId(type = IdType.AUTO)
    private Long id;
    
    /** 日志UUID */
    private String uuid;
    
    /** 用户ID */
    private Long userId;
    
    /** 会话ID */
    private Long conversationId;
    
    /** 消息ID */
    private Long messageId;
    
    /** API提供商：openai/anthropic/dashscope/deepseek */
    private String provider;
    
    /** 调用的模型 */
    private String model;
    
    /** API端点 */
    private String apiEndpoint;
    
    /** 请求token数 */
    private Integer requestTokens;
    
    /** 响应token数 */
    private Integer responseTokens;
    
    /** HTTP状态码 */
    private Integer statusCode;
    
    /** 错误码 */
    private String errorCode;
    
    /** 错误信息 */
    private String errorMessage;
    
    /** 延迟（毫秒） */
    private Integer latencyMs;
    
    /** 预估费用 */
    private BigDecimal estimatedCost;
    
    /** 创建时间 */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime createdAt;
}
```

---

## 三、请求 DTO (Request)

### 3.1 ChatRequest.java

```java
package com.hellollm.model.dto.request;

import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;
import lombok.Builder;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Max;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

/**
 * 聊天请求 DTO
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ChatRequest {
    
    /** 会话ID（新建对话时为空） */
    private String conversationId;
    
    /** 用户消息 */
    @NotBlank(message = "消息内容不能为空")
    private String content;
    
    /** 模型 */
    private String model;
    
    /** 温度参数 [0.0 - 2.0] */
    @Min(value = 0, message = "温度最小值为0")
    @Max(value = 2, message = "温度最大值为2")
    private BigDecimal temperature;
    
    /** Top_P 参数 [0.0 - 1.0] */
    @Min(value = 0, message = "top_p最小值为0")
    @Max(value = 1, message = "top_p最大值为1")
    private BigDecimal topP;
    
    /** 最大token数 */
    private Integer maxTokens;
    
    /** 历史消息（用于自定义上下文） */
    private List<MessageItem> history;
    
    /** 系统提示词 */
    private String systemPrompt;
    
    /** 是否流式输出 */
    private Boolean stream;
    
    /** 扩展参数 */
    private Map<String, Object> extraParams;
    
    /**
     * 消息项
     */
    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class MessageItem {
        private String role;
        private String content;
    }
}
```

### 3.2 CreateConversationRequest.java

```java
package com.hellollm.model.dto.request;

import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;
import lombok.Builder;

import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

/**
 * 创建会话请求 DTO
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CreateConversationRequest {
    
    /** 对话标题 */
    @Size(max = 200, message = "标题不超过200字符")
    private String title;
    
    /** 系统提示词 */
    private String systemPrompt;
    
    /** 模型 */
    private String model;
    
    /** 温度 */
    private BigDecimal temperature;
    
    /** Top_P */
    private BigDecimal topP;
    
    /** 最大token数 */
    private Integer maxTokens;
}
```

### 3.3 UpdateConversationRequest.java

```java
package com.hellollm.model.dto.request;

import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;
import lombok.Builder;

import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

/**
 * 更新会话请求 DTO
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class UpdateConversationRequest {
    
    /** 对话标题 */
    @Size(max = 200, message = "标题不超过200字符")
    private String title;
    
    /** 系统提示词 */
    private String systemPrompt;
    
    /** 模型 */
    private String model;
    
    /** 温度 */
    private BigDecimal temperature;
    
    /** Top_P */
    private BigDecimal topP;
    
    /** 最大token数 */
    private Integer maxTokens;
    
    /** 是否置顶 */
    private Boolean isPinned;
}
```

### 3.4 LoginRequest.java

```java
package com.hellollm.model.dto.request;

import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;
import lombok.Builder;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * 登录请求 DTO
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class LoginRequest {
    
    /** 用户名 */
    @NotBlank(message = "用户名不能为空")
    private String username;
    
    /** 密码 */
    @NotBlank(message = "密码不能为空")
    @Size(min = 6, message = "密码至少6位")
    private String password;
}
```

### 3.5 RegisterRequest.java

```java
package com.hellollm.model.dto.request;

import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;
import lombok.Builder;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * 注册请求 DTO
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class RegisterRequest {
    
    /** 用户名 */
    @NotBlank(message = "用户名不能为空")
    @Size(min = 3, max = 50, message = "用户名3-50字符")
    private String username;
    
    /** 邮箱 */
    @NotBlank(message = "邮箱不能为空")
    @Email(message = "邮箱格式不正确")
    private String email;
    
    /** 密码 */
    @NotBlank(message = "密码不能为空")
    @Size(min = 6, max = 100, message = "密码6-100字符")
    @Pattern(regexp = "^(?=.*[A-Za-z])(?=.*\\d).+$", 
             message = "密码必须包含字母和数字")
    private String password;
}
```

### 3.6 UpdateSettingsRequest.java

```java
package com.hellollm.model.dto.request;

import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;
import lombok.Builder;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Max;
import java.math.BigDecimal;
import java.util.Map;

/**
 * 更新设置请求 DTO
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class UpdateSettingsRequest {
    
    /** 默认模型 */
    private String defaultModel;
    
    /** 默认温度 */
    @Min(value = 0, message = "温度最小值为0")
    @Max(value = 2, message = "温度最大值为2")
    private BigDecimal defaultTemperature;
    
    /** 默认 Top_P */
    @Min(value = 0, message = "top_p最小值为0")
    @Max(value = 1, message = "top_p最大值为1")
    private BigDecimal defaultTopP;
    
    /** 默认最大token数 */
    private Integer defaultMaxTokens;
    
    /** API Keys */
    private Map<String, String> apiKeys;
}
```

---

## 四、响应 DTO (Response)

### 4.1 ChatResponse.java

```java
package com.hellollm.model.dto.response;

import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;
import lombok.Builder;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 聊天响应 DTO
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ChatResponse {
    
    /** 消息ID */
    private String messageId;
    
    /** 会话ID */
    private String conversationId;
    
    /** AI回复内容 */
    private String content;
    
    /** 使用的模型 */
    private String model;
    
    /** 实际使用的温度 */
    private BigDecimal temperature;
    
    /** Token统计 */
    private TokenUsage tokenUsage;
    
    /** 完成原因 */
    private String finishReason;
    
    /** 响应时间（毫秒） */
    private Long latencyMs;
    
    /** 创建时间 */
    private LocalDateTime createdAt;
    
    /**
     * Token使用量
     */
    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class TokenUsage {
        private Integer promptTokens;
        private Integer completionTokens;
        private Integer totalTokens;
    }
}
```

### 4.2 ConversationListResponse.java

```java
package com.hellollm.model.dto.response;

import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;
import lombok.Builder;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 会话列表响应 DTO
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ConversationListResponse {
    
    /** 总数 */
    private Long total;
    
    /** 当前页 */
    private Integer current;
    
    /** 每页大小 */
    private Integer size;
    
    /** 会话列表 */
    private List<ConversationItem> list;
    
    /**
     * 会话项
     */
    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class ConversationItem {
        private String id;
        private String title;
        private String currentModel;
        private BigDecimal currentTemperature;
        private Integer messageCount;
        private Integer totalTokens;
        private Boolean isPinned;
        private LocalDateTime createdAt;
        private LocalDateTime updatedAt;
        private String lastMessage;
    }
}
```

### 4.3 ConversationDetailResponse.java

```java
package com.hellollm.model.dto.response;

import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;
import lombok.Builder;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 会话详情响应 DTO
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ConversationDetailResponse {
    
    private String id;
    private String title;
    private String systemPrompt;
    private String currentModel;
    private BigDecimal currentTemperature;
    private BigDecimal currentTopP;
    private Integer currentMaxTokens;
    private Integer messageCount;
    private Integer totalTokens;
    private Boolean isPinned;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private List<MessageItem> messages;
    
    /**
     * 消息项
     */
    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class MessageItem {
        private String id;
        private String role;
        private String content;
        private String model;
        private BigDecimal temperature;
        private Integer promptTokens;
        private Integer completionTokens;
        private Integer totalTokens;
        private LocalDateTime createdAt;
    }
}
```

### 4.4 AuthResponse.java

```java
package com.hellollm.model.dto.response;

import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;
import lombok.Builder;

/**
 * 认证响应 DTO
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AuthResponse {
    
    /** 用户ID */
    private String userId;
    
    /** 用户名 */
    private String username;
    
    /** 邮箱 */
    private String email;
    
    /** JWT Token */
    private String token;
    
    /** 过期时间（秒） */
    private Long expiresIn;
}
```

### 4.5 SettingsResponse.java

```java
package com.hellollm.model.dto.response;

import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;
import lombok.Builder;

import java.math.BigDecimal;
import java.util.Map;

/**
 * 设置响应 DTO
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SettingsResponse {
    
    /** 默认模型 */
    private String defaultModel;
    
    /** 默认温度 */
    private BigDecimal defaultTemperature;
    
    /** 默认 Top_P */
    private BigDecimal defaultTopP;
    
    /** 默认最大 token 数 */
    private Integer defaultMaxTokens;
    
    /** API Keys（脱敏） */
    private Map<String, String> apiKeys;
}
```

### 4.6 TokenStatsResponse.java

```java
package com.hellollm.model.dto.response;

import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;
import lombok.Builder;

import java.util.List;
import java.util.Map;

/**
 * Token 统计响应 DTO
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class TokenStatsResponse {
    
    /** 总计 */
    private TokenTotal total;
    
    /** 按模型统计 */
    private Map<String, Integer> byModel;
    
    /** 按日期统计 */
    private List<DailyToken> byDay;
    
    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class TokenTotal {
        private Integer promptTokens;
        private Integer completionTokens;
        private Integer totalTokens;
    }
    
    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class DailyToken {
        private String date;
        private Integer tokens;
    }
}
```

### 4.7 CostStatsResponse.java

```java
package com.hellollm.model.dto.response;

import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;
import lombok.Builder;

import java.math.BigDecimal;
import java.util.Map;

/**
 * 费用统计响应 DTO
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CostStatsResponse {
    
    /** 总费用 */
    private BigDecimal totalCost;
    
    /** 货币单位 */
    private String currency;
    
    /** 按模型统计 */
    private Map<String, BigDecimal> byModel;
    
    /** 按提供商统计 */
    private Map<String, BigDecimal> byProvider;
}
```

---

## 五、枚举类 (Enum)

### 5.1 RoleEnum.java

```java
package com.hellollm.model.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 消息角色枚举
 */
@Getter
@AllArgsConstructor
public enum RoleEnum {
    
    SYSTEM("system", "系统"),
    USER("user", "用户"),
    ASSISTANT("assistant", "助手");
    
    private final String code;
    private final String desc;
    
    public static RoleEnum fromCode(String code) {
        for (RoleEnum role : values()) {
            if (role.getCode().equals(code)) {
                return role;
            }
        }
        throw new IllegalArgumentException("Unknown role: " + code);
    }
    
    public boolean isValid() {
        return this != null;
    }
}
```

### 5.2 ProviderEnum.java

```java
package com.hellollm.model.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * LLM 提供商枚举
 */
@Getter
@AllArgsConstructor
public enum ProviderEnum {
    
    OPENAI("openai", "OpenAI", "https://api.openai.com/v1"),
    ANTHROPIC("anthropic", "Anthropic Claude", "https://api.anthropic.com/v1"),
    DASHSCOPE("dashscope", "阿里云通义千问", "https://dashscope.aliyuncs.com/api/v1"),
    DEEPSEEK("deepseek", "DeepSeek", "https://api.deepseek.com/v1");
    
    private final String code;
    private final String name;
    private final String baseUrl;
    
    public static ProviderEnum fromCode(String code) {
        for (ProviderEnum provider : values()) {
            if (provider.getCode().equals(code)) {
                return provider;
            }
        }
        throw new IllegalArgumentException("Unknown provider: " + code);
    }
    
    public static ProviderEnum fromModel(String model) {
        if (model.startsWith("gpt") || model.startsWith("o1") || model.startsWith("o3")) {
            return OPENAI;
        } else if (model.startsWith("claude")) {
            return ANTHROPIC;
        } else if (model.startsWith("qwen")) {
            return DASHSCOPE;
        } else if (model.startsWith("deepseek")) {
            return DEEPSEEK;
        }
        return OPENAI;
    }
}
```

### 5.3 ModelEnum.java

```java
package com.hellollm.model.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 模型枚举
 */
@Getter
@AllArgsConstructor
public enum ModelEnum {
    
    // OpenAI
    GPT_3_5_TURBO("gpt-3.5-turbo", "openai", "OpenAI GPT-3.5 Turbo", 16385, 0.002, 0.002),
    GPT_4("gpt-4", "openai", "OpenAI GPT-4", 8192, 0.03, 0.06),
    GPT_4_TURBO("gpt-4-turbo", "openai", "OpenAI GPT-4 Turbo", 128000, 0.01, 0.03),
    GPT_4_O("gpt-4o", "openai", "OpenAI GPT-4o", 128000, 0.005, 0.015),
    
    // Anthropic
    CLAUDE_3_OPUS("claude-3-opus", "anthropic", "Claude 3 Opus", 200000, 0.015, 0.075),
    CLAUDE_3_SONNET("claude-3-sonnet", "anthropic", "Claude 3 Sonnet", 200000, 0.003, 0.015),
    CLAUDE_3_HAIKU("claude-3-haiku", "anthropic", "Claude 3 Haiku", 200000, 0.00025, 0.00125),
    CLAUDE_3_5_SONNET("claude-3-5-sonnet", "anthropic", "Claude 3.5 Sonnet", 200000, 0.003, 0.015),
    
    // 阿里云通义
    QWEN_TURBO("qwen-turbo", "dashscope", "通义千问 Turbo", 128000, 0.002, 0.004),
    QWEN_PLUS("qwen-plus", "dashscope", "通义千问 Plus", 128000, 0.004, 0.012),
    QWEN_MAX("qwen-max", "dashscope", "通义千问 Max", 128000, 0.02, 0.06),

    // DeepSeek
    DEEPSEEK_CHAT("deepseek-chat", "deepseek", "DeepSeek-V3 通用对话", 64000, 0.00027, 0.0011),
    DEEPSEEK_REASONER("deepseek-reasoner", "deepseek", "DeepSeek-R1 推理模型", 64000, 0.00055, 0.00219);
    
    private final String code;
    private final String provider;
    private final String name;
    private final Integer maxTokens;
    private final Double inputPrice;  // 每1K token价格（美元）
    private final Double outputPrice; // 每1K token价格（美元）
    
    public static ModelEnum fromCode(String code) {
        for (ModelEnum model : values()) {
            if (model.getCode().equals(code)) {
                return model;
            }
        }
        throw new IllegalArgumentException("Unknown model: " + code);
    }
    
    /**
     * 计算费用
     */
    public Double calculateCost(int promptTokens, int completionTokens) {
        return (promptTokens / 1000.0) * inputPrice + 
               (completionTokens / 1000.0) * outputPrice;
    }
    
    /**
     * 获取提供商
     */
    public ProviderEnum getProviderEnum() {
        return ProviderEnum.fromCode(this.provider);
    }
}
```

---

## 六、统一响应封装

### 6.1 Result.java

```java
package com.hellollm.common;

import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;
import lombok.Builder;

import java.io.Serializable;

/**
 * 统一响应结果
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Result<T> implements Serializable {
    
    private static final long serialVersionUID = 1L;
    
    /** 状态码 */
    private Integer code;
    
    /** 消息 */
    private String message;
    
    /** 数据 */
    private T data;
    
    /** 请求ID */
    private String requestId;
    
    /** 时间戳 */
    private Long timestamp;
    
    public static <T> Result<T> success() {
        return success(null);
    }
    
    public static <T> Result<T> success(T data) {
        return Result.<T>builder()
                .code(0)
                .message("success")
                .data(data)
                .timestamp(System.currentTimeMillis())
                .build();
    }
    
    public static <T> Result<T> success(String message, T data) {
        return Result.<T>builder()
                .code(0)
                .message(message)
                .data(data)
                .timestamp(System.currentTimeMillis())
                .build();
    }
    
    public static <T> Result<T> error(String message) {
        return Result.<T>builder()
                .code(500)
                .message(message)
                .timestamp(System.currentTimeMillis())
                .build();
    }
    
    public static <T> Result<T> error(Integer code, String message) {
        return Result.<T>builder()
                .code(code)
                .message(message)
                .timestamp(System.currentTimeMillis())
                .build();
    }
}
```

### 6.2 ResultCode.java

```java
package com.hellollm.common;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 响应码枚举
 */
@Getter
@AllArgsConstructor
public enum ResultCode {
    
    // 成功
    SUCCESS(0, "success"),
    
    // 参数错误 40xxx
    PARAM_ERROR(40001, "参数错误"),
    PARAM_MISSING(40002, "缺少必需参数"),
    PARAM_INVALID(40003, "参数格式错误"),
    
    // 认证错误 401xx
    UNAUTHORIZED(40101, "未认证"),
    TOKEN_EXPIRED(40102, "Token 已过期"),
    TOKEN_INVALID(40103, "Token 无效"),
    PASSWORD_ERROR(40104, "密码错误"),
    USER_NOT_EXIST(40105, "用户不存在"),
    USER_DISABLED(40106, "用户已被禁用"),
    
    // 权限错误 403xx
    FORBIDDEN(40301, "无权限访问"),
    
    // 资源错误 404xx
    RESOURCE_NOT_FOUND(40401, "资源不存在"),
    CONVERSATION_NOT_FOUND(40402, "会话不存在"),
    MESSAGE_NOT_FOUND(40403, "消息不存在"),
    
    // 业务错误 42xxx
    API_KEY_NOT_CONFIG(42001, "API Key 未配置"),
    API_KEY_INVALID(42002, "API Key 无效"),
    MODEL_NOT_SUPPORTED(42003, "模型不支持"),
    QUOTA_EXCEEDED(42004, "配额超限"),
    RATE_LIMITED(42005, "请求过于频繁"),
    
    // 服务器错误 50xxx
    INTERNAL_ERROR(50001, "服务器内部错误"),
    SERVICE_UNAVAILABLE(50002, "服务暂不可用"),
    LLM_PROVIDER_ERROR(50003, "LLM 提供商错误");
    
    private final Integer code;
    private final String message;
}
```

### 6.3 Constants.java

```java
package com.hellollm.common;

/**
 * 常量类
 */
public class Constants {
    
    // JWT
    public static final String JWT_SECRET = "your-secret-key-change-in-production";
    public static final Long JWT_EXPIRATION = 86400000L; // 24小时
    
    // 默认值
    public static final String DEFAULT_MODEL = "gpt-3.5-turbo";
    public static final Double DEFAULT_TEMPERATURE = 0.7;
    public static final Integer DEFAULT_MAX_TOKENS = 4096;
    
    // 分页
    public static final Integer DEFAULT_PAGE = 1;
    public static final Integer DEFAULT_PAGE_SIZE = 20;
    public static final Integer MAX_PAGE_SIZE = 100;
    
    // Redis Key 前缀
    public static final String REDIS_PREFIX_USER = "user:";
    public static final String REDIS_PREFIX_TOKEN = "token:";
    public static final String REDIS_PREFIX_CONVERSATION = "conversation:";
    
    private Constants() {
        throw new IllegalStateException("Constant class");
    }
}
```

---

## 七、Repository 接口

### 7.1 UserRepository.java

```java
package com.hellollm.repository;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.hellollm.model.entity.User;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.Optional;

/**
 * 用户 Mapper
 */
@Mapper
public interface UserRepository extends BaseMapper<User> {
    
    /**
     * 根据用户名查询
     */
    User findByUsername(@Param("username") String username);
    
    /**
     * 根据邮箱查询
     */
    User findByEmail(@Param("email") String email);
    
    /**
     * 根据UUID查询
     */
    User findByUuid(@Param("uuid") String uuid);
}
```

### 7.2 ConversationRepository.java

```java
package com.hellollm.repository;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.hellollm.model.entity.Conversation;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Optional;

/**
 * 会话 Mapper
 */
@Mapper
public interface ConversationRepository extends BaseMapper<Conversation> {
    
    /**
     * 分页查询用户会话
     */
    IPage<Conversation> findByUserId(Page<Conversation> page, @Param("userId") Long userId);
    
    /**
     * 根据UUID查询
     */
    Conversation findByUuid(@Param("uuid") String uuid);
    
    /**
     * 查询用户置顶会话
     */
    List<Conversation> findPinnedByUserId(@Param("userId") Long userId);
    
    /**
     * 更新消息数和Token数
     */
    void updateStats(@Param("id") Long id, @Param("messageCount") Integer messageCount, 
                     @Param("totalTokens") Integer totalTokens);
}
```

### 7.3 MessageRepository.java

```java
package com.hellollm.repository;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.hellollm.model.entity.Message;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Optional;

/**
 * 消息 Mapper
 */
@Mapper
public interface MessageRepository extends BaseMapper<Message> {
    
    /**
     * 分页查询会话消息
     */
    IPage<Message> findByConversationId(Page<Message> page, @Param("conversationId") Long conversationId);
    
    /**
     * 查询会话所有消息（按时间排序）
     */
    List<Message> findAllByConversationIdOrderByCreatedAt(@Param("conversationId") Long conversationId);
    
    /**
     * 获取会话最后一条消息
     */
    Message findLastByConversationId(@Param("conversationId") Long conversationId);
    
    /**
     * 统计会话消息数
     */
    Integer countByConversationId(@Param("conversationId") Long conversationId);
    
    /**
     * 统计会话 Token 总数
     */
    Integer sumTokensByConversationId(@Param("conversationId") Long conversationId);
}
```

### 7.4 ApiLogRepository.java

```java
package com.hellollm.repository;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.hellollm.model.entity.ApiLog;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/**
 * API日志 Mapper
 */
@Mapper
public interface ApiLogRepository extends BaseMapper<ApiLog> {
    
    /**
     * 分页查询用户日志
     */
    IPage<ApiLog> findByUserId(Page<ApiLog> page, @Param("userId") Long userId);
    
    /**
     * 统计日期范围内的 Token
     */
    Map<String, Integer> sumTokensByDateRange(@Param("userId") Long userId,
                                                @Param("startDate") LocalDateTime startDate,
                                                @Param("endDate") LocalDateTime endDate);
    
    /**
     * 按模型统计 Token
     */
    List<Map<String, Object>> groupByModel(@Param("userId") Long userId,
                                            @Param("startDate") LocalDateTime startDate,
                                            @Param("endDate") LocalDateTime endDate);
    
    /**
     * 按日期统计 Token
     */
    List<Map<String, Object>> groupByDate(@Param("userId") Long userId,
                                          @Param("startDate") LocalDateTime startDate,
                                          @Param("endDate") LocalDateTime endDate);
    
    /**
     * 统计总费用
     */
    java.math.BigDecimal sumCostByDateRange(@Param("userId") Long userId,
                                            @Param("startDate") LocalDateTime startDate,
                                            @Param("endDate") LocalDateTime endDate);
}
```
