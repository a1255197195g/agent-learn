# SpringBoot + LangChain4j 流式AI会话系统开发文档

## 1. 项目概述

本项目基于 **Spring Boot** + **LangChain4j** 构建一个支持**游客**和**登录用户**的流式 AI 对话系统，核心能力包括：

- 游客免登录即可对话（基于设备标识临时会话）；
- 登录用户对话历史持久化，前端可回显历史会话列表与消息；
- 基于 SSE（Server-Sent Events）的流式输出，逐字返回 AI 回复；
- 支持 Function Calling（工具调用），并将工具调用的"思考过程"（调用了什么工具、传了什么参数、返回了什么结果）实时推送给前端展示；
- 所有 SSE 推送的数据统一封装为 JSON 结构（EventData），便于前端按 `type` 分类渲染。

---

## 2. 技术栈

| 分类 | 技术 |
|---|---|
| 后端框架 | Spring Boot 3.x |
| AI 编排框架 | LangChain4j（langchain4j-core / langchain4j-open-ai 等模型适配包） |
| 通信方式 | SSE（Spring MVC `SseEmitter`，无需引入 WebFlux） |
| 会话记忆 | LangChain4j `ChatMemory` + 自定义 `ChatMemoryStore`（持久化到数据库） |
| 持久层 | MyBatis-Plus / JPA（任选，文档以 MyBatis-Plus 为例） |
| 数据库 | MySQL |
| 游客身份识别 | Cookie + 拦截器生成的 `guestId`（UUID） |
| 登录用户身份识别 | 现有登录体系（Session/JWT，文中以 `UserContext.getUserId()` 代表） |
| 前端框架 | Vue 3 + TypeScript + Vite |
| 前端UI组件库 | Element Plus（对话框、按钮、头像、滚动容器等基础组件） |
| Markdown渲染 | markdown-it（渲染AI回复中的代码块、列表等格式） |
| 前端流式请求 | 原生 `fetch` + `ReadableStream` 手动解析 SSE（原因见6.8） |

> 说明：LangChain4j 版本较多变化较快，代码以 `AiServices` + `TokenStream` 主流 API 为例。**工具调用"开始事件"（`beforeToolExecution`）要求 LangChain4j 版本 ≥ 1.2.0**，**官方终止生成能力（`StreamingHandle.cancel()`，见4.9）要求版本 ≥ 1.8.0 且仍为实验性API**，本文档 pom.xml 已直接锁定 1.8.0 以同时满足两者；低于对应版本的项目请参考 4.4 / 4.9 节末尾的降级方案；其余核心接口（`onPartialResponse`/`onToolExecuted`/`onCompleteResponse`）在各 1.x 版本中基本保持稳定。

---

## 3. 整体架构

```
浏览器(EventSource/fetch stream)
        │  POST /api/chat/stream  (SSE)
        ▼
┌───────────────────────────┐
│   ChatController           │  解析 sessionId(会话) + 用户身份(游客/登录)
└──────────────┬─────────────┘
               ▼
┌───────────────────────────┐
│   ChatService               │  组装 memoryId、调用 AiServices 流式接口
└──────────────┬─────────────┘
               ▼
┌───────────────────────────┐
│ LangChain4j AiServices      │  StreamingChatModel + ChatMemory + Tools
│ (TokenStream 回调)          │
└──────────────┬─────────────┘
      ┌────────┼─────────┐
      ▼        ▼         ▼
  onPartialResponse  beforeToolExecution → onToolExecuted  onCompleteResponse
      │        │         │
      └────────┴─────────┘
               ▼
      封装成统一 EventData(JSON)
               ▼
        SseEmitter.send()
               ▼
          浏览器实时渲染
```

会话记忆与历史持久化分两条线：

1. **运行时记忆线**：`ChatMemoryStore` 负责给 LangChain4j 提供"上下文喂给大模型"用的消息列表（按 `memoryId` 存取，游客/登录用户统一走这一套，只是 `memoryId` 的生命周期不同）。
2. **展示历史线**：单独一张 `chat_message` 表，记录用户可见的结构化消息（角色、内容、工具调用信息、时间），仅登录用户持久化，用于前端"历史会话"列表回显，与 LangChain4j 内部记忆解耦，互不影响，便于前端自由展示。

---

## 4. 核心技术点说明

### 4.1 游客与登录用户的会话（Session）标识

- **登录用户**：会话以数据库中的 `conversation.id`（会话/对话框 ID）作为 `memoryId`，用户可以创建多个会话，历史会话可从数据库列出。
- **游客**：无数据库落库，使用拦截器在首次请求时生成 `guestId`（UUID）并写入 Cookie（如 `guest_id`，有效期比如 7 天），后续请求携带该 Cookie。游客的 `memoryId` 直接使用 `guest:{guestId}`，其对话记忆**只存内存/Redis（建议 Redis，带 TTL 自动过期）**，不写入历史消息表，因为游客没有登录身份，无法长期归档，也避免无限增长的匿名数据。

统一由一个 `SessionIdentity`（会话身份）概念抽象两者：

```java
/**
 * 会话身份：统一封装游客/登录用户的身份与记忆Key(memoryId)。
 * 上层 Controller/Service 不需要关心当前是游客还是登录用户，
 * 只需要拿到 memoryId 传给 LangChain4j 即可。
 */
public record SessionIdentity(
        boolean loggedIn,      // 是否登录用户
        Long userId,           // 登录用户ID，游客为null
        String guestId,        // 游客ID，登录用户为null
        Long conversationId,   // 登录用户当前会话ID（对应chat_conversation.id）
        String memoryId         // 最终喂给 LangChain4j 的记忆Key
) {}
```

### 4.2 会话记忆机制（ChatMemory）

LangChain4j 通过 `ChatMemoryProvider` 按 `memoryId` 惰性创建/获取 `ChatMemory` 实例，`ChatMemory` 内部通过 `ChatMemoryStore` 完成消息的读写。**默认的 `InMemoryChatMemoryStore` 重启即丢失**，因此本项目自定义了一个持久化实现：

- 登录用户：`memoryId = "user_conv:" + conversationId`，消息以 JSON 序列化后存入 `chat_memory` 表（或 Redis），保证服务重启 / 多实例部署下会话记忆不丢失。
- 游客：`memoryId = "guest:" + guestId`，建议直接使用 **Redis + TTL**（如 30 分钟不活跃自动过期），避免长期占用存储资源。

记忆窗口通过 `MessageWindowChatMemory.withMaxMessages(N)` 控制上下文长度（例如保留最近 20 条消息），防止 token 超限。

### 4.3 流式输出：SSE + TokenStream

后端使用 Spring MVC 原生 `SseEmitter`（无需切换到 WebFlux 响应式栈，`SseEmitter` 本身是异步的，配合 LangChain4j 的异步回调天然契合）。

LangChain4j 的 `AiServices` 若接口方法返回类型声明为 `TokenStream`，则自动开启流式模式，可以链式注册多个回调：

- `onPartialResponse(String)`：每次模型吐出一小段文本时触发（用于打字机效果）；
- `beforeToolExecution(BeforeToolExecution)`：模型已生成完整的工具调用参数、**即将执行该工具方法之前**触发（**需 LangChain4j ≥ 1.2.0**，详见 4.4）；
- `onToolExecuted(ToolExecution)`：某个工具方法**执行完毕之后**触发（可以拿到工具名、入参、返回值，各版本均支持）；
- `onCompleteResponse(ChatResponse)`：整轮回复完全结束时触发（可以拿到完整文本、token用量等）；
- `onError(Throwable)`：出现异常时触发。

### 4.4 工具调用过程可视化

> ⚠️ 版本说明：本节内容依赖 `beforeToolExecution` 回调，该回调自 **LangChain4j 1.2.0** 起才提供，务必确认项目依赖版本 ≥ 1.2.0（本文档 pom.xml 已锁定为可用版本）。若被迫使用 1.2.0 之前的旧版本，则只有 `onToolExecuted`（调用完成后）可用，无法在"调用发起"这一刻推送事件，只能退而求其次，在收到 `onToolExecuted` 时一次性把 `tool_call`/`tool_result` 两条事件补发给前端（体验上有轻微延迟，但仍能展示完整过程）。

LangChain4j 针对工具调用提供了三层不同粒度的回调，按触发时间从早到晚依次是：

| 回调 | 触发时机 | 最低版本要求 | 可获取信息 |
|---|---|---|---|
| `onPartialToolCall` | 模型**逐 token 流式生成**工具调用参数时，每收到一个片段就触发一次 | 较新版本（1.x 中后期，具体以官方 changelog 为准），且**依赖模型提供商是否支持流式工具调用** | 工具名 + **不完整**的参数片段（如 `{"` → `city` → `":"` → `London` → `"}` 逐步拼接） |
| `beforeToolExecution` | 参数已**完整拼接**、**即将执行** Java 方法**之前** | **1.2.0+** | 完整的 `ToolExecutionRequest`（工具名 + 完整入参），是本项目采用的"工具调用开始"事件来源 |
| `onToolExecuted` | Java 方法**执行完毕之后** | 各版本均支持 | 工具名 + 入参 + **执行结果** |

需要特别注意：**`onPartialToolCall` 并非所有模型提供商都支持**。像 Bedrock、Google、Mistral、Ollama 目前只会一次性返回完整的工具调用，不会逐 token 推送，此时 `onPartialToolCall` 不会被触发，只有 `onCompleteToolCall`/`beforeToolExecution` 会正常工作。因此本项目**不依赖** `onPartialToolCall`（避免因切换模型提供商导致该功能悄悄失效），而是统一使用 `beforeToolExecution` 作为"正在调用"事件来源——它是 LangChain4j 框架层自己触发的，不依赖具体 provider 是否支持流式参数，兼容性最好。

据此，`tool_call` / `tool_result` 两个事件分别真实对应：

- `tool_call`：来自 `beforeToolExecution` 回调，工具即将执行前推送，前端可以立即展示"🔧 正在调用 `queryWeather({city: "上海"})`"；
- `tool_result`：来自 `onToolExecuted` 回调，工具执行完毕后推送，前端更新为"→ 返回：晴，25℃"。

这样两个事件之间会有真实的时间差（对应工具方法的实际执行耗时，比如调用外部天气API的网络延迟），前端能看到"调用中"到"调用完成"的真实过程，而不是伪造的瞬时两连发。


### 4.5 EventData 统一 JSON 协议设计

所有通过 SSE 下发的数据统一使用如下 JSON 结构（`data:` 字段内容），前端只需要根据 `type` 分流处理：

```json
{
  "type": "token",
  "sessionId": "user_conv:1001",
  "data": {
    "content": "你好，"
  },
  "timestamp": 1731234567890
}
```

`type` 枚举取值：

| type | 含义 | data 结构 |
|---|---|---|
| `message_start` | 本轮回复开始 | `{ "messageId": "..." }` |
| `token` | 增量文本片段 | `{ "content": "..." }` |
| `tool_call` | 工具被调用 | `{ "toolName": "...", "arguments": {...} }` |
| `tool_result` | 工具执行结果 | `{ "toolName": "...", "result": "..." }` |
| `message_end` | 本轮回复结束 | `{ "fullContent": "...", "messageId": "...", "truncated": false }`（`truncated`见4.9，用户主动终止时为`true`） |
| `conversation_created` | 新会话在后端创建完成（懒创建，见4.7） | `{ "conversationId": 1008 }` |
| `conversation_title_updated` | 智能标题生成完成（见4.8） | `{ "conversationId": 1008, "title": "..." }` |
| `error` | 出错 | `{ "message": "..." }` |

统一封装为 Java DTO：

```java
/**
 * SSE 统一事件封装。
 * 所有流式事件都以该结构序列化为 JSON 后通过 SseEmitter 下发，
 * 前端只需switch(type)分流渲染，避免多种裸数据格式增加前端解析复杂度。
 */
@Data
@Builder
public class ChatEventData {

    /** 事件类型：message_start / token / tool_call / tool_result / message_end /
     *  conversation_created / conversation_title_updated / error */
    private String type;

    /** 当前会话memoryId，便于前端多会话并发时区分归属 */
    private String sessionId;

    /** 具体载荷，不同type对应不同结构，前端按需取字段 */
    private Object data;

    /** 服务端时间戳，便于前端排序/调试 */
    private long timestamp = System.currentTimeMillis();
}
```

### 4.6 历史消息持久化与前端回显

登录用户每一轮对话结束后（`onCompleteResponse` / `onToolExecuted` 触发时），异步写入 `chat_message` 表，记录：

- 用户消息（role=user）
- AI 回复的完整文本（role=assistant）
- 若有工具调用，将工具调用轨迹以 JSON 形式存入 `tool_calls` 字段，便于历史回显时同样能看到当时的"过程"，而不只是最终答案。

前端展示历史会话分两步：

1. `GET /api/chat/conversations` 列出该用户所有会话（标题、最近更新时间）；
2. `GET /api/chat/conversations/{id}/messages` 拉取某个会话的完整消息列表（含工具调用轨迹），前端按与实时流式相同的渲染组件进行"静态回放"。

### 4.7 会话创建时机：懒创建（点"新会话"不建库，发第一条消息才建库）

会话（`chat_conversation` 记录）的创建时机有两种可选方案：

| 方案 | 说明 | 结论 |
|---|---|---|
| A. 点击"新会话"按钮时创建 | 前端点按钮即调用后端建库接口 | ❌ 用户点了按钮但没发消息就离开，会产生大量空会话垃圾数据 |
| B. 发送第一条消息时创建（懒创建） | 点"新会话"仅是前端本地重置UI，不请求后端；真正发消息时后端才建库 | ✅ 本项目采用此方案 |

具体交互流程：

1. 用户点击"新会话" → **前端只做本地状态重置**：`conversationId` 置为 `null`，清空消息区 UI，**不调用任何后端接口**；
2. 用户输入并发送第一句话 → 请求 `POST /api/chat/stream`，请求体 `conversationId: null`；
3. 后端 `resolveMemoryId` 方法判断到 `conversationId == null`，说明这是一次"新会话首条消息"，此时才真正 `INSERT` 一条 `chat_conversation` 记录，得到新的 `conversationId`；
4. 后端通过一条 `conversation_created` 事件把新生成的 `conversationId` 推送给前端（见 6.5 代码），前端收到后写入本地状态，并把这条新会话插入左侧历史列表；
5. 之后同一会话的所有后续消息，前端都会带上这个 `conversationId`，不再触发新建逻辑。

> 游客不受此逻辑影响：游客的 `memoryId = guest:{guestId}` 本身就是懒创建的（Redis key 首次写入即自动创建，无需显式建库），且游客不产生 `chat_conversation` 记录。

### 4.8 会话智能标题生成

新会话默认标题（如"新会话"）体验较差，理想效果是像本产品一样：**根据用户第一轮的提问（及AI首次回复）自动生成一个简短、精准的标题**，且仅在第一轮生成一次，之后话题延伸也不再改变，保持稳定。

核心设计要点：

- **专用轻量模型**：标题生成是简单任务，不复用主对话的大模型，单独配置一个响应快、成本低的模型实例（如 `gpt-4o-mini` 一类），并限制 `maxTokens`（如30）控制输出长度和成本；
- **专用 Prompt 约束格式**：明确要求"不超过N字、不要标点、不要解释性文字、直接输出标题本身"，靠 Prompt 而不是复杂的结构化输出（JSON/Function Calling）保证质量和可控性，短语场景没必要引入结构化开销；
- **仅第一轮触发**：在 Controller 的 `onCompleteResponse` 回调中判断"本次是否新建会话的第一轮"，是则调用标题生成，避免话题漂移导致标题频繁变化，也节省不必要的模型调用；
- **同步等待 + 超时兜底**：标题生成采用同步等待（而非纯异步"打了就跑"），是为了能在关闭 SSE 连接前把最终标题一并推给前端，避免前端还要额外轮询/刷新会话列表；但必须设置较短的超时（如1.5秒），超时或异常一律降级为"截取问题前N个字"的规则兜底，保证不阻塞主对话流程。

### 4.9 会话停止（终止生成）机制

流式输出过程中用户点击"终止"按钮，涉及三个层面：前端如何立即停止渲染、后端能不能真的掐断模型调用、已经生成的半截内容要不要保留。这里重点说明后端"能不能及时终止"这一点——**取决于 LangChain4j 版本，有两条完全不同的实现路径**。

> ⚠️ 版本说明：LangChain4j 官方的取消能力（`StreamingHandle.cancel()`）**要求版本 ≥ 1.8.0**，且目前仍标注为 `@Experimental`（实验性，后续版本方法签名可能调整）。低于 1.8.0（含本文档最初锁定的 1.2.0）的项目只能采用"方案A：自行维护取消标记"。

**方案A（LangChain4j < 1.8.0，含 1.2.0）：自行维护取消标记，无法真正掐断底层连接**

在 `onPartialResponse` 回调里，每次收到文本片段都先检查一个自己维护的 `AtomicBoolean` 取消标记，一旦被置为 `true`，立即停止向前端转发（SSE连接随之关闭），用户体感是"瞬间停止"。但这**只是应用层不再理会后续输出**，LangChain4j 与模型提供商之间的底层 HTTP 连接并没有被主动关闭，模型可能在后台继续生成、继续消耗算力/计费，直到它自己认为回答完了、或触发超时。适合"用户体验优先，成本次要"的场景，实现简单、无版本依赖。

**方案B（LangChain4j ≥ 1.8.0）：官方 `StreamingHandle.cancel()`，能真正关闭连接**

调用 `TokenStream.onPartialResponseWithContext((partialResponse, context) -> { if (取消) context.streamingHandle().cancel(); })`，触发后 LangChain4j 会**真正关闭与模型提供商之间的连接**，理论上能省下后续的算力/token成本。但有两个必须注意的代价：

1. **调用 `cancel()` 之后，`TokenStream` 不会再收到任何后续回调**，包括 `onCompleteResponse` 也不会触发——这意味着"记忆自动持久化"（`ChatMemoryStore.updateMessages`，本来在 `onCompleteResponse` 后由 LangChain4j 自动完成）和"历史落库"这两步都不会自动发生，必须在触发取消的那一刻**手动**把已经攒到的部分内容写入记忆和历史，否则用户下一轮提问时模型会"失忆"，感知不到自己刚才说过什么；
2. **是否真的省下算力/计费，取决于模型提供商是否遵守连接断开信号**，LangChain4j 只保证"关闭连接"这个动作本身，提供商服务端是否因此提前终止计算属于提供商侧的实现细节，不同厂商可能不一致，建议实测确认（比如断连后查看账单，看扣费是否只对应到已生成的部分）。

**两个方案的取舍建议**：如果项目暂时锁定在 1.2.0（比如本文档 6.4 节 `beforeToolExecution` 场景不需要升级），直接用方案A即可，实现简单、体验上不打折扣，唯一代价是可能多花一点模型调用成本；如果升级到 1.8.0+，建议**两个方案同时保留**——用方案A的取消标记做统一的"是否已取消"判断入口，方案B的 `streamingHandle().cancel()` 作为"如果当前provider支持就顺手调用"的锦上添花，即使 `cancel()` 因某些provider模块尚未完全适配而没有生效，方案A的标记检查依然能保证用户体验层面的"立即停止"不受影响。

**已经生成的半截内容怎么处理**：无论走哪个方案，用户已经在界面上看到的文字都不应该消失，需要按"提前触发的 `onCompleteResponse`"来处理——把已经攒到的内容和工具调用轨迹正常写入 `ChatMemory` 和历史消息表，只是额外打一个 `truncated`（是否被截断）标记，方便前端在历史回放时提示"该回复已被中断"。这也是豆包、千问、ChatGPT 等主流产品的通用做法：终止后内容原样保留、写入历史，同一会话可以继续追问，不会出现"提问答不上"的语境断裂。

---

## 5. 数据库设计

```sql
-- 用户表：登录体系基础表，chat_conversation.user_id 逻辑关联到本表id
-- （项目中是否建实际外键约束视团队规范而定，MyBatis-Plus项目通常只做逻辑关联，
--  不强制加DB级FK，避免分库分表/批量操作时的额外限制，此处仅作说明）
CREATE TABLE sys_user (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    username VARCHAR(64) NOT NULL COMMENT '登录账号',
    password VARCHAR(128) NOT NULL COMMENT '密码，需加密存储（如BCrypt），禁止明文',
    nickname VARCHAR(64) DEFAULT NULL COMMENT '昵称，用于前端展示',
    avatar VARCHAR(256) DEFAULT NULL COMMENT '头像URL',
    status TINYINT NOT NULL DEFAULT 1 COMMENT '账号状态：1正常 0禁用',
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    UNIQUE KEY uk_username (username)
) COMMENT='用户表（登录体系）';

-- 会话（对话框）表，仅登录用户拥有
-- 注意：id不使用AUTO_INCREMENT，改由应用层通过雪花算法生成后插入，
-- 原因：本表id会暴露在URL中（GET /api/chat/conversations/{id}/messages），
-- 自增ID连续可猜，容易被枚举遍历，改用雪花ID堵住该攻击面（详见6.2节实体类说明）；
-- 其余表（sys_user/chat_message）不直接暴露在URL且访问均有归属校验，沿用自增ID即可，无需过度设计。
CREATE TABLE chat_conversation (
    id BIGINT PRIMARY KEY COMMENT '雪花算法生成的分布式ID，非数据库自增',
    user_id BIGINT NOT NULL COMMENT '所属用户ID，逻辑关联sys_user.id',
    title VARCHAR(128) DEFAULT '新会话' COMMENT '会话标题，可用首条消息摘要生成',
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    KEY idx_user_id (user_id)
) COMMENT='用户会话（对话框）表';

-- 消息表：用于前端历史回显（结构化、可读性强），与LangChain4j记忆存储解耦
CREATE TABLE chat_message (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    conversation_id BIGINT NOT NULL COMMENT '所属会话ID，对应chat_conversation.id（雪花ID）',
    role VARCHAR(16) NOT NULL COMMENT 'user/assistant/tool',
    content TEXT COMMENT '文本内容',
    tool_calls JSON COMMENT '本条消息关联的工具调用轨迹，数组结构',
    truncated TINYINT NOT NULL DEFAULT 0 COMMENT '1=该assistant消息因用户主动终止生成而不完整，见4.9',
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    KEY idx_conversation_id (conversation_id)
) COMMENT='会话消息明细表(用于前端回显)';

-- LangChain4j记忆持久化表：给大模型喂上下文用，登录用户使用
CREATE TABLE chat_memory (
    memory_id VARCHAR(128) PRIMARY KEY COMMENT '对应 user_conv:{conversationId}，conversationId为雪花ID',
    messages LONGTEXT NOT NULL COMMENT 'LangChain4j ChatMessage 列表的JSON序列化',
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
) COMMENT='LangChain4j会话记忆持久化(登录用户)';
```

```java
/**
 * 会话实体：主键使用雪花算法生成的分布式ID（MyBatis-Plus内置ASSIGN_ID策略），
 * 而不是数据库自增，因为该id会暴露在URL中（GET /api/chat/conversations/{id}/messages），
 * 自增ID连续可猜、容易被枚举遍历，换成雪花ID后不连续、不可预测，
 * 同时依然是BIGINT，不损失索引和存储上的性能优势。
 *
 * 其余实体（ChatMessagePO/SysUserPO）不直接暴露在URL、且访问都强制走归属校验，
 * 沿用@TableId(type = IdType.AUTO)数据库自增即可，无需同等处理。
 */
@Data
@TableName("chat_conversation")
public class ChatConversationPO {

    @TableId(type = IdType.ASSIGN_ID) // 雪花算法，插入时由MyBatis-Plus自动生成并回填到该字段
    private Long id;

    private Long userId;
    private String title;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
```

> 使用 `IdType.ASSIGN_ID` 后，调用 `conversationMapper.insert(po)` 完成插入时，`po.getId()` 会被 MyBatis-Plus 自动回填为生成的雪花ID，`chatHistoryService.createConversation(...)` 直接返回 `po.getId()` 即可，业务代码几乎无感知，只是主键生成方式从"数据库自增"换成了"应用层生成"。

> 游客记忆建议直接用 Redis：`key = guest:{guestId}`，`value = 消息JSON`，设置 `EXPIRE 1800`（30分钟），无需建表。

---

## 6. 关键代码

### 6.1 pom.xml 关键依赖

```xml
<dependencies>
    <!-- LangChain4j 核心
         注意：beforeToolExecution回调（工具调用开始事件，见4.4）要求版本 >= 1.2.0；
         终止生成用到的官方StreamingHandle.cancel()（见4.9方案B）要求版本 >= 1.8.0（仍标注@Experimental）。
         这里直接锁定1.8.0，同时满足两者；若项目暂不需要"真正掐断连接"的取消能力，
         保持在1.2.0也可以正常运行，只是只能用4.9节的方案A（自行维护取消标记）。 -->
    <dependency>
        <groupId>dev.langchain4j</groupId>
        <artifactId>langchain4j</artifactId>
        <version>1.8.0</version>
    </dependency>
    <!-- 以OpenAI协议模型为例，兼容通义千问/DeepSeek等OpenAI协议兼容服务 -->
    <dependency>
        <groupId>dev.langchain4j</groupId>
        <artifactId>langchain4j-open-ai</artifactId>
        <version>1.8.0</version>
    </dependency>
    <dependency>
        <groupId>org.springframework.boot</groupId>
        <artifactId>spring-boot-starter-web</artifactId>
    </dependency>
    <dependency>
        <groupId>com.baomidou</groupId>
        <artifactId>mybatis-plus-boot-starter</artifactId>
        <version>3.5.7</version>
    </dependency>
    <dependency>
        <groupId>redis.clients</groupId>
        <artifactId>jedis</artifactId>
    </dependency>
</dependencies>
```

### 6.2 会话身份解析拦截器（游客/登录统一处理）

```java
/**
 * 会话身份拦截器：
 * 1. 若用户已登录（从已有登录体系取得userId），身份类型为登录用户；
 * 2. 若未登录，检查Cookie中是否有guest_id，没有则生成UUID并写回Cookie；
 * 解析结果放入ThreadLocal，供后续Controller/Service直接获取，
 * 避免每层都重复解析Cookie/登录态。
 */
@Component
public class SessionIdentityInterceptor implements HandlerInterceptor {

    private static final String GUEST_COOKIE_NAME = "guest_id";
    private static final int GUEST_COOKIE_MAX_AGE = 7 * 24 * 3600; // 7天

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        Long userId = UserContext.getUserIdOrNull(); // 复用现有登录体系，未登录返回null

        if (userId != null) {
            // 登录用户：conversationId 由前端在请求参数中传入（选择的会话），
            // 若为空表示"新建会话"，由Service层负责建库并回填
            SessionIdentityHolder.set(new SessionIdentityContext(true, userId, null));
            return true;
        }

        // 游客：从Cookie取guestId，没有则生成并写回
        String guestId = readCookie(request, GUEST_COOKIE_NAME);
        if (guestId == null) {
            guestId = UUID.randomUUID().toString().replace("-", "");
            Cookie cookie = new Cookie(GUEST_COOKIE_NAME, guestId);
            cookie.setPath("/");
            cookie.setMaxAge(GUEST_COOKIE_MAX_AGE);
            cookie.setHttpOnly(true);
            response.addCookie(cookie);
        }
        SessionIdentityHolder.set(new SessionIdentityContext(false, null, guestId));
        return true;
    }

    private String readCookie(HttpServletRequest request, String name) {
        if (request.getCookies() == null) return null;
        return Arrays.stream(request.getCookies())
                .filter(c -> name.equals(c.getName()))
                .map(Cookie::getValue)
                .findFirst()
                .orElse(null);
    }
}
```

### 6.3 自定义 ChatMemoryStore（登录用户持久化到数据库）

```java
/**
 * 登录用户的会话记忆持久化实现。
 * LangChain4j在每轮对话后会调用updateMessages()保存最新上下文，
 * 下次对话前调用getMessages()加载历史上下文喂给大模型。
 * 这里将ChatMessage列表序列化为JSON存入chat_memory表。
 *
 * 注意：该Store只负责"喂给大模型的上下文"，与用于前端展示的
 * chat_message表是两套独立数据，职责分离，互不影响。
 */
@Component
@RequiredArgsConstructor
public class PersistentChatMemoryStore implements ChatMemoryStore {

    private final ChatMemoryMapper chatMemoryMapper; // MyBatis-Plus Mapper

    @Override
    public List<ChatMessage> getMessages(Object memoryId) {
        ChatMemoryPO po = chatMemoryMapper.selectById((String) memoryId);
        if (po == null || po.getMessages() == null) {
            return new ArrayList<>();
        }
        // LangChain4j提供的ChatMessageDeserializer，可将JSON还原为ChatMessage多态列表
        return ChatMessageDeserializer.messagesFromJson(po.getMessages());
    }

    @Override
    public void updateMessages(Object memoryId, List<ChatMessage> messages) {
        String json = ChatMessageSerializer.messagesToJson(messages);
        ChatMemoryPO po = new ChatMemoryPO();
        po.setMemoryId((String) memoryId);
        po.setMessages(json);
        chatMemoryMapper.insertOrUpdate(po); // 存在则更新，不存在则插入
    }

    @Override
    public void deleteMessages(Object memoryId) {
        chatMemoryMapper.deleteById((String) memoryId);
    }
}
```

游客的 `ChatMemoryStore` 用 Redis 实现思路一致，仅 `getMessages/updateMessages` 换成 Redis 的 `get/setex`，此处不再赘述。

实际项目中可以用一个"路由型"Store，根据 `memoryId` 前缀（`user_conv:` / `guest:`）分发到DB实现或Redis实现：

```java
/**
 * 路由型ChatMemoryStore：根据memoryId前缀区分登录用户(DB持久化)和游客(Redis+TTL)，
 * 让AiServices只需要注入一个Store即可同时支持两种用户类型。
 */
@Component
@RequiredArgsConstructor
public class RoutingChatMemoryStore implements ChatMemoryStore {

    private final PersistentChatMemoryStore userStore; // DB实现
    private final RedisChatMemoryStore guestStore;      // Redis实现(TTL自动过期)

    private ChatMemoryStore route(Object memoryId) {
        return ((String) memoryId).startsWith("guest:") ? guestStore : userStore;
    }

    @Override
    public List<ChatMessage> getMessages(Object memoryId) {
        return route(memoryId).getMessages(memoryId);
    }

    @Override
    public void updateMessages(Object memoryId, List<ChatMessage> messages) {
        route(memoryId).updateMessages(memoryId, messages);
    }

    @Override
    public void deleteMessages(Object memoryId) {
        route(memoryId).deleteMessages(memoryId);
    }
}
```

### 6.4 AiServices 定义（含工具、流式接口）

```java
/**
 * AI助手接口：LangChain4j通过AiServices动态代理生成实现类。
 * 返回类型为TokenStream即代表该方法为流式模式。
 * @MemoryId标注的参数用于告诉LangChain4j按哪个key读写ChatMemory。
 * @UserMessage标注实际发送给大模型的用户输入。
 */
public interface ChatAssistant {

    @SystemMessage("""
        你是一个专业、友好的AI助手。
        当用户的问题涉及天气、订单查询等信息时，请调用提供的工具获取真实数据后再回答，
        不要凭空编造工具能力范围之外的信息。
        """)
    TokenStream chat(@MemoryId String memoryId, @UserMessage String userMessage);
}
```

```java
/**
 * 工具定义：LangChain4j会自动将@Tool方法的签名（含参数描述）
 * 转换为大模型可理解的Function Schema，模型判断需要时会发起调用。
 */
@Component
public class WeatherTool {

    @Tool("查询指定城市的实时天气")
    public String queryWeather(@P("城市名称，如：上海") String city) {
        // 实际项目中此处调用真实天气API
        return city + "：晴，26℃，东南风3级";
    }
}
```

```java
/**
 * 组装AiServices Bean：注入流式模型、记忆Provider（每个memoryId独立窗口）、工具实例。
 */
@Configuration
@RequiredArgsConstructor
public class AiAssistantConfig {

    private final RoutingChatMemoryStore chatMemoryStore;
    private final WeatherTool weatherTool;

    @Bean
    public StreamingChatModel streamingChatModel() {
        return OpenAiStreamingChatModel.builder()
                .apiKey(System.getenv("AI_API_KEY"))
                .baseUrl(System.getenv("AI_BASE_URL")) // 支持兼容OpenAI协议的国产模型网关
                .modelName("gpt-4o-mini")
                .build();
    }

    @Bean
    public ChatMemoryProvider chatMemoryProvider() {
        // 按memoryId惰性创建独立的记忆窗口，最多保留最近20条消息，防止上下文过长
        return memoryId -> MessageWindowChatMemory.builder()
                .id(memoryId)
                .maxMessages(20)
                .chatMemoryStore(chatMemoryStore)
                .build();
    }

    @Bean
    public ChatAssistant chatAssistant(StreamingChatModel model, ChatMemoryProvider memoryProvider) {
        return AiServices.builder(ChatAssistant.class)
                .streamingChatModel(model)
                .chatMemoryProvider(memoryProvider)
                .tools(weatherTool) // 可注册多个工具Bean
                .build();
    }
}
```

### 6.5 会话智能标题生成（专用轻量模型 + Prompt）

```java
/**
 * 专用于生成会话标题的非流式模型配置。
 * 与主对话模型(streamingChatModel)是完全独立的Bean，
 * 选用轻量/快速模型，并限制maxTokens控制成本与延迟。
 */
@Configuration
public class TitleModelConfig {

    @Bean
    public ChatModel titleChatModel() {
        return OpenAiChatModel.builder()
                .apiKey(System.getenv("AI_API_KEY"))
                .baseUrl(System.getenv("AI_BASE_URL")) // 兼容OpenAI协议的国产模型网关同样适用
                .modelName("gpt-4o-mini")   // 选用便宜快速的模型，不与主对话模型混用
                .maxTokens(30)               // 标题很短，限制输出长度省钱
                .temperature(0.3)            // 低温度，输出更稳定不发散
                .build();
    }
}
```

```java
/**
 * 标题生成服务：仅在会话第一轮对话完成后触发一次。
 * 通过限定输出格式的Prompt约束模型只输出标题本身，
 * 并配合超时兜底，避免标题生成拖慢/阻塞主对话流程。
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class TitleGenerationService {

    private final ChatModel titleChatModel;
    private final ChatConversationMapper conversationMapper;

    private static final String TITLE_PROMPT = """
        请根据下面的对话内容生成一个简短的会话标题。
        要求：
        1. 不超过12个汉字（或8个英文单词）；
        2. 直接概括对话主题，不要"关于xxx的对话"这种废话前缀；
        3. 不要标点符号、不要引号、不要句号；
        4. 只输出标题本身，禁止任何解释性文字。

        用户：%s
        助手：%s
        """;

    /**
     * 同步生成标题，带超时兜底（最多等待1.5秒）。
     * 之所以选择同步等待而不是纯异步"打了就跑"，是为了能在
     * SSE连接关闭前把最终标题一并推给前端，避免前端额外轮询列表接口。
     */
    public String generateWithTimeout(String userMessage, String aiReply) {
        CompletableFuture<String> future = CompletableFuture.supplyAsync(() -> {
            String prompt = TITLE_PROMPT.formatted(truncate(userMessage, 200), truncate(aiReply, 300));
            String raw = titleChatModel.chat(prompt);
            return sanitize(raw);
        });
        try {
            return future.get(1500, TimeUnit.MILLISECONDS);
        } catch (Exception e) {
            // 超时/异常一律降级为规则截断兜底，保证不阻塞主对话流程
            log.warn("智能标题生成超时/失败，回退为截断标题: {}", e.getMessage());
            return truncate(userMessage, 16);
        }
    }

    /** 更新会话标题 */
    public void updateConversationTitle(Long conversationId, String title) {
        ChatConversationPO po = new ChatConversationPO();
        po.setId(conversationId);
        po.setTitle(title);
        conversationMapper.updateById(po);
    }

    /** 去除模型可能返回的引号、句号、多余空白等，做最终净化 */
    private String sanitize(String title) {
        return title.replaceAll("[\"'“”。.\\n]", "").trim();
    }

    private String truncate(String text, int max) {
        return text.length() > max ? text.substring(0, max) : text;
    }
}
```

### 6.6 Controller：SSE 流式接口（核心，含懒创建会话与智能标题）

```java
/**
 * 流式对话Controller。
 * 使用SseEmitter异步推送，配合LangChain4j的TokenStream回调，
 * 将文本片段/工具调用/结束事件统一封装为ChatEventData下发前端。
 */
@RestController
@RequestMapping("/api/chat")
@RequiredArgsConstructor
public class ChatStreamController {

    private final ChatAssistant chatAssistant;
    private final ChatHistoryService chatHistoryService; // 负责登录用户的历史落库
    private final TitleGenerationService titleGenerationService; // 负责会话智能标题生成

    @PostMapping(value = "/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter stream(@RequestBody ChatStreamRequest request) {
        // 0L 表示永不超时，长对话场景建议自行设置合理超时时间并做好前端重连
        SseEmitter emitter = new SseEmitter(0L);

        SessionIdentityContext identity = SessionIdentityHolder.get();
        // 懒创建标记：进入resolveMemoryId前conversationId为空，代表这是新会话的第一轮，
        // 记录下来供onCompleteResponse回调判断是否需要触发标题生成
        boolean isFirstRound = identity.loggedIn() && request.getConversationId() == null;

        // 根据登录/游客状态，解析出最终喂给LangChain4j的memoryId；
        // 登录用户若未指定conversationId，在这里才真正建库（懒创建，见4.7），
        // 并把新生成的conversationId回填到request，供后续落库/标题更新使用
        String memoryId = resolveMemoryId(identity, request);

        if (isFirstRound) {
            // 新会话已在resolveMemoryId中建库完成，推送conversation_created事件，
            // 前端收到后更新本地conversationId并把新会话插入左侧列表
            sendEvent(emitter, ChatEventData.builder()
                    .type("conversation_created")
                    .sessionId(memoryId)
                    .data(Map.of("conversationId", request.getConversationId()))
                    .build());
        }

        String messageId = UUID.randomUUID().toString();
        // 消息开始事件：前端可据此创建一条"AI正在输入..."的占位气泡
        sendEvent(emitter, ChatEventData.builder()
                .type("message_start")
                .sessionId(memoryId)
                .data(Map.of("messageId", messageId))
                .build());

        StringBuilder fullContent = new StringBuilder();       // 累积完整回复，用于落库
        List<Map<String, Object>> toolTrace = new ArrayList<>(); // 累积工具调用轨迹，用于落库

        TokenStream tokenStream = chatAssistant.chat(memoryId, request.getMessage());

        tokenStream
            // 每次模型吐出增量文本片段时触发，用于打字机效果
            .onPartialResponse(partialText -> {
                fullContent.append(partialText);
                sendEvent(emitter, ChatEventData.builder()
                        .type("token")
                        .sessionId(memoryId)
                        .data(Map.of("content", partialText))
                        .build());
            })
            // 工具即将执行前触发（要求LangChain4j >= 1.2.0，见4.4版本说明）：
            // 此时模型已经把完整的调用参数生成完毕，但Java方法尚未真正执行，
            // 是真正意义上的"工具调用开始"事件，而不是事后补发的伪实时
            .beforeToolExecution(beforeToolExecution -> {
                String toolName = beforeToolExecution.request().name();
                String arguments = beforeToolExecution.request().arguments(); // JSON字符串

                sendEvent(emitter, ChatEventData.builder()
                        .type("tool_call")
                        .sessionId(memoryId)
                        .data(Map.of("toolName", toolName, "arguments", arguments))
                        .build());
            })
            // 某个工具执行完成之后触发（各版本均支持）：可拿到工具名、入参、返回结果，
            // 与beforeToolExecution之间的时间差即为工具方法的真实执行耗时
            .onToolExecuted(toolExecution -> {
                String toolName = toolExecution.request().name();
                String arguments = toolExecution.request().arguments(); // JSON字符串
                String result = toolExecution.result();

                sendEvent(emitter, ChatEventData.builder()
                        .type("tool_result")
                        .sessionId(memoryId)
                        .data(Map.of("toolName", toolName, "result", result))
                        .build());

                toolTrace.add(Map.of("toolName", toolName, "arguments", arguments, "result", result));
            })
            // 整轮回复完全结束
            .onCompleteResponse(chatResponse -> {
                sendEvent(emitter, ChatEventData.builder()
                        .type("message_end")
                        .sessionId(memoryId)
                        .data(Map.of("messageId", messageId, "fullContent", fullContent.toString()))
                        .build());

                // 仅"新会话的第一轮"触发智能标题生成，之后话题延伸不再重新生成，
                // 采用同步等待+超时兜底，保证能在关闭连接前把标题一并推给前端
                if (isFirstRound) {
                    String title = titleGenerationService.generateWithTimeout(
                            request.getMessage(), fullContent.toString());
                    titleGenerationService.updateConversationTitle(request.getConversationId(), title);

                    sendEvent(emitter, ChatEventData.builder()
                            .type("conversation_title_updated")
                            .sessionId(memoryId)
                            .data(Map.of("conversationId", request.getConversationId(), "title", title))
                            .build());
                }

                emitter.complete();

                // 仅登录用户异步落库，用于历史会话回显；游客不持久化到chat_message表
                if (identity.loggedIn()) {
                    chatHistoryService.saveRoundAsync(
                            request.getConversationId(), request.getMessage(),
                            fullContent.toString(), toolTrace);
                }
            })
            .onError(throwable -> {
                sendEvent(emitter, ChatEventData.builder()
                        .type("error")
                        .sessionId(memoryId)
                        .data(Map.of("message", throwable.getMessage()))
                        .build());
                emitter.completeWithError(throwable);
            })
            .start(); // 触发实际的流式请求

        return emitter;
    }

    /**
     * 统一的事件发送方法：将ChatEventData序列化为JSON字符串写入SSE，
     * 前端EventSource/fetch-stream读取的data字段即为该JSON。
     */
    private void sendEvent(SseEmitter emitter, ChatEventData event) {
        try {
            emitter.send(SseEmitter.event()
                    .data(JSON.toJSONString(event), MediaType.APPLICATION_JSON)); // fastjson/Jackson均可
        } catch (IOException e) {
            emitter.completeWithError(e);
        }
    }

    private String resolveMemoryId(SessionIdentityContext identity, ChatStreamRequest request) {
        if (identity.loggedIn()) {
            Long conversationId = request.getConversationId();
            if (conversationId == null) {
                // 懒创建（见4.7）：仅在第一条消息发出时才真正建库，
                // 标题先给一个占位默认值，稍后在onCompleteResponse中由智能标题覆盖
                conversationId = chatHistoryService.createConversation(identity.userId(), request.getMessage());
                request.setConversationId(conversationId); // 回填，供落库/标题更新等后续逻辑复用
            }
            return "user_conv:" + conversationId;
        }
        return "guest:" + identity.guestId();
    }
}
```

### 6.7 历史会话查询接口（前端回显）

```java
/**
 * 历史会话相关接口，仅登录用户可用。
 */
@RestController
@RequestMapping("/api/chat")
@RequiredArgsConstructor
public class ChatHistoryController {

    private final ChatHistoryService chatHistoryService;

    /** 会话列表：展示在左侧边栏 */
    @GetMapping("/conversations")
    public List<ConversationVO> listConversations() {
        Long userId = UserContext.getUserId();
        return chatHistoryService.listConversations(userId);
    }

    /**
     * 某会话的历史消息明细，前端拿到后按与实时流一致的组件渲染，
     * 其中toolCalls字段保证"过程展示"在历史回放时同样可见。
     */
    @GetMapping("/conversations/{id}/messages")
    public List<ChatMessageVO> listMessages(@PathVariable Long id) {
        Long userId = UserContext.getUserId();
        chatHistoryService.checkOwnership(userId, id); // 校验会话归属，防止越权
        return chatHistoryService.listMessages(id);
    }
}
```

```java
/**
 * 前端历史消息展示VO，与实时SSE事件的data结构尽量保持一致，
 * 便于前端复用同一套渲染组件处理"实时"和"回放"两种场景。
 */
@Data
public class ChatMessageVO {
    private Long id;
    private String role;              // user / assistant
    private String content;           // 文本内容
    private List<ToolTraceVO> toolCalls; // 工具调用轨迹，无则为空数组
    private LocalDateTime createTime;
}

@Data
public class ToolTraceVO {
    private String toolName;
    private String arguments;
    private String result;
}
```

### 6.8 前端实现：技术选型与流式解析说明

> 说明：因为需要 POST body 传参，浏览器原生 `EventSource` 不支持自定义 method/body，因此推荐使用 `fetch` + `ReadableStream` 手动解析 SSE，而非 `EventSource`。

前端采用 **Vue 3 + TypeScript + Element Plus**，把"SSE流式解析逻辑"和"界面展示"拆成两层：

- **`useChatStream` 组合式函数（Composable）**：只负责发请求、解析SSE、维护消息列表这份响应式数据，不关心具体UI长什么样，方便复用/单测；
- **`ChatView.vue` 组件**：只负责把 `useChatStream` 暴露出来的响应式数据渲染成好看的界面（渐变气泡、工具调用过程卡片、打字机光标、左侧历史会话栏）。

### 6.9 useChatStream：流式对话核心逻辑（可复用）

```typescript
// composables/useChatStream.ts
import { reactive, ref } from 'vue'

/** 单条聊天消息的前端展示模型 */
export interface ChatMessage {
  id: string
  role: 'user' | 'assistant'
  content: string
  toolCalls: ToolCallTrace[]
  streaming: boolean // 是否仍在流式输出中，用于展示打字机光标
}

/** 单次工具调用的展示模型，status对应tool_call/tool_result两个事件的先后状态 */
export interface ToolCallTrace {
  toolName: string
  arguments?: string
  result?: string
  status: 'calling' | 'done'
}

/** 后端统一SSE事件结构，与开发文档4.5节EventData协议一致 */
interface ChatEventData {
  type: string
  sessionId: string
  data: any
  timestamp: number
}

/**
 * 封装SSE流式对话的核心逻辑：发请求、逐行解析data:事件、
 * 按type更新响应式消息列表。组件只需绑定messages即可，无需关心解析细节。
 */
export function useChatStream() {
  const messages = reactive<ChatMessage[]>([])
  const conversationId = ref<number | null>(null)
  const sending = ref(false)

  /** "新会话"：仅重置本地状态，不请求后端（懒创建，见开发文档4.7） */
  function startNewConversation() {
    conversationId.value = null
    messages.splice(0, messages.length)
  }

  /** 加载指定会话的历史消息，用于点击左侧历史列表时"回放" */
  async function loadConversation(id: number) {
    const res = await fetch(`/api/chat/conversations/${id}/messages`, { credentials: 'include' })
    const list = await res.json()
    conversationId.value = id
    messages.splice(0, messages.length, ...list.map((m: any) => ({
      id: String(m.id),
      role: m.role,
      content: m.content,
      // 历史消息的工具调用轨迹一律视为已完成状态
      toolCalls: (m.toolCalls || []).map((t: any) => ({ ...t, status: 'done' as const })),
      streaming: false,
    })))
  }

  /**
   * 发送一条消息并处理SSE流式响应。
   * onConversationCreated/onTitleUpdated为可选回调，供外部组件更新侧边栏列表。
   */
  async function sendMessage(
    text: string,
    onConversationCreated?: (id: number) => void,
    onTitleUpdated?: (id: number, title: string) => void,
  ) {
    if (!text.trim() || sending.value) return
    sending.value = true

    // 用户消息立即展示，无需等待后端响应
    messages.push({ id: crypto.randomUUID(), role: 'user', content: text, toolCalls: [], streaming: false })

    let assistantMsg: ChatMessage | null = null

    const handleEvent = (event: ChatEventData) => {
      switch (event.type) {
        case 'message_start':
          // 创建空的AI气泡占位，后续token事件持续往content里追加文本
          assistantMsg = { id: event.data.messageId, role: 'assistant', content: '', toolCalls: [], streaming: true }
          messages.push(assistantMsg)
          break
        case 'token':
          if (assistantMsg) assistantMsg.content += event.data.content
          break
        case 'tool_call':
          // 来自beforeToolExecution回调（见文档4.4），工具即将执行，先展示"calling"状态
          assistantMsg?.toolCalls.push({ toolName: event.data.toolName, arguments: event.data.arguments, status: 'calling' })
          break
        case 'tool_result': {
          // 来自onToolExecuted回调，找到对应的calling记录，更新为done并补上结果
          const trace = assistantMsg?.toolCalls.find(t => t.toolName === event.data.toolName && t.status === 'calling')
          if (trace) { trace.status = 'done'; trace.result = event.data.result }
          break
        }
        case 'message_end':
          if (assistantMsg) assistantMsg.streaming = false
          break
        case 'conversation_created':
          // 懒创建：后端刚建库完成，回填本地conversationId，通知外部更新侧边栏
          conversationId.value = event.data.conversationId
          onConversationCreated?.(event.data.conversationId)
          break
        case 'conversation_title_updated':
          onTitleUpdated?.(event.data.conversationId, event.data.title)
          break
        case 'error':
          if (assistantMsg) assistantMsg.content += `\n\n⚠️ ${event.data.message}`
          break
      }
    }

    try {
      const response = await fetch('/api/chat/stream', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        credentials: 'include', // 携带Cookie，保证游客guest_id / 登录态生效
        body: JSON.stringify({ message: text, conversationId: conversationId.value }),
      })
      if (!response.body) throw new Error('浏览器不支持流式响应')

      const reader = response.body.getReader()
      const decoder = new TextDecoder('utf-8')
      let buffer = ''

      while (true) {
        const { value, done } = await reader.read()
        if (done) break
        buffer += decoder.decode(value, { stream: true })

        // SSE以\n\n分隔每条事件，最后一段可能不完整，留到下次拼接
        const parts = buffer.split('\n\n')
        buffer = parts.pop() ?? ''

        for (const part of parts) {
          const line = part.replace(/^data:\s*/, '')
          if (!line) continue
          handleEvent(JSON.parse(line))
        }
      }
    } finally {
      sending.value = false
      if (assistantMsg) (assistantMsg as ChatMessage).streaming = false
    }
  }

  return { messages, conversationId, sending, startNewConversation, loadConversation, sendMessage }
}
```

### 6.10 ChatView.vue：聊天主界面（双栏布局 + 渐变气泡 + 工具调用过程卡片）

```vue
<template>
  <div class="chat-layout">
    <!-- 左侧栏：历史会话列表（仅登录用户接口有数据，游客态直接为空数组即可） -->
    <aside class="sidebar">
      <el-button class="new-chat-btn" type="primary" :icon="Plus" @click="chat.startNewConversation">
        新会话
      </el-button>
      <el-scrollbar class="conversation-list">
        <div
          v-for="conv in conversations"
          :key="conv.id"
          class="conversation-item"
          :class="{ active: conv.id === chat.conversationId.value }"
          @click="chat.loadConversation(conv.id)"
        >
          <el-icon><ChatDotRound /></el-icon>
          <span class="conv-title">{{ conv.title }}</span>
        </div>
      </el-scrollbar>
    </aside>

    <!-- 右侧：主对话区 -->
    <main class="chat-main">
      <el-scrollbar ref="scrollbarRef" class="message-list">
        <div v-for="msg in chat.messages" :key="msg.id" class="message-row" :class="msg.role">
          <el-avatar :size="36" :class="['avatar', msg.role]">
            <el-icon v-if="msg.role === 'assistant'"><MagicStick /></el-icon>
            <el-icon v-else><User /></el-icon>
          </el-avatar>

          <div class="bubble-wrapper">
            <!-- 工具调用过程卡片：calling(黄底+旋转图标) → done(绿底+对勾)，一眼看出调用状态 -->
            <div v-for="(tool, idx) in msg.toolCalls" :key="idx" class="tool-card" :class="tool.status">
              <el-icon class="tool-icon">
                <Loading v-if="tool.status === 'calling'" />
                <CircleCheck v-else />
              </el-icon>
              <div class="tool-info">
                <div class="tool-name">{{ tool.status === 'calling' ? '正在调用' : '已完成' }} · {{ tool.toolName }}</div>
                <div class="tool-args">入参：{{ tool.arguments }}</div>
                <div v-if="tool.result" class="tool-result">结果：{{ tool.result }}</div>
              </div>
            </div>

            <!-- 文本气泡：assistant回复走markdown渲染（支持代码块/列表），user纯文本展示 -->
            <div class="bubble" :class="msg.role">
              <div v-if="msg.role === 'assistant'" v-html="renderMarkdown(msg.content)" />
              <span v-else>{{ msg.content }}</span>
              <span v-if="msg.streaming" class="typing-cursor">▍</span>
            </div>
          </div>
        </div>
      </el-scrollbar>

      <!-- 输入区 -->
      <div class="input-area">
        <el-input
          v-model="inputText"
          type="textarea"
          :rows="2"
          placeholder="输入消息，Enter发送，Shift+Enter换行"
          @keydown.enter.exact.prevent="handleSend"
        />
        <el-button type="primary" :icon="Promotion" :loading="chat.sending.value" circle @click="handleSend" />
      </div>
    </main>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, nextTick } from 'vue'
import { ElScrollbar } from 'element-plus'
import { Plus, ChatDotRound, MagicStick, User, Loading, CircleCheck, Promotion } from '@element-plus/icons-vue'
import MarkdownIt from 'markdown-it'
import { useChatStream } from '../composables/useChatStream'

// breaks:true 让AI回复中的换行直接生效，更符合聊天场景的阅读习惯
const md = new MarkdownIt({ breaks: true })
function renderMarkdown(text: string) {
  return md.render(text || '')
}

const chat = useChatStream()
const inputText = ref('')
const scrollbarRef = ref<InstanceType<typeof ElScrollbar>>()
const conversations = reactive<{ id: number; title: string }[]>([])

// 页面加载时拉取历史会话列表；游客态该接口通常返回401或空列表，前端无需特殊处理
async function loadConversations() {
  const res = await fetch('/api/chat/conversations', { credentials: 'include' })
  if (res.ok) conversations.splice(0, conversations.length, ...(await res.json()))
}
loadConversations()

async function handleSend() {
  const text = inputText.value
  inputText.value = ''
  await chat.sendMessage(
    text,
    (newId) => conversations.unshift({ id: newId, title: '新会话' }),               // conversation_created
    (id, title) => { const c = conversations.find(c => c.id === id); if (c) c.title = title }, // conversation_title_updated
  )
  nextTick(() => scrollbarRef.value?.setScrollTop(999999)) // 自动滚动到底部
}
</script>

<style scoped>
/* 整体双栏布局：深色侧边栏 + 浅色对话区，参考主流AI对话产品的经典结构 */
.chat-layout { display: flex; height: 100vh; background: #f7f7fb; }

.sidebar { width: 260px; background: #1f2029; color: #fff; display: flex; flex-direction: column; padding: 16px 12px; }
.new-chat-btn { width: 100%; margin-bottom: 12px; }
.conversation-item {
  display: flex; align-items: center; gap: 8px; padding: 10px 12px; border-radius: 8px;
  cursor: pointer; color: #c7c7d1; font-size: 14px; transition: background .2s;
}
.conversation-item:hover { background: #2a2b36; }
.conversation-item.active { background: #363749; color: #fff; }
.conv-title { overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }

.chat-main { flex: 1; display: flex; flex-direction: column; }
.message-list { flex: 1; padding: 24px 15%; }

.message-row { display: flex; gap: 12px; margin-bottom: 20px; }
.message-row.user { flex-direction: row-reverse; }
.avatar.assistant { background: linear-gradient(135deg, #667eea, #764ba2); }
.avatar.user { background: #dcdfe6; }

.bubble-wrapper { max-width: 70%; }
.message-row.user .bubble-wrapper { display: flex; flex-direction: column; align-items: flex-end; }

/* 气泡：用户消息用渐变实心气泡，AI回复用白底卡片，两者都保留圆角+一角"尖角"暗示对话方向 */
.bubble { padding: 12px 16px; border-radius: 16px; line-height: 1.6; font-size: 14px; word-break: break-word; }
.bubble.user { background: linear-gradient(135deg, #667eea, #764ba2); color: #fff; border-bottom-right-radius: 4px; }
.bubble.assistant { background: #fff; color: #303133; border: 1px solid #ebeef5; border-bottom-left-radius: 4px; box-shadow: 0 1px 2px rgba(0,0,0,.04); }
.bubble.assistant :deep(pre) { background: #282c34; color: #eee; padding: 12px; border-radius: 8px; overflow-x: auto; }
.bubble.assistant :deep(code) { font-family: 'Fira Code', monospace; }

/* 打字机光标：流式输出未结束时闪烁，提示用户"还在生成中" */
.typing-cursor { display: inline-block; margin-left: 2px; animation: blink 1s step-start infinite; color: #667eea; }
@keyframes blink { 50% { opacity: 0; } }

/* 工具调用过程卡片：calling用浅黄底+旋转图标，done用浅绿底+对勾，颜色区分状态一目了然 */
.tool-card { display: flex; gap: 10px; align-items: flex-start; padding: 10px 12px; border-radius: 10px; margin-bottom: 8px; font-size: 13px; border: 1px solid transparent; }
.tool-card.calling { background: #fdf6ec; border-color: #f5dab1; }
.tool-card.done { background: #f0f9eb; border-color: #c2e7b0; }
.tool-icon { margin-top: 2px; }
.tool-card.calling .tool-icon { animation: spin 1s linear infinite; color: #e6a23c; }
.tool-card.done .tool-icon { color: #67c23a; }
@keyframes spin { from { transform: rotate(0); } to { transform: rotate(360deg); } }
.tool-name { font-weight: 600; }
.tool-args, .tool-result { color: #666; margin-top: 2px; }

.input-area { display: flex; gap: 10px; align-items: flex-end; padding: 16px 15%; background: #fff; border-top: 1px solid #ebeef5; }
</style>
```

### 6.11 会话停止：后端实现（方案A取消标记 + 方案B官方cancel双保险）

```java
/**
 * 全局注册表：维护"正在进行中的流式请求"，key为messageId。
 * /stop接口通过messageId查到对应的取消标记，把它置为true；
 * onPartialResponse回调里每次都会检查这个标记，一旦发现被取消就立即收尾。
 * 这是4.9节"方案A"的核心，与LangChain4j版本无关，任何版本都能用。
 */
@Component
public class ChatStreamRegistry {
    private final Map<String, AtomicBoolean> cancelFlags = new ConcurrentHashMap<>();

    public AtomicBoolean register(String messageId) {
        AtomicBoolean flag = new AtomicBoolean(false);
        cancelFlags.put(messageId, flag);
        return flag;
    }

    /** /stop接口调用：仅置位标记，真正的收尾逻辑仍在原有回调线程里完成，避免竞态 */
    public void cancel(String messageId) {
        AtomicBoolean flag = cancelFlags.get(messageId);
        if (flag != null) flag.set(true);
    }

    /** 请求结束（正常/取消/异常）后必须清理，避免Map无限增长导致内存泄漏 */
    public void remove(String messageId) {
        cancelFlags.remove(messageId);
    }
}
```

```java
/** /stop请求体：只需要messageId定位到具体是哪一轮正在进行的流式请求 */
@Data
public class StopRequest {
    private String messageId;
}
```

```java
/**
 * Controller里与"终止生成"相关的改动（在6.6节原有代码基础上新增，其余部分不变）。
 * 核心思路：方案A（取消标记）作为兜底、任何版本都生效；方案B（官方cancel）
 * 只在LangChain4j >= 1.8.0时才使用onPartialResponseWithContext重载，
 * 两者同时生效，互不冲突——即使方案B因某些provider模块未适配而没有真正掐断连接，
 * 方案A依然能保证"停止转发给前端"这一步100%生效。
 */
@PostMapping(value = "/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
public SseEmitter stream(@RequestBody ChatStreamRequest request) {
    SseEmitter emitter = new SseEmitter(0L);
    SessionIdentityContext identity = SessionIdentityHolder.get();
    boolean isFirstRound = identity.loggedIn() && request.getConversationId() == null;
    String memoryId = resolveMemoryId(identity, request);

    String messageId = UUID.randomUUID().toString();
    AtomicBoolean cancelled = chatStreamRegistry.register(messageId); // 注册取消标记（方案A）

    sendEvent(emitter, ChatEventData.builder().type("message_start")
            .sessionId(memoryId).data(Map.of("messageId", messageId)).build());

    StringBuilder fullContent = new StringBuilder();
    List<Map<String, Object>> toolTrace = new ArrayList<>();

    TokenStream tokenStream = chatAssistant.chat(memoryId, request.getMessage());

    tokenStream
        // 使用带Context的重载（要求LangChain4j >= 1.8.0）：
        // 既能拿到文本片段，又能在需要时调用streamingHandle().cancel()触发方案B
        .onPartialResponseWithContext((partialText, context) -> {
            if (cancelled.get()) {
                // 方案A：无论方案B是否生效，只要标记被置位就立刻停止转发+收尾，
                // 保证用户体感的"立即停止"100%不依赖具体LangChain4j版本/provider支持情况
                context.streamingHandle().cancel(); // 方案B：顺手尝试真正掐断连接（若provider支持）
                finalizeMessage(emitter, memoryId, messageId, fullContent, toolTrace,
                        identity, request, isFirstRound, true); // true=被截断
                chatStreamRegistry.remove(messageId);
                return;
            }
            fullContent.append(partialText);
            sendEvent(emitter, ChatEventData.builder().type("token")
                    .sessionId(memoryId).data(Map.of("content", partialText)).build());
        })
        .beforeToolExecution(beforeToolExecution -> {
            sendEvent(emitter, ChatEventData.builder().type("tool_call")
                    .sessionId(memoryId).data(Map.of(
                            "toolName", beforeToolExecution.request().name(),
                            "arguments", beforeToolExecution.request().arguments())).build());
        })
        .onToolExecuted(toolExecution -> {
            sendEvent(emitter, ChatEventData.builder().type("tool_result")
                    .sessionId(memoryId).data(Map.of(
                            "toolName", toolExecution.request().name(),
                            "result", toolExecution.result())).build());
            toolTrace.add(Map.of("toolName", toolExecution.request().name(),
                    "arguments", toolExecution.request().arguments(), "result", toolExecution.result()));
        })
        .onCompleteResponse(chatResponse -> {
            // 正常走完全程（没有被中途终止）时才会走到这里
            finalizeMessage(emitter, memoryId, messageId, fullContent, toolTrace,
                    identity, request, isFirstRound, false); // false=正常结束，非截断
            chatStreamRegistry.remove(messageId);
        })
        .onError(throwable -> {
            chatStreamRegistry.remove(messageId);
            sendEvent(emitter, ChatEventData.builder().type("error")
                    .sessionId(memoryId).data(Map.of("message", throwable.getMessage())).build());
            emitter.completeWithError(throwable);
        })
        .start();

    return emitter;
}

/**
 * /stop接口：仅负责置位取消标记。
 * 真正的"停止转发+写记忆+写历史"收尾逻辑，会在原有的onPartialResponseWithContext
 * 回调线程里被自然触发（下一次token到达时检测到标记已置位），避免多线程竞态写同一份数据。
 */
@PostMapping("/stop")
public void stop(@RequestBody StopRequest request) {
    chatStreamRegistry.cancel(request.getMessageId());
}

/**
 * 统一收尾方法：无论是正常走完（onCompleteResponse）还是被用户中途叫停，
 * 都调用这一个方法完成"推送结束事件 + 写记忆 + 写历史"，只是truncated参数不同，
 * 保证两种路径的持久化逻辑完全一致，不会因为分支不同而漏存数据。
 */
private void finalizeMessage(SseEmitter emitter, String memoryId, String messageId,
                              StringBuilder fullContent, List<Map<String,Object>> toolTrace,
                              SessionIdentityContext identity, ChatStreamRequest request,
                              boolean isFirstRound, boolean truncated) {
    sendEvent(emitter, ChatEventData.builder()
            .type("message_end")
            .sessionId(memoryId)
            .data(Map.of("messageId", messageId, "fullContent", fullContent.toString(), "truncated", truncated))
            .build());
    emitter.complete();

    if (identity.loggedIn()) {
        if (isFirstRound && !truncated) {
            // 被中途打断的第一轮通常内容太短，不适合据此生成标题，此处按业务需要决定是否仍生成
            String title = titleGenerationService.generateWithTimeout(request.getMessage(), fullContent.toString());
            titleGenerationService.updateConversationTitle(request.getConversationId(), title);
            sendEvent(emitter, ChatEventData.builder().type("conversation_title_updated")
                    .sessionId(memoryId).data(Map.of("conversationId", request.getConversationId(), "title", title)).build());
        }
        // 注意：若触发了streamingHandle().cancel()，onCompleteResponse不会再执行，
        // ChatMemoryStore也就不会自动写入这段被截断的回复，这里手动补写进ChatMemory，
        // 否则下一轮对话模型会"失忆"，感知不到自己刚才说了半句话
        chatHistoryService.saveRoundAsync(request.getConversationId(), request.getMessage(),
                fullContent.toString(), toolTrace, truncated);
    }
}
```

### 6.12 会话停止：前端实现（发送/终止按钮切换）

```typescript
// composables/useChatStream.ts 在原有基础上新增
const abortController = ref<AbortController | null>(null)
const currentMessageId = ref<string | null>(null)

// 发送时把messageId记录下来，供停止按钮使用；同时把fetch绑定到abortController.signal
async function sendMessage(text: string, ...) {
  ...
  abortController.value = new AbortController()
  const response = await fetch('/api/chat/stream', {
    method: 'POST',
    signal: abortController.value.signal,
    ...
  })
  // handleEvent的message_start分支里记得写：currentMessageId.value = event.data.messageId
  ...
}

/**
 * 点击"终止"按钮：两件事都要做，缺一不可。
 * 1. abort()立刻断开前端对SSE流的读取，界面瞬间停止追加文字（用户体感最快，不依赖后端响应速度）；
 * 2. 调用/stop接口，让后端置位取消标记，真正停止生成（见6.11 ChatStreamRegistry），
 *    避免只是前端不显示了、后端还在傻乎乎地继续生成并消耗成本。
 */
async function stopGenerating() {
  abortController.value?.abort()
  if (currentMessageId.value) {
    await fetch('/api/chat/stop', {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      credentials: 'include',
      body: JSON.stringify({ messageId: currentMessageId.value }),
      keepalive: true, // 即使用户马上关闭页面，也尽量把这个请求发出去
    })
  }
  sending.value = false
}
```

```vue
<!-- ChatView.vue：按钮根据sending状态在"发送"与"终止"之间切换，不需要维护两套DOM结构 -->
<el-button
  type="primary"
  :icon="chat.sending.value ? CircleClose : Promotion"
  circle
  @click="chat.sending.value ? chat.stopGenerating() : handleSend()"
/>
```

---

## 7. 关键流程时序说明

**登录用户 · 点击"新会话"（不涉及后端）：**

1. 前端仅重置本地状态：`currentConversationId = null`，清空消息区 UI；**不请求后端**，不产生任何空会话数据。

**登录用户 · 发送新会话的第一条消息（懒创建 + 智能标题）：**

1. 前端携带 `conversationId: null` POST 到 `/api/chat/stream`；
2. Controller 识别到 `conversationId` 为空，判定为"新会话首轮"（`isFirstRound = true`），在 `resolveMemoryId` 中真正 `INSERT` 一条 `chat_conversation` 记录，得到新 `conversationId`，并立即通过 `conversation_created` 事件推送给前端，前端据此更新本地状态并把新会话插入左侧列表；
3. `memoryId = "user_conv:" + conversationId`，`ChatMemoryProvider` 加载/创建对应记忆窗口（首轮为空上下文）；
4. LangChain4j 调用大模型流式接口，期间可能触发 Function Calling，`token`/`tool_call`/`tool_result` 事件依次通过 SSE 推送；
5. 回复完全结束（`onCompleteResponse`）：先推送 `message_end`；因为 `isFirstRound` 为真，同步调用 `TitleGenerationService` 生成智能标题（带1.5秒超时兜底），写库后推送 `conversation_title_updated` 事件，前端收到后更新左侧列表标题；
6. `ChatMemoryStore.updateMessages` 自动把最新上下文写回 `chat_memory` 表（LangChain4j内部自动完成）；业务层异步把这轮"用户消息+AI回复+工具轨迹"写入 `chat_message` 表，供后续历史回显。

**登录用户 · 在已有会话中继续对话：**

1. 前端携带已有的 `currentConversationId` POST 到 `/api/chat/stream`；
2. `isFirstRound = false`，不再触发建库和标题生成，其余流程（记忆加载、流式推送、落库）与首轮一致。

**游客发起对话：**

1. 首次请求无 `guest_id` Cookie，拦截器生成并写回；
2. `memoryId = "guest:" + guestId`，记忆走 Redis（带TTL），不落库到 `chat_message`；
3. 其余流程与登录用户一致，只是不产生可回溯的历史会话列表。

**用户登录后（可选增强）：** 可将游客期间的 Redis 记忆一次性迁移合并进新建的 `chat_conversation`，实现"游客对话无缝转正"，此处不展开，思路是读取Redis中的消息列表、转存入DB的`chat_memory`与`chat_message`表，并清理Redis key。

---

## 8. 部署与配置注意事项

1. **Nginx反向代理需关闭SSE缓冲**：`proxy_buffering off;` 且不要对该路径做 gzip，否则前端收不到实时流。
2. **超时时间**：`SseEmitter(0L)` 表示不超时，但Nginx/网关层默认有连接超时（如60s），需要针对流式接口单独调大 `proxy_read_timeout`。
3. **多实例部署**：登录用户记忆走DB、游客走Redis，天然支持水平扩展；若SSE长连接绑定在具体实例上，需确保负载均衡对同一用户请求的粘性（或接受重连后从DB/Redis恢复上下文，无状态化）。
4. **工具调用安全**：`@Tool` 方法直接暴露给大模型自主调用，务必做好参数校验和越权检查（如禁止大模型传入的city/id绕过权限查询他人数据）。
5. **上下文窗口控制**：`MessageWindowChatMemory.maxMessages` 需结合模型的最大上下文长度和成本综合设定，必要时可换成基于Token计数的裁剪策略（`TokenWindowChatMemory`）。
6. **异常兜底**：`onError` 中除了给前端推送 `error` 事件，也要在服务端记录日志，避免 SSE 连接因未处理异常一直挂起。
7. **LangChain4j 版本核对**：升级/初始化项目时务必检查 `langchain4j` 核心包版本——`beforeToolExecution` 要求 ≥ **1.2.0**，`onPartialResponseWithContext` + `StreamingHandle.cancel()`（会话终止的方案B，见4.9）要求 ≥ **1.8.0** 且仍为实验性API；版本不够会直接编译报错（对应接口方法不存在），需按 4.4 / 4.9 节的降级方案处理，且升级前建议针对"终止生成"功能做一次实际验证（包括查看模型提供商账单，确认断连后是否真的停止了计费）。
