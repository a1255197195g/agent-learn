# 项目 4：文本向量化和相似度计算 - SQL 设计文档

---

## 一、数据库设计原则

| 原则 | 说明 |
|------|------|
| **数据库命名** | `embedding_similarity` |
| **表命名** | 小写下划线分隔，如 `embedding_similarity_main` |
| **主键** | 使用自增 BIGINT + UUID 组合 |
| **时间戳** | 所有表包含 `created_at` 和 `updated_at` |
| **软删除** | 使用 `deleted_at` 而非物理删除 |
| **索引** | 频繁查询字段建立索引 |

---

## 二、ER 图

```
┌──────────────────────┐       ┌──────────────────────┐
│ embedding_similarity_main            │       │ embedding_similarity_history          │
├──────────────────────┤       ├──────────────────────┤
│ id (PK)              │──┐    │ id (PK)              │
│ uuid                 │  │    │ main_id (FK)         │◄─┐
│ name                 │  └───►│ action_type          │  │
│ content              │       │ before_status        │  │
│ params               │       │ after_status         │  │
│ result               │       │ description          │  │
│ status               │       │ created_at           │  │
│ user_id              │       └──────────────────────┘  │
│ created_at           │                                │
│ updated_at           │       ┌──────────────────────┐  │
│ deleted_at           │       │ embedding_similarity_config          │  │
└──────────────────────┘       ├──────────────────────┤  │
                               │ id (PK)              │  │
                               │ user_id              │  │
                               │ config_key           │  │
                               │ config_value         │  │
                               │ remark               │  │
                               │ created_at           │  │
                               └──────────────────────┘  │
```

---

## 三、MySQL 建表语句

```sql
-- =====================================================
-- 数据库：embedding_similarity
-- 描述：文本向量化和相似度计算项目数据库
-- =====================================================
CREATE DATABASE IF NOT EXISTS embedding_similarity
    DEFAULT CHARACTER SET utf8mb4
    DEFAULT COLLATE utf8mb4_unicode_ci;

USE embedding_similarity;

-- =====================================================
-- 表 1：业务主表
-- =====================================================
DROP TABLE IF EXISTS embedding_similarity_main;
CREATE TABLE embedding_similarity_main (
    id              BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键ID',
    uuid            CHAR(36) NOT NULL COMMENT '唯一标识',
    name            VARCHAR(100) NOT NULL COMMENT '名称',
    content         TEXT NOT NULL COMMENT '内容',
    params          JSON DEFAULT NULL COMMENT '业务参数',
    result          LONGTEXT DEFAULT NULL COMMENT '处理结果',
    status          VARCHAR(20) NOT NULL DEFAULT 'PENDING' COMMENT '状态',
    user_id         BIGINT UNSIGNED NOT NULL COMMENT '用户ID',
    remark          VARCHAR(500) DEFAULT NULL COMMENT '备注',
    created_at      DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at      DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    deleted_at      DATETIME DEFAULT NULL COMMENT '删除时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_uuid (uuid),
    KEY idx_user_id (user_id),
    KEY idx_status (status),
    KEY idx_created_at (created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='业务主表';

-- =====================================================
-- 表 2：历史记录表
-- =====================================================
DROP TABLE IF EXISTS embedding_similarity_history;
CREATE TABLE embedding_similarity_history (
    id              BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键ID',
    uuid            CHAR(36) NOT NULL COMMENT '唯一标识',
    main_id         BIGINT UNSIGNED NOT NULL COMMENT '主记录ID',
    action_type     VARCHAR(50) NOT NULL COMMENT '操作类型',
    before_status   VARCHAR(20) DEFAULT NULL COMMENT '操作前状态',
    after_status    VARCHAR(20) DEFAULT NULL COMMENT '操作后状态',
    description     VARCHAR(500) DEFAULT NULL COMMENT '操作描述',
    operator_id     BIGINT UNSIGNED DEFAULT NULL COMMENT '操作人',
    created_at      DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_uuid (uuid),
    KEY idx_main_id (main_id),
    KEY idx_action_type (action_type),
    KEY idx_created_at (created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='历史记录表';

-- =====================================================
-- 表 3：配置表
-- =====================================================
DROP TABLE IF EXISTS embedding_similarity_config;
CREATE TABLE embedding_similarity_config (
    id              BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键ID',
    user_id         BIGINT UNSIGNED NOT NULL COMMENT '用户ID',
    config_key      VARCHAR(100) NOT NULL COMMENT '配置Key',
    config_value    JSON NOT NULL COMMENT '配置Value',
    remark          VARCHAR(500) DEFAULT NULL COMMENT '备注',
    created_at      DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at      DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_user_key (user_id, config_key)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='配置表';
```

---

## 四、索引设计

### 4.1 主表索引

| 索引名 | 字段 | 类型 | 用途 |
|--------|------|------|------|
| PRIMARY | id | 主键 | 主键查询 |
| uk_uuid | uuid | 唯一 | UUID 查询 |
| idx_user_id | user_id | 普通 | 按用户筛选 |
| idx_status | status | 普通 | 按状态筛选 |
| idx_created_at | created_at | 普通 | 按时间排序 |

### 4.2 历史表索引

| 索引名 | 字段 | 用途 |
|--------|------|------|
| PRIMARY | id | 主键 |
| idx_main_id | main_id | 关联查询 |
| idx_action_type | action_type | 操作类型筛选 |

---

## 五、数据字典

### 5.1 状态字段

| 值 | 含义 |
|----|------|
| PENDING | 待处理 |
| PROCESSING | 处理中 |
| SUCCESS | 成功 |
| FAILED | 失败 |

### 5.2 时间戳字段

所有表的 `created_at` 和 `updated_at` 由数据库自动维护。

---

## 六、SQL 优化

### 6.1 慢查询优化

- 关键查询字段索引覆盖
- 大表分页使用延迟关联
- 复杂查询拆分为多条简单 SQL

### 6.2 数据归档

- 历史数据定期归档
- 大字段分离（content、result）
- 考虑冷热数据分离

---

## 七、备份与恢复

### 7.1 备份策略

- 每日全量备份
- 实时 binlog 备份
- 异地容灾存储

### 7.2 恢复方案

- 全量恢复：基于备份
- 时间点恢复：基于 binlog
- 表级恢复：基于备份

---

## 八、数据迁移

### 8.1 初始化数据

```sql
-- 插入默认配置示例
INSERT INTO embedding_similarity_config (user_id, config_key, config_value, remark) VALUES
(0, 'default.model', '"gpt-4o"', '默认模型'),
(0, 'default.temperature', '0.7', '默认温度');
```

### 8.2 版本升级

使用 Flyway / Liquibase 管理 schema 变更。
