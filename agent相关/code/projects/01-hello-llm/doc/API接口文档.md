# 项目 1：你好，LLM！- API 接口文档

---

## 一、接口概览

| 模块 | 接口数 | 说明 |
|------|--------|------|
| **认证模块** | 3 | 注册、登录、退出 |
| **会话模块** | 5 | 创建、查询、更新、删除、置顶 |
| **消息模块** | 3 | 发送消息、获取历史、流式对话 |
| **设置模块** | 2 | 获取设置、更新设置 |
| **统计模块** | 2 | Token 统计、费用统计 |

---

## 二、统一响应格式

### 2.1 成功响应

```json
{
    "code": 0,
    "message": "success",
    "data": { ... },
    "requestId": "req-uuid-123",
    "timestamp": 1720435200000
}
```

### 2.2 错误响应

```json
{
    "code": 40001,
    "message": "参数错误",
    "data": null,
    "requestId": "req-uuid-123",
    "timestamp": 1720435200000
}
```

### 2.3 错误码说明

| 错误码 | 说明 |
|--------|------|
| 0 | 成功 |
| 40001 | 参数错误 |
| 40002 | 缺少必需参数 |
| 40003 | 参数格式错误 |
| 40101 | 未认证 |
| 40102 | Token 已过期 |
| 40103 | Token 无效 |
| 40104 | 密码错误 |
| 40105 | 用户不存在 |
| 40106 | 用户已被禁用 |
| 40301 | 无权限访问 |
| 40401 | 资源不存在 |
| 40402 | 会话不存在 |
| 42001 | API Key 未配置 |
| 42002 | API Key 无效 |
| 42003 | 模型不支持 |
| 42005 | 请求过于频繁 |
| 50001 | 服务器内部错误 |
| 50003 | LLM 提供商错误 |

---

## 三、认证模块

### 3.1 用户注册

```
POST /api/v1/auth/register
Content-Type: application/json
```

**请求参数：**

| 参数 | 类型 | 必填 | 说明 |
|------|------|------|------|
| username | string | 是 | 用户名，3-50字符 |
| email | string | 是 | 邮箱地址 |
| password | string | 是 | 密码，6位以上，需包含字母和数字 |

**请求示例：**

```json
{
    "username": "testuser",
    "email": "test@example.com",
    "password": "Pass123456"
}
```

**响应示例 (201 Created)：**

```json
{
    "code": 0,
    "message": "success",
    "data": {
        "userId": "550e8400-e29b-41d4-a716-446655440000",
        "username": "testuser",
        "email": "test@example.com",
        "token": "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9..."
    }
}
```

---

### 3.2 用户登录

```
POST /api/v1/auth/login
Content-Type: application/json
```

**请求参数：**

| 参数 | 类型 | 必填 | 说明 |
|------|------|------|------|
| username | string | 是 | 用户名 |
| password | string | 是 | 密码 |

**请求示例：**

```json
{
    "username": "testuser",
    "password": "Pass123456"
}
```

**响应示例 (200 OK)：**

```json
{
    "code": 0,
    "message": "success",
    "data": {
        "userId": "550e8400-e29b-41d4-a716-446655440000",
        "username": "testuser",
        "email": "test@example.com",
        "token": "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9...",
        "expiresIn": 86400
    }
}
```

---

### 3.3 退出登录

```
POST /api/v1/auth/logout
Authorization: Bearer <token>
```

**响应示例 (200 OK)：**

```json
{
    "code": 0,
    "message": "success"
}
```

---

## 四、会话模块

### 4.1 创建会话

```
POST /api/v1/conversations
Authorization: Bearer <token>
Content-Type: application/json
```

**请求参数：**

| 参数 | 类型 | 必填 | 说明 |
|------|------|------|------|
| title | string | 否 | 对话标题，最大200字符 |
| systemPrompt | string | 否 | 系统提示词 |
| model | string | 否 | 模型，默认 gpt-3.5-turbo |
| temperature | number | 否 | 温度 0.0-2.0，默认 0.7 |
| topP | number | 否 | Top_P 0.0-1.0 |
| maxTokens | number | 否 | 最大 token 数 |

**请求示例：**

```json
{
    "title": "我的第一个对话",
    "systemPrompt": "你是一个专业的Python讲师",
    "model": "gpt-3.5-turbo",
    "temperature": 0.7,
    "topP": 0.9,
    "maxTokens": 2000
}
```

**响应示例 (201 Created)：**

```json
{
    "code": 0,
    "message": "success",
    "data": {
        "id": "conv-uuid-123",
        "title": "我的第一个对话",
        "currentModel": "gpt-3.5-turbo",
        "currentTemperature": 0.7,
        "currentTopP": 0.9,
        "currentMaxTokens": 2000,
        "isPinned": false,
        "createdAt": "2026-07-08 16:30:00"
    }
}
```

---

### 4.2 获取会话列表

```
GET /api/v1/conversations
Authorization: Bearer <token>
```

**查询参数：**

| 参数 | 类型 | 必填 | 说明 |
|------|------|------|------|
| page | number | 否 | 页码，默认 1 |
| size | number | 否 | 每页大小，默认 20，最大 100 |
| status | number | 否 | 状态：0-已归档 1-进行中，默认 1 |
| keyword | string | 否 | 标题关键字搜索 |

**响应示例 (200 OK)：**

```json
{
    "code": 0,
    "message": "success",
    "data": {
        "total": 50,
        "current": 1,
        "size": 20,
        "list": [
            {
                "id": "conv-uuid-123",
                "title": "我的第一个对话",
                "currentModel": "gpt-3.5-turbo",
                "currentTemperature": 0.7,
                "messageCount": 10,
                "totalTokens": 2500,
                "isPinned": true,
                "createdAt": "2026-07-08 16:30:00",
                "updatedAt": "2026-07-08 17:00:00",
                "lastMessage": "好的，请问还有什么问题？"
            },
            {
                "id": "conv-uuid-124",
                "title": "Python学习",
                "currentModel": "gpt-4",
                "currentTemperature": 0.5,
                "messageCount": 5,
                "totalTokens": 1500,
                "isPinned": false,
                "createdAt": "2026-07-07 10:00:00",
                "updatedAt": "2026-07-07 12:00:00",
                "lastMessage": "装饰器的基本用法是..."
            }
        ]
    }
}
```

---

### 4.3 获取会话详情

```
GET /api/v1/conversations/{conversationId}
Authorization: Bearer <token>
```

**路径参数：**

| 参数 | 类型 | 说明 |
|------|------|------|
| conversationId | string | 会话 UUID |

**响应示例 (200 OK)：**

```json
{
    "code": 0,
    "message": "success",
    "data": {
        "id": "conv-uuid-123",
        "title": "我的第一个对话",
        "systemPrompt": "你是一个专业的Python讲师",
        "currentModel": "gpt-3.5-turbo",
        "currentTemperature": 0.7,
        "currentTopP": 0.9,
        "currentMaxTokens": 2000,
        "messageCount": 10,
        "totalTokens": 2500,
        "isPinned": false,
        "createdAt": "2026-07-08 16:30:00",
        "updatedAt": "2026-07-08 17:00:00",
        "messages": [
            {
                "id": "msg-uuid-001",
                "role": "system",
                "content": "你是一个专业的Python讲师",
                "createdAt": "2026-07-08 16:30:00"
            },
            {
                "id": "msg-uuid-002",
                "role": "user",
                "content": "什么是装饰器？",
                "createdAt": "2026-07-08 16:30:05"
            },
            {
                "id": "msg-uuid-003",
                "role": "assistant",
                "content": "装饰器是Python的高级语法...",
                "model": "gpt-3.5-turbo",
                "temperature": 0.7,
                "promptTokens": 100,
                "completionTokens": 200,
                "totalTokens": 300,
                "createdAt": "2026-07-08 16:30:10"
            }
        ]
    }
}
```

---

### 4.4 更新会话

```
PUT /api/v1/conversations/{conversationId}
Authorization: Bearer <token>
Content-Type: application/json
```

**路径参数：**

| 参数 | 类型 | 说明 |
|------|------|------|
| conversationId | string | 会话 UUID |

**请求参数：**

| 参数 | 类型 | 必填 | 说明 |
|------|------|------|------|
| title | string | 否 | 对话标题 |
| systemPrompt | string | 否 | 系统提示词 |
| model | string | 否 | 模型 |
| temperature | number | 否 | 温度 |
| topP | number | 否 | Top_P |
| maxTokens | number | 否 | 最大 token 数 |
| isPinned | boolean | 否 | 是否置顶 |

**请求示例：**

```json
{
    "title": "新标题",
    "systemPrompt": "新的系统提示词",
    "model": "gpt-4",
    "temperature": 0.5,
    "topP": 0.8,
    "maxTokens": 3000,
    "isPinned": true
}
```

**响应示例 (200 OK)：**

```json
{
    "code": 0,
    "message": "success",
    "data": {
        "id": "conv-uuid-123",
        "title": "新标题",
        "currentModel": "gpt-4",
        "currentTemperature": 0.5,
        "updatedAt": "2026-07-08 18:00:00"
    }
}
```

---

### 4.5 删除会话

```
DELETE /api/v1/conversations/{conversationId}
Authorization: Bearer <token>
```

**路径参数：**

| 参数 | 类型 | 说明 |
|------|------|------|
| conversationId | string | 会话 UUID |

**响应示例 (200 OK)：**

```json
{
    "code": 0,
    "message": "success"
}
```

---

## 五、消息模块

### 5.1 发送消息（非流式）

```
POST /api/v1/chat
Authorization: Bearer <token>
Content-Type: application/json
```

**请求参数：**

| 参数 | 类型 | 必填 | 说明 |
|------|------|------|------|
| conversationId | string | 否 | 会话 ID，为空则创建新会话 |
| content | string | 是 | 用户消息内容 |
| model | string | 否 | 模型 |
| temperature | number | 否 | 温度 0.0-2.0 |
| topP | number | 否 | Top_P 0.0-1.0 |
| maxTokens | number | 否 | 最大 token 数 |
| systemPrompt | string | 否 | 系统提示词（仅新会话时生效） |

**请求示例：**

```json
{
    "conversationId": "conv-uuid-123",
    "content": "讲一个程序员笑话",
    "model": "gpt-3.5-turbo",
    "temperature": 0.7,
    "topP": 0.9,
    "maxTokens": 500
}
```

**响应示例 (200 OK)：**

```json
{
    "code": 0,
    "message": "success",
    "data": {
        "messageId": "msg-uuid-004",
        "conversationId": "conv-uuid-123",
        "content": "为什么程序员总是分不清万圣节和圣诞节？因为 Oct 31 = Dec 25",
        "model": "gpt-3.5-turbo",
        "temperature": 0.7,
        "tokenUsage": {
            "promptTokens": 50,
            "completionTokens": 80,
            "totalTokens": 130
        },
        "finishReason": "stop",
        "latencyMs": 1500,
        "createdAt": "2026-07-08 18:00:00"
    }
}
```

---

### 5.2 流式对话

```
POST /api/v1/chat/stream
Authorization: Bearer <token>
Content-Type: application/json
```

**请求参数：**

| 参数 | 类型 | 必填 | 说明 |
|------|------|------|------|
| conversationId | string | 否 | 会话 ID |
| content | string | 是 | 用户消息 |
| model | string | 否 | 模型 |
| temperature | number | 否 | 温度 |
| topP | number | 否 | Top_P |
| maxTokens | number | 否 | 最大 token 数 |
| systemPrompt | string | 否 | 系统提示词 |

**响应格式 (SSE - Server-Sent Events)：**

```
Content-Type: text/event-stream
```

**事件类型：**

| 事件 | 说明 | 数据格式 |
|------|------|----------|
| start | 开始生成 | `{"event": "start", "messageId": "msg-uuid-005"}` |
| token | 逐字输出 | `{"event": "token", "content": "你好"}` |
| finish | 生成完成 | `{"event": "finish", "tokenUsage": {...}, "latencyMs": 2000}` |
| error | 发生错误 | `{"event": "error", "code": 42001, "message": "API Key 无效"}` |
| done | 传输结束 | `{"event": "done"}` |

**响应示例：**

```
data: {"event": "start", "messageId": "msg-uuid-005", "conversationId": "conv-uuid-123"}

data: {"event": "token", "content": "好"}
data: {"event": "token", "content": "的"}
data: {"event": "token", "content": "，"}
data: {"event": "token", "content": "让"}
data: {"event": "token", "content": "我"}
data: {"event": "token", "content": "来"}
data: {"event": "token", "content": "讲"}
data: {"event": "token", "content": "一"}
...

data: {"event": "finish", "tokenUsage": {"promptTokens": 50, "completionTokens": 300, "totalTokens": 350}, "latencyMs": 2000}

data: {"event": "done"}
```

---

### 5.3 获取消息历史

```
GET /api/v1/conversations/{conversationId}/messages
Authorization: Bearer <token>
```

**路径参数：**

| 参数 | 类型 | 说明 |
|------|------|------|
| conversationId | string | 会话 UUID |

**查询参数：**

| 参数 | 类型 | 必填 | 说明 |
|------|------|------|------|
| page | number | 否 | 页码，默认 1 |
| size | number | 否 | 每页大小，默认 50 |
| role | string | 否 | 按角色筛选：system/user/assistant |

**响应示例 (200 OK)：**

```json
{
    "code": 0,
    "message": "success",
    "data": {
        "total": 100,
        "current": 1,
        "size": 50,
        "list": [
            {
                "id": "msg-uuid-001",
                "role": "user",
                "content": "什么是装饰器？",
                "createdAt": "2026-07-08 16:30:05"
            },
            {
                "id": "msg-uuid-002",
                "role": "assistant",
                "content": "装饰器是Python的高级语法...",
                "model": "gpt-3.5-turbo",
                "promptTokens": 100,
                "completionTokens": 200,
                "totalTokens": 300,
                "createdAt": "2026-07-08 16:30:10"
            },
            {
                "id": "msg-uuid-003",
                "role": "user",
                "content": "能举个具体例子吗？",
                "createdAt": "2026-07-08 16:35:00"
            },
            {
                "id": "msg-uuid-004",
                "role": "assistant",
                "content": "当然可以...",
                "model": "gpt-3.5-turbo",
                "promptTokens": 150,
                "completionTokens": 350,
                "totalTokens": 500,
                "createdAt": "2026-07-08 16:35:05"
            }
        ]
    }
}
```

---

## 六、设置模块

### 6.1 获取用户设置

```
GET /api/v1/settings
Authorization: Bearer <token>
```

**响应示例 (200 OK)：**

```json
{
    "code": 0,
    "message": "success",
    "data": {
        "defaultModel": "gpt-3.5-turbo",
        "defaultTemperature": 0.7,
        "defaultTopP": null,
        "defaultMaxTokens": null,
        "apiKeys": {
            "openai": "sk-****xxxx",
            "anthropic": "sk-ant****xxxx",
            "dashscope": "sk-****xxxx",
            "deepseek": "sk-****xxxx"
        }
    }
}
```

**说明：** API Key 脱敏显示，只显示前3位和后4位

---

### 6.2 更新用户设置

```
PUT /api/v1/settings
Authorization: Bearer <token>
Content-Type: application/json
```

**请求参数：**

| 参数 | 类型 | 必填 | 说明 |
|------|------|------|------|
| defaultModel | string | 否 | 默认模型 |
| defaultTemperature | number | 否 | 默认温度 0.0-2.0 |
| defaultTopP | number | 否 | 默认 Top_P 0.0-1.0 |
| defaultMaxTokens | number | 否 | 默认最大 token 数 |
| apiKeys | object | 否 | API Keys |

**请求示例：**

```json
{
    "defaultModel": "gpt-4",
    "defaultTemperature": 0.8,
    "defaultTopP": 0.95,
    "defaultMaxTokens": 4096,
    "apiKeys": {
        "openai": "sk-actual-key-here",
        "deepseek": "sk-actual-deepseek-key"
    }
}
```

**响应示例 (200 OK)：**

```json
{
    "code": 0,
    "message": "success"
}
```

---

## 七、统计模块

### 7.1 Token 使用统计

```
GET /api/v1/stats/tokens
Authorization: Bearer <token>
```

**查询参数：**

| 参数 | 类型 | 必填 | 说明 |
|------|------|------|------|
| startDate | string | 是 | 开始日期，格式：yyyy-MM-dd |
| endDate | string | 是 | 结束日期，格式：yyyy-MM-dd |
| groupBy | string | 否 | 分组方式：day/week/month，默认 day |

**响应示例 (200 OK)：**

```json
{
    "code": 0,
    "message": "success",
    "data": {
        "total": {
            "promptTokens": 50000,
            "completionTokens": 30000,
            "totalTokens": 80000
        },
        "byModel": {
            "gpt-3.5-turbo": 50000,
            "gpt-4": 30000
        },
        "byDay": [
            {"date": "2026-07-01", "tokens": 10000},
            {"date": "2026-07-02", "tokens": 15000},
            {"date": "2026-07-03", "tokens": 12000},
            {"date": "2026-07-04", "tokens": 18000},
            {"date": "2026-07-05", "tokens": 10000},
            {"date": "2026-07-06", "tokens": 8000},
            {"date": "2026-07-07", "tokens": 7000}
        ]
    }
}
```

---

### 7.2 费用统计

```
GET /api/v1/stats/cost
Authorization: Bearer <token>
```

**查询参数：**

| 参数 | 类型 | 必填 | 说明 |
|------|------|------|------|
| startDate | string | 是 | 开始日期，格式：yyyy-MM-dd |
| endDate | string | 是 | 结束日期，格式：yyyy-MM-dd |

**响应示例 (200 OK)：**

```json
{
    "code": 0,
    "message": "success",
    "data": {
        "totalCost": 1.25,
        "currency": "USD",
        "byModel": {
            "gpt-3.5-turbo": 0.50,
            "gpt-4": 0.75
        },
        "byProvider": {
            "openai": 1.25
        }
    }
}
```

---

## 八、模型列表

### 8.1 支持的模型

| 模型 | 提供商 | 上下文窗口 | 输入价格 | 输出价格 |
|------|--------|------------|----------|----------|
| gpt-3.5-turbo | OpenAI | 16K | $0.002/1K | $0.002/1K |
| gpt-4 | OpenAI | 8K | $0.03/1K | $0.06/1K |
| gpt-4-turbo | OpenAI | 128K | $0.01/1K | $0.03/1K |
| gpt-4o | OpenAI | 128K | $0.005/1K | $0.015/1K |
| claude-3-opus | Anthropic | 200K | $0.015/1K | $0.075/1K |
| claude-3-sonnet | Anthropic | 200K | $0.003/1K | $0.015/1K |
| claude-3-haiku | Anthropic | 200K | $0.00025/1K | $0.00125/1K |
| claude-3.5-sonnet | Anthropic | 200K | $0.003/1K | $0.015/1K |
| qwen-turbo | 通义千问 | 128K | ¥0.002/1K | ¥0.004/1K |
| qwen-plus | 通义千问 | 128K | ¥0.004/1K | ¥0.012/1K |
| qwen-max | 通义千问 | 128K | ¥0.02/1K | ¥0.06/1K |
| deepseek-chat | DeepSeek | 64K | $0.00027/1K | $0.0011/1K |
| deepseek-reasoner | DeepSeek | 64K | $0.00055/1K | $0.00219/1K |

---

## 九、WebSocket（可选扩展）

### 9.1 连接

```
WebSocket /ws/chat?token=<jwt_token>
```

### 9.2 客户端发送

```json
{
    "type": "chat",
    "data": {
        "conversationId": "conv-uuid-123",
        "content": "你好",
        "model": "gpt-3.5-turbo",
        "temperature": 0.7
    }
}
```

### 9.3 服务端推送

```json
{
    "type": "token",
    "data": {
        "content": "你"
    }
}
```

```json
{
    "type": "finish",
    "data": {
        "messageId": "msg-uuid-004",
        "conversationId": "conv-uuid-123",
        "tokenUsage": {
            "promptTokens": 50,
            "completionTokens": 80,
            "totalTokens": 130
        }
    }
}
```
