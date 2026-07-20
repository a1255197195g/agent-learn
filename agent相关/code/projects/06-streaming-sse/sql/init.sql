-- sse_chat 数据库初始化脚本
-- 执行前先创建数据库：
-- CREATE DATABASE sse_chat DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
-- USE sse_chat;

CREATE TABLE IF NOT EXISTS sys_user (
    id          BIGINT       PRIMARY KEY AUTO_INCREMENT,
    username    VARCHAR(64)  NOT NULL COMMENT '登录账号',
    password    VARCHAR(128) NOT NULL COMMENT '密码（BCrypt加密，禁止明文）',
    nickname    VARCHAR(64)  DEFAULT NULL COMMENT '昵称',
    avatar      VARCHAR(256) DEFAULT NULL COMMENT '头像URL',
    status      TINYINT      NOT NULL DEFAULT 1 COMMENT '1正常 0禁用',
    create_time DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    UNIQUE KEY uk_username (username)
) COMMENT='用户表';

-- 主键使用雪花算法（应用层生成），非自增，避免 URL 中 ID 可被枚举遍历
CREATE TABLE IF NOT EXISTS chat_conversation (
    id          BIGINT       PRIMARY KEY COMMENT '雪花算法ID，非数据库自增',
    user_id     BIGINT       NOT NULL COMMENT '所属用户ID',
    title       VARCHAR(128) DEFAULT '新会话' COMMENT '会话标题',
    create_time DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    KEY idx_user_id (user_id)
) COMMENT='用户会话表';

CREATE TABLE IF NOT EXISTS chat_message (
    id              BIGINT      PRIMARY KEY AUTO_INCREMENT,
    conversation_id BIGINT      NOT NULL COMMENT '所属会话ID（雪花ID）',
    role            VARCHAR(16) NOT NULL COMMENT 'user / assistant',
    content         TEXT        COMMENT '文本内容',
    tool_calls      TEXT        COMMENT '工具调用轨迹JSON字符串，格式：[{toolName,arguments,result}]',
    truncated       TINYINT(1)  NOT NULL DEFAULT 0 COMMENT '是否被用户中断停止生成',
    create_time     DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    KEY idx_conversation_id (conversation_id)
) COMMENT='会话消息明细表（用于前端历史回显）';

CREATE TABLE IF NOT EXISTS chat_memory (
    memory_id   VARCHAR(128) PRIMARY KEY COMMENT '格式：user_conv:{conversationId}',
    messages    LONGTEXT     NOT NULL COMMENT 'LangChain4j ChatMessage 列表的JSON序列化',
    update_time DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
) COMMENT='LangChain4j 会话记忆持久化（仅登录用户，游客走Redis）';
