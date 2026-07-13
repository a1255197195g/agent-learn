# 项目 1：你好，LLM！- SQL 设计文档

---

## 一、数据库设计原则

| 原则 | 说明 |
|------|------|
| **表命名** | 小写下划线分隔，如 `llm_conversation` |
| **主键** | 使用自增 BIGINT + UUID 组合 |
| **时间戳** | 所有表包含 `created_at` 和 `updated_at` |
| **软删除** | 使用 `deleted_at` 而非物理删除 |
| **索引** | 频繁查询字段建立索引 |

---

## 二、ER 图

```
┌─────────────────┐       ┌──────────────────────┐
│   llm_user     │       │  llm_conversation    │
├─────────────────┤       ├──────────────────────┤
│ id (PK)         │──┐    │ id (PK)              │
│ username        │  │    │ user_id (FK)         │◄─┐
│ email           │  └───►│ title                │  │
│ api_key_config  │       │ system_prompt        │  │
└─────────────────┘       │ current_model        │  │
        │                 │ current_temperature │  │
        │                 │ created_at           │  │
        │                 └──────────────────────┘  │
        │                          │                │
        │                          │ 1:N            │
        │                          ▼                │
        │                 ┌──────────────────────┐  │
        │                 │  llm_message         │  │
        │                 ├──────────────────────┤  │
        │                 │ id (PK)              │  │
        └────────────────►│ conversation_id (FK)│──┘
                         │ role (system/user/   │
                         │       assistant)      │
                         │ content              │
                         │ model                │
                         │ temperature          │
                         │ token_count          │
                         │ created_at            │
                         └──────────────────────┘
```

---

## 三、MySQL 建表语句

```sql
-- =====================================================
-- 数据库：hello_llm
-- 描述：LLM 聊天机器人数据库
-- =====================================================
CREATE DATABASE IF NOT EXISTS hello_llm
    DEFAULT CHARACTER SET utf8mb4
    DEFAULT COLLATE utf8mb4_unicode_ci;

USE hello_llm;

-- =====================================================
-- 表 1：用户表
-- =====================================================
DROP TABLE IF EXISTS llm_user;
CREATE TABLE llm_user (
    id              BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键ID',
    uuid            CHAR(36) NOT NULL COMMENT '用户UUID',
    username        VARCHAR(50) NOT NULL COMMENT '用户名',
    email           VARCHAR(100) NOT NULL COMMENT '邮箱',
    password_hash   VARCHAR(255) NOT NULL COMMENT '密码哈希',
    
    -- API 配置（JSON 格式存储）
    openai_api_key     VARCHAR(255) DEFAULT NULL COMMENT 'OpenAI API Key',
    anthropic_api_key  VARCHAR(255) DEFAULT NULL COMMENT 'Anthropic API Key',
    dashscope_api_key  VARCHAR(255) DEFAULT NULL COMMENT '阿里云通义 API Key',
    deepseek_api_key   VARCHAR(255) DEFAULT NULL COMMENT 'DeepSeek API Key',
    
    -- 用户偏好设置
    default_model      VARCHAR(50) DEFAULT 'gpt-3.5-turbo' COMMENT '默认模型',
    default_temperature DECIMAL(3,2) DEFAULT 0.70 COMMENT '默认温度',
    
    -- 状态
    status         TINYINT DEFAULT 1 COMMENT '状态：0-禁用 1-正常',
    last_login_at  DATETIME DEFAULT NULL COMMENT '最后登录时间',
    
    -- 时间戳
    created_at     DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at     DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    deleted_at     DATETIME DEFAULT NULL COMMENT '删除时间（软删除）',
    
    PRIMARY KEY (id),
    UNIQUE KEY uk_uuid (uuid),
    UNIQUE KEY uk_username (username),
    UNIQUE KEY uk_email (email)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='用户表';


-- =====================================================
-- 表 2：对话会话表
-- =====================================================
DROP TABLE IF EXISTS llm_conversation;
CREATE TABLE llm_conversation (
    id                  BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键ID',
    uuid                CHAR(36) NOT NULL COMMENT '会话UUID',
    user_id             BIGINT UNSIGNED NOT NULL COMMENT '用户ID',
    
    -- 对话基本信息
    title               VARCHAR(200) DEFAULT '新对话' COMMENT '对话标题',
    system_prompt       TEXT COMMENT '系统提示词',
    
    -- 当前配置状态
    current_model       VARCHAR(50) NOT NULL DEFAULT 'gpt-3.5-turbo' COMMENT '当前使用模型',
    current_temperature DECIMAL(3,2) NOT NULL DEFAULT 0.70 COMMENT '当前温度',
    current_top_p       DECIMAL(3,2) DEFAULT NULL COMMENT '当前top_p',
    current_max_tokens  INT UNSIGNED DEFAULT NULL COMMENT '当前最大token数',
    
    -- 统计信息
    message_count       INT UNSIGNED DEFAULT 0 COMMENT '消息数量',
    total_tokens        INT UNSIGNED DEFAULT 0 COMMENT '累计消耗tokens',
    
    -- 状态
    status              TINYINT DEFAULT 1 COMMENT '状态：0-已归档 1-进行中',
    is_pinned           BOOLEAN DEFAULT FALSE COMMENT '是否置顶',
    
    -- 时间戳
    created_at          DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at          DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    deleted_at          DATETIME DEFAULT NULL COMMENT '删除时间',
    
    PRIMARY KEY (id),
    UNIQUE KEY uk_uuid (uuid),
    KEY idx_user_id (user_id),
    KEY idx_status (status),
    KEY idx_created_at (created_at),
    
    CONSTRAINT fk_conversation_user 
        FOREIGN KEY (user_id) REFERENCES llm_user(id) 
        ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='对话会话表';


-- =====================================================
-- 表 3：对话消息表
-- =====================================================
DROP TABLE IF EXISTS llm_message;
CREATE TABLE llm_message (
    id                  BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键ID',
    uuid                CHAR(36) NOT NULL COMMENT '消息UUID',
    conversation_id      BIGINT UNSIGNED NOT NULL COMMENT '会话ID',
    user_id             BIGINT UNSIGNED NOT NULL COMMENT '用户ID（冗余优化）',
    
    -- 消息内容
    role                ENUM('system', 'user', 'assistant') NOT NULL COMMENT '角色',
    content             TEXT NOT NULL COMMENT '消息内容',
    
    -- 生成参数
    model               VARCHAR(50) DEFAULT NULL COMMENT '使用的模型',
    temperature         DECIMAL(3,2) DEFAULT NULL COMMENT '温度参数',
    top_p               DECIMAL(3,2) DEFAULT NULL COMMENT 'top_p参数',
    max_tokens          INT UNSIGNED DEFAULT NULL COMMENT '最大token数',
    
    -- Token 统计
    prompt_tokens       INT UNSIGNED DEFAULT 0 COMMENT '输入token数',
    completion_tokens   INT UNSIGNED DEFAULT 0 COMMENT '输出token数',
    total_tokens        INT UNSIGNED DEFAULT 0 COMMENT '总token数',
    
    -- 关联消息（用于多模态或引用）
    parent_message_id   BIGINT UNSIGNED DEFAULT NULL COMMENT '父消息ID',
    
    -- 扩展字段（JSON）
    metadata            JSON DEFAULT NULL COMMENT '元数据',
    
    -- 时间戳
    created_at          DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    
    PRIMARY KEY (id),
    UNIQUE KEY uk_uuid (uuid),
    KEY idx_conversation_id (conversation_id),
    KEY idx_user_id (user_id),
    KEY idx_created_at (created_at),
    KEY idx_role (role),
    
    CONSTRAINT fk_message_conversation 
        FOREIGN KEY (conversation_id) REFERENCES llm_conversation(id) 
        ON DELETE CASCADE,
    CONSTRAINT fk_message_user 
        FOREIGN KEY (user_id) REFERENCES llm_user(id) 
        ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='对话消息表';


-- =====================================================
-- 表 4：API 调用日志表
-- =====================================================
DROP TABLE IF EXISTS llm_api_log;
CREATE TABLE llm_api_log (
    id                  BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键ID',
    uuid                CHAR(36) NOT NULL COMMENT '日志UUID',
    user_id             BIGINT UNSIGNED NOT NULL COMMENT '用户ID',
    conversation_id     BIGINT UNSIGNED DEFAULT NULL COMMENT '会话ID',
    message_id          BIGINT UNSIGNED DEFAULT NULL COMMENT '消息ID',
    
    -- API 调用信息
    provider            ENUM('openai', 'anthropic', 'dashscope', 'deepseek') NOT NULL COMMENT 'API提供商',
    model               VARCHAR(50) NOT NULL COMMENT '调用的模型',
    api_endpoint        VARCHAR(200) NOT NULL COMMENT 'API端点',
    
    -- 请求信息
    request_tokens      INT UNSIGNED DEFAULT 0 COMMENT '请求token数',
    response_tokens     INT UNSIGNED DEFAULT 0 COMMENT '响应token数',
    
    -- 响应状态
    status_code         INT COMMENT 'HTTP状态码',
    error_code          VARCHAR(50) DEFAULT NULL COMMENT '错误码',
    error_message       TEXT DEFAULT NULL COMMENT '错误信息',
    latency_ms          INT UNSIGNED DEFAULT 0 COMMENT '延迟（毫秒）',
    
    -- 费用（如果 API 提供）
    estimated_cost      DECIMAL(10,6) DEFAULT 0 COMMENT '预估费用（美元）',
    
    -- 时间戳
    created_at          DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    
    PRIMARY KEY (id),
    UNIQUE KEY uk_uuid (uuid),
    KEY idx_user_id (user_id),
    KEY idx_conversation_id (conversation_id),
    KEY idx_provider (provider),
    KEY idx_created_at (created_at),
    KEY idx_status_code (status_code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='API调用日志表';


-- =====================================================
-- 初始化索引（针对大表优化）
-- =====================================================
-- 用户名的模糊搜索索引
ALTER TABLE llm_user ADD FULLTEXT INDEX ft_username (username);

-- 消息内容搜索（可选，如果需要全文搜索）
-- ALTER TABLE llm_message ADD FULLTEXT INDEX ft_content (content);
```

---

## 四、数据库字典

### llm_user 表字段说明

| 字段名 | 数据类型 | 约束 | 说明 |
|--------|----------|------|------|
| id | BIGINT | PK, AUTO_INCREMENT | 主键 |
| uuid | CHAR(36) | UNIQUE | UUID 标识 |
| username | VARCHAR(50) | UNIQUE, NOT NULL | 用户名 |
| email | VARCHAR(100) | UNIQUE, NOT NULL | 邮箱 |
| password_hash | VARCHAR(255) | NOT NULL | 密码哈希 |
| openai_api_key | VARCHAR(255) | NULLABLE | OpenAI API Key |
| anthropic_api_key | VARCHAR(255) | NULLABLE | Claude API Key |
| dashscope_api_key | VARCHAR(255) | NULLABLE | 通义 API Key |
| deepseek_api_key | VARCHAR(255) | NULLABLE | DeepSeek API Key |
| default_model | VARCHAR(50) | DEFAULT 'gpt-3.5-turbo' | 默认模型 |
| default_temperature | DECIMAL(3,2) | DEFAULT 0.70 | 默认温度 |
| status | TINYINT | DEFAULT 1 | 状态 |
| last_login_at | DATETIME | NULLABLE | 最后登录 |
| created_at | DATETIME | NOT NULL | 创建时间 |
| updated_at | DATETIME | NOT NULL | 更新时间 |
| deleted_at | DATETIME | NULLABLE | 软删除时间 |

### llm_conversation 表字段说明

| 字段名 | 数据类型 | 约束 | 说明 |
|--------|----------|------|------|
| id | BIGINT | PK, AUTO_INCREMENT | 主键 |
| uuid | CHAR(36) | UNIQUE | 会话 UUID |
| user_id | BIGINT | FK → llm_user.id | 用户 ID |
| title | VARCHAR(200) | DEFAULT '新对话' | 对话标题 |
| system_prompt | TEXT | NULLABLE | 系统提示词 |
| current_model | VARCHAR(50) | NOT NULL | 当前使用模型 |
| current_temperature | DECIMAL(3,2) | DEFAULT 0.70 | 当前温度 |
| current_top_p | DECIMAL(3,2) | NULLABLE | 当前 top_p |
| current_max_tokens | INT | NULLABLE | 当前最大 token 数 |
| message_count | INT | DEFAULT 0 | 消息数量 |
| total_tokens | INT | DEFAULT 0 | 累计消耗 tokens |
| status | TINYINT | DEFAULT 1 | 状态：0-已归档 1-进行中 |
| is_pinned | BOOLEAN | DEFAULT FALSE | 是否置顶 |
| created_at | DATETIME | NOT NULL | 创建时间 |
| updated_at | DATETIME | NOT NULL | 更新时间 |
| deleted_at | DATETIME | NULLABLE | 删除时间 |

### llm_message 表字段说明

| 字段名 | 数据类型 | 约束 | 说明 |
|--------|----------|------|------|
| id | BIGINT | PK, AUTO_INCREMENT | 主键 |
| uuid | CHAR(36) | UNIQUE | 消息 UUID |
| conversation_id | BIGINT | FK → llm_conversation.id | 会话 ID |
| user_id | BIGINT | FK → llm_user.id | 用户 ID |
| role | ENUM | system/user/assistant | 角色 |
| content | TEXT | NOT NULL | 消息内容 |
| model | VARCHAR(50) | NULLABLE | 使用的模型 |
| temperature | DECIMAL(3,2) | NULLABLE | 温度参数 |
| top_p | DECIMAL(3,2) | NULLABLE | top_p 参数 |
| max_tokens | INT | NULLABLE | 最大 token 数 |
| prompt_tokens | INT | DEFAULT 0 | 输入 token 数 |
| completion_tokens | INT | DEFAULT 0 | 输出 token 数 |
| total_tokens | INT | DEFAULT 0 | 总 token 数 |
| parent_message_id | BIGINT | NULLABLE | 父消息 ID |
| metadata | JSON | NULLABLE | 元数据 |
| created_at | DATETIME | NOT NULL | 创建时间 |

### llm_api_log 表字段说明

| 字段名 | 数据类型 | 约束 | 说明 |
|--------|----------|------|------|
| id | BIGINT | PK, AUTO_INCREMENT | 主键 |
| uuid | CHAR(36) | UNIQUE | 日志 UUID |
| user_id | BIGINT | FK → llm_user.id | 用户 ID |
| conversation_id | BIGINT | FK → llm_conversation.id | 会话 ID |
| message_id | BIGINT | FK → llm_message.id | 消息 ID |
| provider | ENUM | openai/anthropic/dashscope/deepseek | API 提供商 |
| model | VARCHAR(50) | NOT NULL | 调用的模型 |
| api_endpoint | VARCHAR(200) | NOT NULL | API 端点 |
| request_tokens | INT | DEFAULT 0 | 请求 token 数 |
| response_tokens | INT | DEFAULT 0 | 响应 token 数 |
| status_code | INT | NULLABLE | HTTP 状态码 |
| error_code | VARCHAR(50) | NULLABLE | 错误码 |
| error_message | TEXT | NULLABLE | 错误信息 |
| latency_ms | INT | DEFAULT 0 | 延迟（毫秒） |
| estimated_cost | DECIMAL(10,6) | DEFAULT 0 | 预估费用 |
| created_at | DATETIME | NOT NULL | 创建时间 |

---

## 五、索引设计

| 表名 | 索引类型 | 字段 | 用途 |
|------|----------|------|------|
| llm_user | UNIQUE | uuid | UUID 唯一查询 |
| llm_user | UNIQUE | username | 用户名登录 |
| llm_user | UNIQUE | email | 邮箱登录 |
| llm_user | FULLTEXT | username | 用户名搜索 |
| llm_conversation | UNIQUE | uuid | UUID 唯一查询 |
| llm_conversation | KEY | user_id | 用户会话列表 |
| llm_conversation | KEY | status | 按状态筛选 |
| llm_conversation | KEY | created_at | 按时间排序 |
| llm_message | UNIQUE | uuid | UUID 唯一查询 |
| llm_message | KEY | conversation_id | 会话消息列表 |
| llm_message | KEY | created_at | 按时间排序 |
| llm_message | KEY | role | 按角色筛选 |
| llm_api_log | KEY | user_id | 用户日志查询 |
| llm_api_log | KEY | created_at | 按时间统计 |
| llm_api_log | KEY | provider | 按提供商统计 |

---

## 六、外键约束

| 从表 | 从字段 | 主表 | 主字段 | 删除策略 |
|------|--------|------|--------|----------|
| llm_conversation | user_id | llm_user | id | CASCADE |
| llm_message | conversation_id | llm_conversation | id | CASCADE |
| llm_message | user_id | llm_user | id | CASCADE |
| llm_api_log | user_id | llm_user | id | CASCADE |
| llm_api_log | conversation_id | llm_conversation | id | CASCADE |
| llm_api_log | message_id | llm_message | id | CASCADE |
