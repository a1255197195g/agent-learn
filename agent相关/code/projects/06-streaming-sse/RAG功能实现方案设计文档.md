# RAG 功能实现方案设计文档

> 本文档基于《SpringBoot-LangChain4j-流式AI会话系统开发文档》的技术栈延伸，新增知识库（RAG检索增强生成）能力：在线编辑 Markdown 文档、保存到 MySQL 并记录版本号、按可配置的分段大小/重叠大小切片后导入 pgvector 向量库，供对话时检索增强使用。

---

## 1. 需求概述

- 支持在线创建/编辑/保存 Markdown 格式的知识库文档；
- **编辑器支持拖拽/粘贴/选择文件方式插入图片**，图片单独走对象存储（不占用 MySQL/PostgreSQL），并且要能识别、清理"上传了但最终没保存进文档"的孤儿图片，避免存储空间被无效文件占满；
- 文档按**知识库（Knowledge Base）**归类管理，**一个知识库可以面向多个用户**（如团队共享知识库），通过"知识库成员关系"决定哪些用户能访问/编辑某个知识库，用户之间没有成员关系的知识库彼此隔离；
- 每篇文档可单独标记**是否公开**：公开文档除了该知识库的成员，其他所有用户在对话时也能检索到（相当于共享到全局知识池），非公开文档仅该知识库的成员可见；
- 文档正文保存在 **MySQL**（业务数据库不变），每次保存记录一个递增的版本号（用于标识"当前是第几次修改"，不保留历史版本快照，只保留最新内容）；
- 文档保存后，按**可配置的分段大小（chunk size）和重叠大小（chunk overlap）**切片，调用 Embedding 模型生成向量，写入 **pgvector**（独立的 PostgreSQL 实例，仅用于向量检索）；
- 写入向量库的每条记录，元数据（metadata）需包含**文档ID、标题、所属知识库ID、是否公开**，用于检索命中后展示来源、支持按文档过滤，以及支撑知识库隔离的检索时过滤；
- 对话时通过检索增强生成（RAG）把命中的知识片段注入模型上下文，检索范围自动限定为"当前用户所属的所有知识库 + 所有公开文档"。

> 说明：文档详情页 URL 不单独存储字段，前端可直接用 `documentId` 按固定规则拼接（如 `/kb/{knowledgeBaseId}/docs/{documentId}`），减少一个需要维护一致性的冗余字段。

---

## 2. 技术选型

| 分类 | 技术 |
|---|---|
| 文档正文存储 | MySQL（沿用主系统业务库，不新增数据库实例） |
| 向量存储 | PostgreSQL + pgvector 扩展（**独立实例**，与 MySQL 并存） |
| RAG编排 | LangChain4j `langchain4j-pgvector`（向量库适配）+ `EmbeddingStoreIngestor`（切片/向量化流水线）+ `EmbeddingStoreContentRetriever`（检索） |
| 文本切片 | LangChain4j `DocumentSplitters.recursive(chunkSize, chunkOverlap)`，支持按字符数或按 token 数切片 |
| Embedding模型 | OpenAI协议兼容的 Embedding 接口（如 `text-embedding-3-small`，或通义千问 `text-embedding-v2` 等），与主对话模型可以是不同厂商 |
| 前端编辑器 | Vue 3 + Markdown 编辑器组件（如 `md-editor-v3`），复用主系统 Vue3+TS+Element Plus 技术栈，支持拖拽/粘贴上传图片 |
| 图片存储 | 对象存储（S3协议兼容，如阿里云OSS/腾讯云COS/MinIO任选），**不存MySQL**，MySQL/PostgreSQL都不适合存二进制大文件 |
| 异步任务 | Spring `@Async`（简单场景）；文档量大/更新频繁时建议换成消息队列（见9节） |

---

## 3. 整体架构

```
                          ┌─────────────────────────┐
浏览器(Markdown编辑器)  ──▶│  DocumentController       │
   保存文档              │  (保存正文+分段参数)       │
                          └────────────┬──────────────┘
                                       ▼
                          ┌─────────────────────────┐
                          │  DocumentService          │
                          │  1.更新MySQL(正文+版本号+1)│
                          │  2.触发异步向量化任务      │
                          └────────────┬──────────────┘
                                       ▼ (异步)
                          ┌─────────────────────────┐
                          │  RagIngestionService       │
                          │  1.清理该文档旧向量        │
                          │  2.DocumentSplitter切片    │
                          │  3.EmbeddingModel生成向量  │
                          │  4.写入pgvector            │
                          │  5.回写chunk映射表          │
                          └────────────┬──────────────┘
                                       ▼
                          ┌─────────────────────────┐
                          │  pgvector (PostgreSQL)     │  ← 仅存储向量+检索用元数据，
                          └─────────────────────────┘     可随时按MySQL数据重建

对话时：
ChatAssistant(AiServices) ──▶ ContentRetriever ──▶ pgvector相似度检索 ──▶ 命中片段拼进Prompt
```

**核心设计原则：MySQL 是唯一的数据真相源（Source of Truth），pgvector 是可随时重建的衍生索引。** 这意味着：pgvector 里的数据丢失、损坏、或者因为升级 Embedding 模型需要换维度重建整个索引，都不会丢失任何业务数据，只需要拿 MySQL 里的最新正文重新跑一遍切片+向量化流程即可全量恢复，这也是选择"MySQL存正文、pgvector只存向量"这套双存储架构的根本原因。

---

## 4. 数据库设计

### 4.1 MySQL（业务库，正文与版本管理）

```sql
-- 知识库表：一个知识库可以面向多个用户（如团队共享知识库），不再是"单用户归属"模型，
-- 所以本表不放owner_id，创建人仅做审计用途，谁能访问/编辑这个知识库由下面的
-- doc_knowledge_base_member成员关系表决定，这也是知识库隔离真正的判断依据。
CREATE TABLE doc_knowledge_base (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    name VARCHAR(128) NOT NULL COMMENT '知识库名称',
    description VARCHAR(512) DEFAULT NULL COMMENT '知识库描述',
    creator_id BIGINT NOT NULL COMMENT '创建人，关联sys_user.id，仅作审计用途，不代表访问权限',
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
) COMMENT='知识库表';

-- 角色表：目前仅服务于知识库成员的权限区分，预置OWNER/MEMBER两条数据，
-- 设计为独立表（而不是VARCHAR枚举）是为了后续可以直接复用到系统里其他需要角色权限的模块，
-- 不需要为每个模块单独定义一套枚举值。
CREATE TABLE sys_role (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    code VARCHAR(32) NOT NULL COMMENT '角色编码，如KB_OWNER/KB_MEMBER，代码里按code判断权限，不依赖id硬编码',
    name VARCHAR(64) NOT NULL COMMENT '角色名称，用于前端展示',
    description VARCHAR(256) DEFAULT NULL COMMENT '角色说明，如该角色具体能做什么',
    UNIQUE KEY uk_code (code)
) COMMENT='角色表';

-- 预置数据示例：
-- INSERT INTO sys_role(code, name, description) VALUES
--   ('KB_OWNER', '知识库所有者', '可管理知识库成员（拉人/踢人），可编辑/删除文档'),
--   ('KB_MEMBER', '知识库成员', '仅可编辑/查看文档，不能管理成员');

-- 知识库成员关系表：多对多，一个知识库可以有多个成员，一个用户也可以属于多个知识库，
-- 这是"知识库隔离"真正生效的地方——用户能访问哪些知识库，完全由这张表决定，
-- 而不是靠doc_knowledge_base上的单一owner字段。
-- role_id区分权限粒度，关联sys_role角色表（而不是写死VARCHAR枚举），
-- 便于后续在不改表结构的前提下增删角色种类、或复用到系统里其他需要角色权限的模块。
CREATE TABLE doc_knowledge_base_member (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    knowledge_base_id BIGINT NOT NULL COMMENT '知识库ID，关联doc_knowledge_base.id',
    user_id BIGINT NOT NULL COMMENT '成员用户ID，关联sys_user.id',
    role_id BIGINT NOT NULL COMMENT '成员角色ID，关联sys_role.id',
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY uk_kb_user (knowledge_base_id, user_id),
    KEY idx_user_id (user_id),
    KEY idx_role_id (role_id)
) COMMENT='知识库成员关系表，用户与知识库的多对多关联，是访问隔离的判断依据';

-- 知识库文档主表：始终存的是"当前最新版本"的正文，编辑器加载/保存都对这张表操作
CREATE TABLE doc_document (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    knowledge_base_id BIGINT NOT NULL COMMENT '所属知识库ID，关联doc_knowledge_base.id，检索隔离/权限校验都以此为准',
    title VARCHAR(255) NOT NULL COMMENT '文档标题，会写入向量元数据，用于检索命中后展示来源',
    content_markdown LONGTEXT NOT NULL COMMENT '当前最新版本的Markdown原文',
    is_public TINYINT NOT NULL DEFAULT 0 COMMENT '是否公开：1=所有用户对话时都能检索到，0=仅知识库归属人可检索到',
    chunk_size INT NOT NULL DEFAULT 500 COMMENT '分段大小（按字符数，具体单位见6.2节说明）',
    chunk_overlap INT NOT NULL DEFAULT 50 COMMENT '分段重叠大小，需小于chunk_size',
    current_version INT NOT NULL DEFAULT 1 COMMENT '当前版本号，每次保存+1',
    embedding_status VARCHAR(20) NOT NULL DEFAULT 'PENDING' COMMENT '向量化状态：PENDING/PROCESSING/SUCCESS/FAILED',
    creator_id BIGINT NOT NULL COMMENT '创建人，关联sys_user.id',
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    KEY idx_knowledge_base_id (knowledge_base_id)
) COMMENT='知识库文档主表';

-- MySQL到pgvector的映射表：记录该文档【当前最新】每个chunk对应的向量记录ID，
-- 不保留历史版本的映射记录——每次保存文档都是"整体覆盖"：
-- 先按document_id删光旧记录，再插入这一次切片产生的新记录，表里任何时刻都只反映"最新状态"。
-- 核心作用是"精确删除"——文档更新时，凭这张表能准确找到上一次产生的所有向量记录并清理掉，
-- 避免pgvector里残留旧内容导致检索到过期知识（脏召回）。
CREATE TABLE doc_chunk_mapping (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    document_id BIGINT NOT NULL COMMENT '所属文档ID',
    chunk_index INT NOT NULL COMMENT '分段序号，从0开始，便于排查/重建',
    vector_id VARCHAR(64) NOT NULL COMMENT 'pgvector中对应记录的embedding_id(UUID字符串)',
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    KEY idx_document_id (document_id),
    KEY idx_vector_id (vector_id)
) COMMENT='文档分段与pgvector向量记录的映射表，仅保存当前最新分段，不保留历史';

-- 图片元数据表：图片本身存对象存储，这张表只记录元数据，核心用途是识别/清理"孤儿图片"——
-- 编辑器里上传了图片但用户没保存文档（或后来又删掉了这张图），对象存储里的文件不会自动消失，
-- 需要靠status字段配合定时任务识别出这类无效文件并清理，见6.5节。
CREATE TABLE doc_image (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    knowledge_base_id BIGINT NOT NULL COMMENT '所属知识库ID，上传时校验权限用，同时便于按知识库清理',
    document_id BIGINT DEFAULT NULL COMMENT '关联的文档ID，图片刚上传、文档还未保存时为NULL',
    storage_key VARCHAR(256) NOT NULL COMMENT '对象存储里的实际路径/key，删除文件时用这个而不是url',
    url VARCHAR(512) NOT NULL COMMENT '图片可访问的完整URL，直接写入Markdown正文里',
    status VARCHAR(16) NOT NULL DEFAULT 'UPLOADED' COMMENT '状态：UPLOADED=已上传未被引用，USED=已被某文档正文引用',
    uploader_id BIGINT NOT NULL COMMENT '上传人，关联sys_user.id',
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    KEY idx_document_id (document_id),
    KEY idx_status_create_time (status, create_time)
) COMMENT='文档图片元数据表';
```

> `doc_document.id`、`doc_knowledge_base.id` 会作为向量元数据字段写入 pgvector，属于内部知识库管理场景（有权限校验的后台接口），不像会话ID那样直接暴露在公开可访问的URL路径里被批量枚举的风险较低，因此沿用自增ID即可，不必像 `chat_conversation` 那样换成雪花ID。

### 4.2 pgvector（独立 PostgreSQL 实例，仅存向量与检索元数据）

```sql
-- 需要预先在PostgreSQL里启用pgvector扩展
CREATE EXTENSION IF NOT EXISTS vector;

-- 该表结构由LangChain4j的PgVectorEmbeddingStore在启动时自动创建（见7.1节配置），
-- 此处列出结构仅为说明字段含义，实际项目通常不需要手写这段DDL
CREATE TABLE rag_embeddings (
    embedding_id UUID PRIMARY KEY,           -- 向量记录唯一ID，对应doc_chunk_mapping.vector_id
    embedding VECTOR(1536),                  -- 向量本身，维度需与所选Embedding模型输出维度一致
    text TEXT,                               -- 该分段的原文内容，检索命中后用于拼进Prompt
    metadata JSONB                           -- 元数据：documentId、title、knowledgeBaseId、isPublic、version、chunkIndex
);

-- 向量近似最近邻索引，ivfflat或hnsw二选一，数据量较大时建议hnsw（查询更快，构建稍慢）
CREATE INDEX IF NOT EXISTS idx_rag_embeddings_vector
    ON rag_embeddings USING hnsw (embedding vector_cosine_ops);
```

`metadata` 字段内容示例（`knowledgeBaseId`/`isPublic` 是知识库隔离检索的关键，见5.5节）：

```json
{
  "documentId": 1024,
  "title": "退款政策说明",
  "knowledgeBaseId": 88,
  "isPublic": false,
  "version": 3,
  "chunkIndex": 2
}
```

---

## 5. 核心流程设计

### 5.1 在线编辑与版本号管理

保存接口 `PUT /api/rag/documents/{id}` 的处理逻辑（**不保留历史版本内容，`doc_document` 只存最新正文，`current_version` 只是一个递增计数器**，用于标识"这是第几次修改"，便于前端展示/排查问题，不支持查看历史版本内容或回滚）：

1. 读取当前文档记录，`newVersion = currentVersion + 1`；
2. 更新 `doc_document` 主表：写入新正文、`current_version = newVersion`、`embedding_status = PENDING`；
3. 更新事务提交后，**异步**触发向量化任务（不阻塞保存接口的响应，编辑器保存后立刻返回成功，向量化在后台跑，前端可轮询/订阅 `embedding_status` 展示"知识库更新中"提示）。

### 5.2 分段与向量化流程（Ingestion Pipeline）

这是本方案的核心，对应"清理旧向量 → 切片 → 生成向量 → 写入pgvector → 回写映射表"五个步骤，缺一不可，任何一步失败都要能重试且不产生脏数据：

1. **清理旧向量**：根据 `documentId` 查 `doc_chunk_mapping` 拿到上一次产生的所有 `vector_id`，调用 `embeddingStore.removeAll(ids)` 批量删除，再删除这些映射记录本身，之后这张表就是"空"的，等待第4、5步重新填入这次的最新结果。**必须先删后插**，否则新旧内容会同时存在于向量库里，检索时可能同时命中过期内容和最新内容，造成矛盾的回答。
2. **切片（Split）**：用 `DocumentSplitters.recursive(chunkSize, chunkOverlap)` 把 Markdown 正文切成若干 `TextSegment`，`chunkSize`/`chunkOverlap` 直接读取该文档在 `doc_document` 表里保存的配置，做到"每个文档可以有自己的分段策略"。
3. **生成向量（Embed）**：调用 Embedding 模型批量把每个分段转成向量。
4. **写入 pgvector**：连同每个分段的原文、向量、元数据（documentId/title/knowledgeBaseId/isPublic/version/chunkIndex）一并写入，LangChain4j 会返回每条记录生成的 `embedding_id`。
5. **回写映射表**：把第4步返回的 `embedding_id` 批量写入 `doc_chunk_mapping`，同时把 `doc_document.embedding_status` 更新为 `SUCCESS`（失败则标记 `FAILED` 并记录错误信息，供人工重试）。

### 5.3 分段大小与重叠大小怎么配置

- `chunk_size`（分段大小）：单个知识片段的长度上限，太大会导致检索命中的片段夹带太多无关内容、拉低检索精度；太小会导致语义被切碎、丢失上下文，一般文本类知识库常见取值在 300~800 字符（或 150~400 token）之间，需要结合实际文档风格调优；
- `chunk_overlap`（重叠大小）：相邻两个分段之间重叠的长度，作用是避免"一句话恰好被切在段落边界上，导致两边都拿不到完整语义"，一般取 `chunk_size` 的 10%~20%；
- LangChain4j 的 `DocumentSplitters.recursive` 提供两种重载：
  - `recursive(int maxSegmentSizeInChars, int maxOverlapSizeInChars)`：按**字符数**切分，简单直观，适合大多数场景；
  - `recursive(int maxSegmentSizeInTokens, int maxOverlapSizeInTokens, Tokenizer tokenizer)`：按 **token 数**切分，更精确地匹配模型的上下文长度限制（因为模型消耗的是token而不是字符），但需要额外引入对应模型的 `Tokenizer`（如 `OpenAiTokenizer`），推荐生产环境使用这个版本，避免"字符数没超但token数超了导致上下文截断"的问题。

### 5.4 文档更新时的向量一致性策略

因为 `doc_document` 本身只保存最新正文、不保留历史版本，所以**向量库这边也只有一种合理策略：整体替换**——新内容入库前，先删除该文档此前产生的所有向量，再用最新正文全量重新切片入库。这样能保证任何时刻向量库里的内容都和 MySQL 里的最新正文完全对应，检索也只会命中最新内容，不会出现"新旧内容同时被召回"的矛盾。

> 之所以不考虑"保留历史版本向量、检索时按版本过滤"这类方案，是因为 MySQL 侧本身已经不保留历史正文了——如果向量库里留着某个旧版本的向量，但 MySQL 里已经找不到对应的原文，这条向量本质上就是一条脱离数据真相源的"孤儿数据"，违背了 3 节里"pgvector 只是可随时从 MySQL 重建的衍生索引"这一设计原则，所以直接舍弃，不做这个选项。

### 5.5 检索增强生成（Retrieval）集成到对话

```
用户提问 → EmbeddingModel生成问题向量 → pgvector相似度检索Top-K相关分段
        → 按分数阈值过滤 → 拼接进Prompt上下文 → 主对话模型基于知识库内容作答
```

检索结果同样可以像"工具调用过程"一样推送一个 `rag_retrieved` 类型的 SSE 事件给前端展示引用来源（标题+相似度分数，前端按 `documentId` 自行拼接跳转链接），复用主文档 4.5 节 EventData 协议的设计思路，让用户能看到"这个回答参考了哪些知识库文档"。

### 5.6 知识库隔离与公开/私有文档的检索过滤设计

单纯"写入时带上 `knowledgeBaseId`/`isPublic` 元数据"还不够，**隔离必须在检索这一步强制生效**，否则元数据只是摆设，任何用户的提问都可能检索到无关知识库的私有文档。核心设计：

- **每次检索时动态拼接过滤条件**，而不是用一个全局固定的 `ContentRetriever`：过滤规则为 `knowledgeBaseId ∈ 当前用户所属的知识库ID列表  OR  isPublic = true`，即"我所在知识库的（不管公开私有）+ 别人标记为公开的"；
- 当前用户所属的知识库ID列表，通过 `doc_knowledge_base_member` 表按 `user_id = 当前用户ID` 查出（一个用户可能同时属于多个知识库，取的是这些知识库ID的集合；建议做一层 Redis/本地缓存，避免每次对话都查一次库）；
- LangChain4j 的 `EmbeddingStoreContentRetriever` 支持 `dynamicFilter(Function<Query, Filter>)`，可以在每次检索发生时，根据当前请求的用户身份现算过滤条件，天然支持这种"每个用户看到的检索范围都不一样"的场景（具体代码见 6.4 节）；
- **游客不允许检索私有知识库**：游客没有对应的知识库成员关系，检索过滤条件固定为 `isPublic = true`，只能检索到公开文档，这一点和主文档里"游客不产生历史会话记录"的隔离思路是一致的。

### 5.7 编辑器图片上传与孤儿图片清理设计

Markdown 编辑器插入图片，本质上是"先上传拿到URL，再把 `![](url)` 写进正文"，这个流程天然存在一个问题：**用户上传了图片，但最终没有保存文档（或保存后又把这张图删了），对象存储里的文件不会自动跟着消失**，长期下来会积累大量无用文件，这也是新增 `doc_image` 表的原因——不是单纯为了存URL，而是为了能识别和清理这些"孤儿图片"。

**上传流程**：

1. 用户在编辑器里拖拽/粘贴/选择图片，前端直接调用 `POST /api/rag/images/upload`（携带 `knowledgeBaseId`），后端校验文件类型（仅允许 `image/png`、`image/jpeg`、`image/gif`、`image/webp`）、大小（如≤5MB）、以及**当前用户是否是该知识库的成员**（防止未加入知识库的人上传垃圾文件占用你的存储空间）；
2. 校验通过后，生成一个随机的 `storage_key`（不用原始文件名，避免路径穿越/覆盖冲突），上传到对象存储，在 `doc_image` 表插入一条记录，`status = UPLOADED`，`document_id` 暂时为空（此时还不知道这张图最终会不会被保存进某篇文档）；
3. 接口返回图片URL，编辑器把 `![](url)` 插入到当前光标位置的正文里。

**文档保存时做"引用关系核对"**（这是清理孤儿图片的关键一步）：

1. 文档保存接口收到新正文后，用正则解析出正文里实际引用的所有图片URL；
2. 把这些URL对应的 `doc_image` 记录状态更新为 `USED`，并回填 `document_id`；
3. 同时查出"这篇文档之前引用、但这次保存后不再出现"的图片（比如用户删掉了某张图再保存），把这些记录的状态**退回** `UPLOADED`（不立即物理删除，防止用户是手误删除、马上又撤销重新加回来的情况，先退回待定状态，交给下一步的定时任务统一处理）。

**定时清理孤儿图片**：一个定时任务（如每天凌晨跑一次），扫描 `doc_image` 表里 `status = UPLOADED` 且 `create_time` 早于某个阈值（如24小时前）的记录——这个阈值的意义是"给用户足够的时间把图片正式保存进文档"，超过这个时间还没被引用/或者又变回未引用状态的，判定为孤儿图片，从对象存储和 `doc_image` 表里一并物理删除。

---

## 6. 关键代码

### 6.1 pom.xml 与数据源配置

```xml
<!-- pgvector向量库适配 -->
<dependency>
    <groupId>dev.langchain4j</groupId>
    <artifactId>langchain4j-pgvector</artifactId>
    <version>1.8.0</version>
</dependency>
```

```yaml
# application.yml：MySQL（业务库）与PostgreSQL（向量库）两套独立数据源，互不影响
spring:
  datasource:
    mysql:
      url: jdbc:mysql://localhost:3306/chat_system
      username: ${MYSQL_USER}
      password: ${MYSQL_PASSWORD}
    pgvector:
      host: localhost
      port: 5432
      database: rag_vectors
      user: ${PG_USER}
      password: ${PG_PASSWORD}
```

```java
/**
 * pgvector向量库Bean配置。
 * table参数为向量表名，createTable(true)表示应用启动时若表不存在则自动建表，
 * dimension必须与所选Embedding模型的输出维度严格一致（如text-embedding-3-small为1536），
 * 换Embedding模型基本等于换维度，需要重建整个向量表（见9节部署注意事项）。
 */
@Configuration
public class PgVectorConfig {

    @Bean
    public EmbeddingStore<TextSegment> embeddingStore(
            @Value("${spring.datasource.pgvector.host}") String host,
            @Value("${spring.datasource.pgvector.port}") int port,
            @Value("${spring.datasource.pgvector.database}") String database,
            @Value("${spring.datasource.pgvector.user}") String user,
            @Value("${spring.datasource.pgvector.password}") String password) {
        return PgVectorEmbeddingStore.builder()
                .host(host)
                .port(port)
                .database(database)
                .user(user)
                .password(password)
                .table("rag_embeddings")
                .dimension(1536) // 与Embedding模型输出维度保持一致
                .createTable(true)
                .useIndex(true) // 启用向量索引，检索性能更好
                .build();
    }

    @Bean
    public EmbeddingModel embeddingModel() {
        // 以OpenAI协议兼容的Embedding接口为例，可换成通义千问等国产模型的兼容端点
        return OpenAiEmbeddingModel.builder()
                .apiKey(System.getenv("AI_API_KEY"))
                .baseUrl(System.getenv("AI_BASE_URL"))
                .modelName("text-embedding-3-small")
                .build();
    }
}
```

### 6.2 RagIngestionService：分段+向量化核心逻辑

```java
/**
 * RAG文档向量化服务：负责"清理旧向量 → 切片 → 向量化 → 写入pgvector → 回写映射表"整套流程。
 * 由DocumentService在文档保存成功后异步调用，任何一步异常都会把embedding_status置为FAILED，
 * 不影响MySQL里已经保存成功的正文（正文是数据真相源，向量化失败可以随时重跑）。
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class RagIngestionService {

    private final EmbeddingStore<TextSegment> embeddingStore;
    private final EmbeddingModel embeddingModel;
    private final DocChunkMappingMapper chunkMappingMapper;
    private final DocDocumentMapper documentMapper;

    @Async
    public void ingestAsync(DocDocumentPO doc) {
        try {
            documentMapper.updateEmbeddingStatus(doc.getId(), "PROCESSING");

            // 1. 清理该文档旧版本产生的所有向量，避免新旧内容同时被检索到（见5.4节策略A）
            List<String> oldVectorIds = chunkMappingMapper.listVectorIdsByDocumentId(doc.getId());
            if (!oldVectorIds.isEmpty()) {
                embeddingStore.removeAll(oldVectorIds);
                chunkMappingMapper.deleteByDocumentId(doc.getId());
            }

            // 2. 切片：chunkSize/chunkOverlap读取该文档自己的配置，支持逐文档定制分段策略
            DocumentSplitter splitter = DocumentSplitters.recursive(doc.getChunkSize(), doc.getChunkOverlap());
            Document document = Document.from(doc.getContentMarkdown(),
                    // knowledgeBaseId/isPublic是5.6节检索隔离过滤的关键字段，务必写入每一条元数据
                    Metadata.from(Map.of(
                            "documentId", String.valueOf(doc.getId()),
                            "title", doc.getTitle(),
                            "knowledgeBaseId", String.valueOf(doc.getKnowledgeBaseId()),
                            "isPublic", String.valueOf(doc.getIsPublic()),
                            "version", String.valueOf(doc.getCurrentVersion())
                    )));
            List<TextSegment> segments = splitter.split(document);

            // 3+4. 向量化并写入pgvector：EmbeddingStoreIngestor封装了"逐段生成向量+批量写入"的过程，
            // 每个segment在写入前补充chunkIndex，便于后续排查/重建定位到具体是第几段
            List<String> vectorIds = new ArrayList<>();
            for (int i = 0; i < segments.size(); i++) {
                TextSegment segment = segments.get(i);
                segment.metadata().put("chunkIndex", String.valueOf(i));
                Embedding embedding = embeddingModel.embed(segment).content();
                String vectorId = embeddingStore.add(embedding, segment); // 返回生成的embedding_id
                vectorIds.add(vectorId);
            }

            // 5. 回写映射表，供下次更新时精确删除；并把主表状态置为成功
            List<DocChunkMappingPO> mappings = new ArrayList<>();
            for (int i = 0; i < vectorIds.size(); i++) {
                DocChunkMappingPO m = new DocChunkMappingPO();
                m.setDocumentId(doc.getId());
                m.setChunkIndex(i);
                m.setVectorId(vectorIds.get(i));
                mappings.add(m);
            }
            chunkMappingMapper.insertBatch(mappings);
            documentMapper.updateEmbeddingStatus(doc.getId(), "SUCCESS");

        } catch (Exception e) {
            log.error("文档[{}]向量化失败", doc.getId(), e);
            documentMapper.updateEmbeddingStatus(doc.getId(), "FAILED");
        }
    }
}
```

> 说明：上面用逐段 `embed()` + `add()` 的写法是为了清晰展示每一步；实际项目里也可以直接用 LangChain4j 提供的 `EmbeddingStoreIngestor.builder().documentSplitter(splitter).embeddingModel(embeddingModel).embeddingStore(embeddingStore).build().ingest(document)` 一步完成切片+向量化+写入，效果等价，`IngestionResult` 里同样能拿到每段生成的 `TextSegment` 用于回填 `chunkIndex`。选择手动分步的写法是为了更方便地把 `chunkIndex` 和自定义元数据精确控制到每一段。

### 6.3 DocumentController：保存文档并触发向量化

```java
/**
 * 知识库文档管理接口。
 */
@RestController
@RequestMapping("/api/rag/documents")
@RequiredArgsConstructor
public class DocumentController {

    private final DocDocumentMapper documentMapper;
    private final DocKnowledgeBaseMemberMapper memberMapper;
    private final RagIngestionService ragIngestionService;
    private final DocImageService imageService;

    @PutMapping("/{id}")
    @Transactional
    public void save(@PathVariable Long id, @RequestBody SaveDocumentRequest request) {
        DocDocumentPO doc = documentMapper.selectById(id);

        // 权限校验：只有该文档所属知识库的成员才能编辑，防止跨知识库越权修改无关内容，
        // 这一步是"知识库隔离"能落地的关键前提之一（另一半在5.6节的检索过滤）。
        // 编辑文档只要求"是成员"（不区分role_id），比较宽松，符合团队协作场景；
        // 角色分级用在权限要求更高的操作上，见下面的removeMember示例。
        boolean isMember = memberMapper.exists(doc.getKnowledgeBaseId(), UserContext.getUserId());
        if (!isMember) {
            throw new AccessDeniedException("无权编辑该文档");
        }

        int newVersion = doc.getCurrentVersion() + 1;

        // 更新主表：正文、版本号（仅作递增计数，不保留历史）、分段参数、是否公开，
        // 状态先置为PENDING等待异步向量化
        doc.setContentMarkdown(request.getContentMarkdown());
        doc.setTitle(request.getTitle());
        doc.setIsPublic(request.getIsPublic());
        doc.setChunkSize(request.getChunkSize());
        doc.setChunkOverlap(request.getChunkOverlap());
        doc.setCurrentVersion(newVersion);
        doc.setEmbeddingStatus("PENDING");
        documentMapper.updateById(doc);

        // 同步图片引用关系（见5.7节）：把这次正文里实际用到的图片标记为USED，
        // 之前引用过、这次保存后不再出现的图片退回UPLOADED，交给定时任务判断是否要清理
        imageService.syncImageReferences(id, request.getContentMarkdown());

        // 异步触发向量化，不阻塞保存接口响应；事务提交后再触发，避免读到未提交的脏数据
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                ragIngestionService.ingestAsync(doc);
            }
        });
    }

    /**
     * 移除知识库成员：与"编辑文档"不同，这个操作要求当前用户在该知识库里的角色是KB_OWNER，
     * 体现role_id存在的意义——不是所有成员操作都用同一个权限门槛，管理成员这类高风险操作
     * 需要按角色code精确判断，而不是"只要是成员就行"。
     */
    @DeleteMapping("/knowledge-bases/{kbId}/members/{userId}")
    public void removeMember(@PathVariable Long kbId, @PathVariable Long userId) {
        String currentUserRoleCode = memberMapper.getRoleCode(kbId, UserContext.getUserId());
        if (!"KB_OWNER".equals(currentUserRoleCode)) {
            throw new AccessDeniedException("仅知识库所有者可管理成员");
        }
        memberMapper.delete(kbId, userId);
    }
}
```

### 6.4 RAG检索集成到对话（ContentRetriever）

```java
/**
 * 知识库检索器配置：基于pgvector做相似度检索，maxResults控制召回条数，
 * minScore过滤掉相似度过低（不相关）的片段，避免不相关内容污染Prompt。
 *
 * 关键点：不使用固定的.filter(...)，而是用.dynamicFilter(...)，
 * 每次检索发生时都根据"当前是谁在提问"现算过滤条件，
 * 从而实现5.6节描述的"我所在的知识库 + 所有公开文档"这种按用户维度动态变化的检索范围。
 */
@Configuration
@RequiredArgsConstructor
public class RagRetrieverConfig {

    private final EmbeddingStore<TextSegment> embeddingStore;
    private final EmbeddingModel embeddingModel;
    private final DocKnowledgeBaseMemberMapper memberMapper;

    @Bean
    public ContentRetriever contentRetriever() {
        return EmbeddingStoreContentRetriever.builder()
                .embeddingStore(embeddingStore)
                .embeddingModel(embeddingModel)
                .maxResults(5)   // 最多召回5个相关片段
                .minScore(0.6)   // 相似度低于0.6的片段直接丢弃，不进入Prompt
                .dynamicFilter(query -> buildIsolationFilter())
                .build();
    }

    /**
     * 构建"知识库隔离"过滤条件：knowledgeBaseId ∈ 当前用户所属的知识库ID列表 OR isPublic = true。
     * "所属"通过doc_knowledge_base_member表按user_id查出（一个用户可能同时属于多个知识库）；
     * 游客没有任何知识库成员关系，joinedKbIds为空列表，过滤条件退化为只保留isPublic=true的公开文档。
     * 建议对"用户所属的知识库ID列表"做短TTL缓存（如Redis缓存60秒），避免每次对话都查一次MySQL。
     */
    private Filter buildIsolationFilter() {
        SessionIdentityContext identity = SessionIdentityHolder.get();
        List<String> joinedKbIds = identity.loggedIn()
                ? memberMapper.listKnowledgeBaseIdsByUserId(identity.userId()).stream()
                        .map(String::valueOf).toList()
                : List.of(); // 游客：不属于任何知识库

        Filter publicOnly = metadataKey("isPublic").isEqualTo("true");
        if (joinedKbIds.isEmpty()) {
            return publicOnly;
        }
        return metadataKey("knowledgeBaseId").isIn(joinedKbIds).or(publicOnly);
    }
}
```

```java
/**
 * 支持知识库检索增强的AI助手接口：在原有ChatAssistant基础上新增一个变体，
 * 通过.contentRetriever(...)接入RAG能力，命中的知识片段会被自动拼进发给模型的Prompt。
 * 注意：因为contentRetriever内部用的是dynamicFilter，每次实际调用时才会current-用户维度地
 * 现算过滤条件，所以这个Bean本身可以是单例，不需要按用户单独创建。
 */
@Bean
public ChatAssistant ragChatAssistant(StreamingChatModel model, ChatMemoryProvider memoryProvider,
                                       ContentRetriever contentRetriever, WeatherTool weatherTool) {
    return AiServices.builder(ChatAssistant.class)
            .streamingChatModel(model)
            .chatMemoryProvider(memoryProvider)
            .contentRetriever(contentRetriever) // 接入RAG检索
            .tools(weatherTool)
            .build();
}
```

### 6.5 图片上传：后端实现（上传接口 + 引用同步 + 孤儿清理）

```java
/**
 * 文件存储抽象接口，屏蔽具体对象存储厂商差异（阿里云OSS/腾讯云COS/MinIO等实现二选一），
 * 业务代码只依赖这个接口，换存储厂商时不影响上层逻辑。
 */
public interface FileStorageService {
    /** 上传文件，返回可访问的完整URL */
    String upload(String storageKey, InputStream content, String contentType);
    /** 按storageKey删除文件 */
    void delete(String storageKey);
}
```

```java
/**
 * 图片上传接口：校验类型/大小/知识库成员身份后上传到对象存储，
 * 并在doc_image表插入一条初始状态为UPLOADED的记录（此时还不知道会不会被真正保存进文档）。
 */
@RestController
@RequestMapping("/api/rag/images")
@RequiredArgsConstructor
public class ImageUploadController {

    private static final Set<String> ALLOWED_TYPES = Set.of("image/png", "image/jpeg", "image/gif", "image/webp");
    private static final long MAX_SIZE = 5 * 1024 * 1024; // 5MB

    private final FileStorageService fileStorageService;
    private final DocKnowledgeBaseMemberMapper memberMapper;
    private final DocImageMapper imageMapper;

    @PostMapping("/upload")
    public UploadImageResponse upload(@RequestParam("file") MultipartFile file,
                                       @RequestParam("knowledgeBaseId") Long knowledgeBaseId) throws IOException {
        if (!ALLOWED_TYPES.contains(file.getContentType())) {
            throw new IllegalArgumentException("不支持的图片格式");
        }
        if (file.getSize() > MAX_SIZE) {
            throw new IllegalArgumentException("图片大小不能超过5MB");
        }
        // 上传前先校验当前用户是否是该知识库的成员，防止无关用户占用存储空间
        if (!memberMapper.exists(knowledgeBaseId, UserContext.getUserId())) {
            throw new AccessDeniedException("无权向该知识库上传图片");
        }

        // 随机生成storage_key，不用原始文件名，避免路径穿越/文件名冲突/信息泄露（如暴露原始文件名）
        String ext = StringUtils.getFilenameExtension(file.getOriginalFilename());
        String storageKey = "kb/%d/%s.%s".formatted(knowledgeBaseId, UUID.randomUUID(), ext);
        String url = fileStorageService.upload(storageKey, file.getInputStream(), file.getContentType());

        DocImagePO image = new DocImagePO();
        image.setKnowledgeBaseId(knowledgeBaseId);
        image.setStorageKey(storageKey);
        image.setUrl(url);
        image.setStatus("UPLOADED"); // 是否真的被文档引用，等文档保存时才知道，见DocImageService
        image.setUploaderId(UserContext.getUserId());
        imageMapper.insert(image);

        return new UploadImageResponse(url);
    }
}
```

```java
/**
 * 图片引用关系同步 + 孤儿图片清理服务。
 */
@Service
@RequiredArgsConstructor
public class DocImageService {

    private static final Pattern MARKDOWN_IMAGE_PATTERN = Pattern.compile("!\\[[^\\]]*]\\(([^)]+)\\)");

    private final DocImageMapper imageMapper;
    private final FileStorageService fileStorageService;

    /**
     * 文档保存时调用：解析正文里实际引用的图片URL，
     * 把这些URL对应的doc_image记录标记为USED并回填document_id；
     * 把"之前引用、这次不再出现"的图片退回UPLOADED，交给下面的定时清理任务判断是否删除。
     */
    @Transactional
    public void syncImageReferences(Long documentId, String contentMarkdown) {
        Set<String> referencedUrls = new HashSet<>();
        Matcher matcher = MARKDOWN_IMAGE_PATTERN.matcher(contentMarkdown);
        while (matcher.find()) {
            referencedUrls.add(matcher.group(1));
        }

        if (!referencedUrls.isEmpty()) {
            imageMapper.markUsed(documentId, referencedUrls);
        }
        // 之前属于这篇文档、但这次不在referencedUrls里的，说明被用户删掉了，退回UPLOADED
        imageMapper.markUnusedExcept(documentId, referencedUrls);
    }

    /**
     * 定时任务：每天凌晨清理超过24小时仍处于UPLOADED状态（即从未被任何文档正式引用，
     * 或曾被引用后又被移除）的孤儿图片，从对象存储和doc_image表里一并物理删除。
     */
    @Scheduled(cron = "0 0 3 * * ?")
    public void cleanupOrphanImages() {
        LocalDateTime threshold = LocalDateTime.now().minusHours(24);
        List<DocImagePO> orphans = imageMapper.listOrphans("UPLOADED", threshold);
        for (DocImagePO image : orphans) {
            fileStorageService.delete(image.getStorageKey());
            imageMapper.deleteById(image.getId());
        }
    }
}
```

### 6.6 图片上传：前端 Markdown 编辑器集成（md-editor-v3）

```vue
<!-- 知识库文档编辑页，md-editor-v3通过onUploadImg回调接管图片上传逻辑 -->
<template>
  <MdEditor
    v-model="contentMarkdown"
    :on-upload-img="handleUploadImg"
    :toolbars="toolbars"
  />
</template>

<script setup lang="ts">
import { MdEditor } from 'md-editor-v3'
import 'md-editor-v3/lib/style.css'

const contentMarkdown = ref('')
const knowledgeBaseId = ref<number>(/* 当前编辑的文档所属知识库ID */)

/**
 * md-editor-v3的图片上传回调：files是用户拖拽/粘贴/选择的文件列表，
 * 每个文件调用后端上传接口，拿到URL后通过callback统一交还给编辑器，
 * 编辑器会自动把![](url)插入到正文里，不需要手动拼接Markdown语法。
 */
async function handleUploadImg(files: File[], callback: (urls: string[]) => void) {
  const urls = await Promise.all(
    files.map(async (file) => {
      const formData = new FormData()
      formData.append('file', file)
      formData.append('knowledgeBaseId', String(knowledgeBaseId.value))
      const res = await fetch('/api/rag/images/upload', {
        method: 'POST',
        credentials: 'include',
        body: formData,
      })
      if (!res.ok) throw new Error('图片上传失败')
      const data = await res.json()
      return data.url
    })
  )
  callback(urls)
}
</script>
```

---

## 7. 关键流程时序说明

**文档编辑保存 → 向量化上线：**

1. 用户在前端 Markdown 编辑器修改内容并保存，`PUT /api/rag/documents/{id}` 携带正文、`chunkSize`、`chunkOverlap`；
2. `DocumentController` 在一个事务里完成"更新主表（正文覆盖、版本号+1、状态PENDING）"，事务提交后异步触发 `RagIngestionService.ingestAsync`；
3. 保存接口立刻返回成功，前端可根据 `embedding_status` 展示"知识库更新中…"提示；
4. 后台异步任务：先按 `doc_chunk_mapping` 精确删除该文档上一版本产生的所有旧向量，再用该文档的 `chunkSize`/`chunkOverlap` 重新切片、生成向量、写入 pgvector、回填映射表，最终把状态更新为 `SUCCESS`（失败则 `FAILED`，可人工触发重试）。

**对话时检索增强：**

1. 用户提问，`ContentRetriever` 把问题转成向量，先按5.6节的隔离规则算出过滤条件，再去 pgvector 做相似度检索，拿到 Top-K 相关分段（附带 `documentId`/`title`/`knowledgeBaseId` 元数据）；
2. 命中的分段被自动拼进发给主对话模型的 Prompt 上下文；
3. 模型基于知识库内容生成回答，前端可选地展示"参考来源"（标题，按 `documentId` 自行拼接跳转链接），复用主文档 SSE 事件协议追加一个 `rag_retrieved` 事件类型即可实现。

---

## 8. 部署与运维注意事项

1. **PostgreSQL 需要单独部署并启用 pgvector 扩展**（`CREATE EXTENSION vector`），与现有 MySQL 业务库是两套完全独立的数据源，互不影响，MySQL 那边的部署方式不需要任何改动；
2. **Embedding 模型维度必须与建表时的 `dimension` 严格一致**：如果后续更换 Embedding 模型（比如从 1536 维换成另一个维度的模型），旧向量表无法直接复用，需要新建向量表并对所有文档重新走一遍 `RagIngestionService.ingestAsync` 全量重建——这也是"MySQL 存正文、pgvector 只存派生向量"这套架构的价值所在：重建向量库不会丢失任何业务数据；
3. **异步向量化任务的可靠性**：文档量大或调用频繁时，`@Async` 线程池容量、失败重试、任务堆积监控都要考虑，量级较大的项目建议换成消息队列（如 RocketMQ/RabbitMQ）承载向量化任务，避免应用重启导致正在处理的任务丢失；
4. **批量写入性能**：单个文档切片数量较多时，逐条调用 Embedding 接口和逐条写入 pgvector 效率较低，建议使用 Embedding 模型的批量接口（大多数 Embedding API 支持一次传入多段文本）和 pgvector 的批量插入，减少网络往返次数；
5. **索引选择**：pgvector 的 `ivfflat` 索引构建快但召回率略低，`hnsw` 索引查询性能更好但构建和更新开销更大，文档更新频繁的知识库场景建议优先用 `hnsw`；
6. **权限控制**：知识库编辑接口属于后台管理功能，务必加角色权限校验，避免非管理员用户篡改知识库内容进而影响所有用户的AI回答质量。
