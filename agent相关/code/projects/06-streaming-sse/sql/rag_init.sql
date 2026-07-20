-- RAG知识库功能初始化脚本
-- 在sse_chat数据库中执行

-- 知识库表
CREATE TABLE IF NOT EXISTS doc_knowledge_base (
    id          BIGINT       PRIMARY KEY AUTO_INCREMENT,
    name        VARCHAR(128) NOT NULL COMMENT '知识库名称',
    description VARCHAR(512) DEFAULT NULL COMMENT '知识库描述',
    creator_id  BIGINT       NOT NULL COMMENT '创建人，关联sys_user.id',
    create_time DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
) COMMENT='知识库表';

-- 角色表（知识库成员权限）
CREATE TABLE IF NOT EXISTS sys_role (
    id          BIGINT       PRIMARY KEY AUTO_INCREMENT,
    code        VARCHAR(32)  NOT NULL COMMENT '角色编码，如KB_OWNER/KB_MEMBER',
    name        VARCHAR(64)  NOT NULL COMMENT '角色名称',
    description VARCHAR(256) DEFAULT NULL COMMENT '角色说明',
    UNIQUE KEY uk_code (code)
) COMMENT='角色表';

-- 预置知识库角色
INSERT IGNORE INTO sys_role (code, name, description) VALUES
    ('KB_OWNER',  '知识库所有者', '可管理知识库成员，可编辑/删除文档'),
    ('KB_MEMBER', '知识库成员',   '仅可编辑/查看文档，不能管理成员');

-- 知识库成员关系表（多对多）
CREATE TABLE IF NOT EXISTS doc_knowledge_base_member (
    id               BIGINT   PRIMARY KEY AUTO_INCREMENT,
    knowledge_base_id BIGINT   NOT NULL COMMENT '知识库ID',
    user_id          BIGINT   NOT NULL COMMENT '成员用户ID',
    role_id          BIGINT   NOT NULL COMMENT '成员角色ID，关联sys_role.id',
    create_time      DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY uk_kb_user (knowledge_base_id, user_id),
    KEY idx_user_id (user_id),
    KEY idx_role_id (role_id)
) COMMENT='知识库成员关系表';

-- 知识库文档主表
CREATE TABLE IF NOT EXISTS doc_document (
    id               BIGINT      PRIMARY KEY AUTO_INCREMENT,
    knowledge_base_id BIGINT      NOT NULL COMMENT '所属知识库ID',
    title            VARCHAR(255) NOT NULL COMMENT '文档标题',
    content_markdown LONGTEXT     NOT NULL COMMENT '当前最新版本的Markdown正文',
    is_public        TINYINT      NOT NULL DEFAULT 0 COMMENT '是否公开：1=所有用户可检索，0=仅成员可检索',
    chunk_size       INT          NOT NULL DEFAULT 500 COMMENT '分段大小（字符数）',
    chunk_overlap    INT          NOT NULL DEFAULT 50  COMMENT '分段重叠大小',
    current_version  INT          NOT NULL DEFAULT 1   COMMENT '当前版本号，每次保存+1',
    embedding_status VARCHAR(20)  NOT NULL DEFAULT 'PENDING' COMMENT '向量化状态：PENDING/PROCESSING/SUCCESS/FAILED',
    creator_id       BIGINT       NOT NULL COMMENT '创建人，关联sys_user.id',
    create_time      DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time      DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    KEY idx_knowledge_base_id (knowledge_base_id)
) COMMENT='知识库文档主表';

-- 文档分段与pgvector向量记录映射表
CREATE TABLE IF NOT EXISTS doc_chunk_mapping (
    id          BIGINT       PRIMARY KEY AUTO_INCREMENT,
    document_id BIGINT       NOT NULL COMMENT '所属文档ID',
    chunk_index INT          NOT NULL COMMENT '分段序号，从0开始',
    vector_id   VARCHAR(64)  NOT NULL COMMENT 'pgvector中的embedding_id(UUID字符串)',
    create_time DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    KEY idx_document_id (document_id),
    KEY idx_vector_id (vector_id)
) COMMENT='文档分段与pgvector向量记录映射表，仅保存当前最新分段';

-- 文档图片元数据表（图片本身存RustFS）
CREATE TABLE IF NOT EXISTS doc_image (
    id               BIGINT       PRIMARY KEY AUTO_INCREMENT,
    knowledge_base_id BIGINT       NOT NULL COMMENT '所属知识库ID',
    document_id      BIGINT       DEFAULT NULL COMMENT '关联文档ID，保存前为NULL',
    storage_key      VARCHAR(256) NOT NULL COMMENT 'RustFS对象存储路径/key',
    url              VARCHAR(512) NOT NULL COMMENT '图片可访问的完整URL',
    status           VARCHAR(16)  NOT NULL DEFAULT 'UPLOADED' COMMENT 'UPLOADED=已上传未引用，USED=已被文档引用',
    uploader_id      BIGINT       NOT NULL COMMENT '上传人，关联sys_user.id',
    create_time      DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    KEY idx_document_id (document_id),
    KEY idx_status_create_time (status, create_time)
) COMMENT='文档图片元数据表';
