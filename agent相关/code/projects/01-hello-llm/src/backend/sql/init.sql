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

    openai_api_key     VARCHAR(255) DEFAULT NULL COMMENT 'OpenAI API Key',
    anthropic_api_key  VARCHAR(255) DEFAULT NULL COMMENT 'Anthropic API Key',
    dashscope_api_key  VARCHAR(255) DEFAULT NULL COMMENT '阿里云通义 API Key',
    deepseek_api_key   VARCHAR(255) DEFAULT NULL COMMENT 'DeepSeek API Key',

    default_model      VARCHAR(50) DEFAULT 'gpt-3.5-turbo' COMMENT '默认模型',
    default_temperature DECIMAL(3,2) DEFAULT 0.70 COMMENT '默认温度',

    status         TINYINT DEFAULT 1 COMMENT '状态：0-禁用 1-正常',
    last_login_at  DATETIME DEFAULT NULL COMMENT '最后登录时间',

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

    title               VARCHAR(200) DEFAULT '新对话' COMMENT '对话标题',
    system_prompt       TEXT COMMENT '系统提示词',

    current_model       VARCHAR(50) NOT NULL DEFAULT 'gpt-3.5-turbo' COMMENT '当前使用模型',
    current_temperature DECIMAL(3,2) NOT NULL DEFAULT 0.70 COMMENT '当前温度',
    current_top_p       DECIMAL(3,2) DEFAULT NULL COMMENT '当前top_p',
    current_max_tokens  INT UNSIGNED DEFAULT NULL COMMENT '当前最大token数',

    message_count       INT UNSIGNED DEFAULT 0 COMMENT '消息数量',
    total_tokens        INT UNSIGNED DEFAULT 0 COMMENT '累计消耗tokens',

    status              TINYINT DEFAULT 1 COMMENT '状态：0-已归档 1-进行中',
    is_pinned           BOOLEAN DEFAULT FALSE COMMENT '是否置顶',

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

    role                ENUM('system', 'user', 'assistant') NOT NULL COMMENT '角色',
    content             TEXT NOT NULL COMMENT '消息内容',

    model               VARCHAR(50) DEFAULT NULL COMMENT '使用的模型',
    temperature         DECIMAL(3,2) DEFAULT NULL COMMENT '温度参数',
    top_p               DECIMAL(3,2) DEFAULT NULL COMMENT 'top_p参数',
    max_tokens          INT UNSIGNED DEFAULT NULL COMMENT '最大token数',

    prompt_tokens       INT UNSIGNED DEFAULT 0 COMMENT '输入token数',
    completion_tokens   INT UNSIGNED DEFAULT 0 COMMENT '输出token数',
    total_tokens        INT UNSIGNED DEFAULT 0 COMMENT '总token数',

    parent_message_id   BIGINT UNSIGNED DEFAULT NULL COMMENT '父消息ID',

    metadata            JSON DEFAULT NULL COMMENT '元数据',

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

    provider            ENUM('openai', 'anthropic', 'dashscope', 'deepseek') NOT NULL COMMENT 'API提供商',
    model               VARCHAR(50) NOT NULL COMMENT '调用的模型',
    api_endpoint        VARCHAR(200) NOT NULL COMMENT 'API端点',

    request_tokens      INT UNSIGNED DEFAULT 0 COMMENT '请求token数',
    response_tokens     INT UNSIGNED DEFAULT 0 COMMENT '响应token数',

    status_code         INT COMMENT 'HTTP状态码',
    error_code          VARCHAR(50) DEFAULT NULL COMMENT '错误码',
    error_message       TEXT DEFAULT NULL COMMENT '错误信息',
    latency_ms          INT UNSIGNED DEFAULT 0 COMMENT '延迟（毫秒）',

    estimated_cost      DECIMAL(10,6) DEFAULT 0 COMMENT '预估费用（美元）',

    created_at          DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',

    PRIMARY KEY (id),
    UNIQUE KEY uk_uuid (uuid),
    KEY idx_user_id (user_id),
    KEY idx_conversation_id (conversation_id),
    KEY idx_provider (provider),
    KEY idx_created_at (created_at),
    KEY idx_status_code (status_code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='API调用日志表';
