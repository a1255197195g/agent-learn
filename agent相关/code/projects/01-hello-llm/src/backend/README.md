# Hello LLM Backend

LLM 聊天机器人后端服务，基于 Spring Boot 3.x 构建。

## 技术栈

- **Java 17+ / Spring Boot 3.2**
- **MyBatis-Plus** - ORM 框架
- **MySQL 8.0+** - 关系型数据库
- **Redis** - 缓存
- **Spring Security + JWT** - 认证授权
- **Swagger/OpenAPI 3** - API 文档

## 项目结构

```
src/main/java/com/hellollm/
├── HelloLlmApplication.java     # 应用入口
├── config/                      # 配置类
│   ├── SecurityConfig.java     # 安全配置
│   ├── CorsConfig.java         # 跨域配置
│   ├── RedisConfig.java        # Redis 配置
│   └── JwtUtils.java           # JWT 工具类
├── filter/                      # 过滤器
│   └── JwtAuthenticationFilter.java
├── controller/                  # 控制器层
│   ├── AuthController.java      # 认证接口
│   ├── ChatController.java      # 聊天接口
│   ├── ConversationController.java
│   ├── SettingsController.java
│   └── StatsController.java
├── service/                     # 服务层
│   ├── AuthService.java
│   ├── ChatService.java
│   ├── ConversationService.java
│   ├── SettingsService.java
│   └── StatsService.java
├── provider/                    # LLM 适配器
│   ├── LlmProvider.java        # 抽象接口
│   ├── OpenAiProvider.java     # OpenAI 实现
│   ├── AnthropicProvider.java  # Claude 实现
│   └── DashScopeProvider.java  # 通义千问实现
├── model/
│   ├── entity/                 # 实体类
│   ├── dto/                   # DTO 类
│   └── enums/                 # 枚举类
├── repository/                  # 数据访问层
├── common/                     # 公共组件
│   ├── Result.java
│   ├── ResultCode.java
│   └── Constants.java
└── exception/                  # 异常处理
```

## 快速开始

### 1. 环境要求

- JDK 17+
- Maven 3.8+
- MySQL 8.0+
- Redis 6.0+

### 2. 创建数据库

```bash
mysql -u root -p < sql/init.sql
```

### 3. 配置环境变量

```bash
export DB_PASSWORD=your_db_password
export JWT_SECRET=your-jwt-secret-key
export OPENAI_API_KEY=your-openai-key
export ANTHROPIC_API_KEY=your-anthropic-key
export DASHSCOPE_API_KEY=your-dashscope-key
```

### 4. 启动应用

```bash
mvn spring-boot:run
```

### 5. 访问 API 文档

- Swagger UI: http://localhost:8080/api/swagger-ui.html
- API Docs: http://localhost:8080/api/v3/api-docs

## API 接口

### 认证模块

| 接口 | 方法 | 路径 | 说明 |
|------|------|------|------|
| 注册 | POST | /v1/auth/register | 用户注册 |
| 登录 | POST | /v1/auth/login | 用户登录 |
| 退出 | POST | /v1/auth/logout | 退出登录 |

### 会话模块

| 接口 | 方法 | 路径 | 说明 |
|------|------|------|------|
| 创建会话 | POST | /v1/conversations | 新建对话 |
| 会话列表 | GET | /v1/conversations | 获取列表 |
| 会话详情 | GET | /v1/conversations/{id} | 获取详情 |
| 更新会话 | PUT | /v1/conversations/{id} | 更新配置 |
| 删除会话 | DELETE | /v1/conversations/{id} | 删除会话 |

### 聊天模块

| 接口 | 方法 | 路径 | 说明 |
|------|------|------|------|
| 发送消息 | POST | /v1/chat | 非流式对话 |
| 消息历史 | GET | /v1/chat/conversations/{id}/messages | 获取历史 |

### 设置模块

| 接口 | 方法 | 路径 | 说明 |
|------|------|------|------|
| 获取设置 | GET | /v1/settings | 用户设置 |
| 更新设置 | PUT | /v1/settings | 更新偏好 |

### 统计模块

| 接口 | 方法 | 路径 | 说明 |
|------|------|------|------|
| Token统计 | GET | /v1/stats/tokens | 使用统计 |
| 费用统计 | GET | /v1/stats/cost | 费用统计 |

## 支持的模型

### OpenAI

- gpt-3.5-turbo
- gpt-4
- gpt-4-turbo
- gpt-4o

### Anthropic

- claude-3-opus
- claude-3-sonnet
- claude-3-haiku
- claude-3.5-sonnet

### 通义千问

- qwen-turbo
- qwen-plus
- qwen-max

## 配置说明

详细配置见 `src/main/resources/application.yml`：

```yaml
hello-llm:
  jwt:
    secret: ${JWT_SECRET}
    expiration: 86400000  # 24小时
  llm:
    openai:
      api-key: ${OPENAI_API_KEY}
      base-url: https://api.openai.com/v1
    anthropic:
      api-key: ${ANTHROPIC_API_KEY}
    dashscope:
      api-key: ${DASHSCOPE_API_KEY}
```
