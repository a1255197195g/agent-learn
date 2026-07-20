# MCP/A2A 协议面试题集（100题）

> 适用方向：AI Agent 开发工程师、协议标准工程师、平台架构师
> 难度梯度：入门（30题）→ 进阶（40题）→ 精通/原理（20题）→ 企业级开发（10题）
> 数据来源：综合 2025-2026 年互联网最新面试资料整理

---

## 一、入门篇（30题）

### 基础认知

**Q1：什么是 MCP？它的全称和核心定位是什么？**

MCP = **Model Context Protocol**（模型上下文协议），由 Anthropic 于 2024 年 11 月推出。核心定位是**标准化 AI 模型与外部工具、数据源的连接方式**，类似于 AI 领域的"USB 接口"——让不同的 AI 应用可以连接各种外部工具和数据源，而无需为每个工具单独开发适配器。

---

**Q2：MCP 解决了什么问题？**

**解决的核心问题**：工具接入的碎片化

以前每个 AI 应用接入 GitHub、Google Drive、本地数据库，都要针对不同模型写一套集成的代码。MCP 让数据源只需实现一次接口，就能被任何支持 MCP 的模型调用。

---

**Q3：MCP 的架构是什么样的？**

```
┌─────────────┐           JSON-RPC            ┌─────────────┐
│  MCP Client │  ←──────────────────────────→  │ MCP Server  │
│  (Agent/IDE)│         stdio/HTTP            │ (工具封装)  │
└─────────────┘                               └─────────────┘
```

- **MCP Client**：运行在 AI 应用端（Agent/IDE）
- **MCP Server**：运行在工具/数据源端（文件系统、数据库等）
- **通信协议**：JSON-RPC over stdio（本地）或 HTTP（远程）

---

**Q4：MCP 的三大核心原语是什么？**

| 原语 | 作用 | 示例 |
|------|------|------|
| **Tools** | 可执行的操作 | 搜索、查询、执行命令 |
| **Resources** | 只读数据 | 文件内容、数据库记录 |
| **Prompts** | 预定义的提示模板 | 代码审查、数据分析模板 |

---

**Q5：什么是 MCP Server？它负责什么？**

MCP Server 是工具/数据源的封装层：
1. **暴露能力**：将本地工具、数据源封装为 MCP 工具
2. **处理请求**：接收 MCP Client 的请求并执行
3. **返回结果**：将执行结果返回给 Client

示例：一个 GitHub MCP Server 暴露 `list_repos`、`create_issue` 等工具。

---

**Q6：什么是 MCP Client？它负责什么？**

MCP Client 运行在 AI 应用端：
1. **连接 Server**：与 MCP Server 建立连接
2. **发现工具**：从 Server 获取可用工具列表
3. **调用工具**：将工具调用请求发送给 Server
4. **结果处理**：接收并处理 Server 返回的结果

---

**Q7：MCP 与 Function Calling 的区别是什么？**

| 维度 | MCP | Function Calling |
|------|-----|----------------|
| 解决的问题 | 工具如何被发现和注册 | 模型如何调用工具 |
| 层级 | 协议通信层 | 模型推理层 |
| 角色 | Server 暴露工具 | Client 调用工具 |
| 关系 | MCP 建立在 Function Calling 之上 | 工具调用的实现机制 |

MCP Server 暴露工具 → Client 将工具 Schema 转为 Function Calling 格式 → 模型通过 Function Calling 调用。

---

**Q8：什么是 A2A？它的全称和核心定位是什么？**

A2A = **Agent-to-Agent Protocol**（智能体间通信协议），由 Google 于 2025 年 4 月推出。核心定位是**标准化独立 AI Agent 之间的通信方式**，类似于 AI Agent 领域的"HTTP 协议"——让不同厂商、不同组织的 Agent 能够相互发现、协作和完成任务委派。

---

**Q9：A2A 解决了什么问题？**

**解决的核心问题**：Agent 孤岛问题

现在的 Agent 大多是"孤岛"——旅游 Agent 想找财务 Agent 报销，它们之间没有统一的语言。A2A 提供了：
- **发现机制**：Agent 通过 Agent Card 相互发现
- **通信规范**：标准化的任务委派和结果交换
- **状态追踪**：显式的任务生命周期管理

---

**Q10：A2A 的核心概念是什么？**

| 概念 | 说明 |
|------|------|
| **Agent Card** | Agent 的元数据声明（JSON），描述能力、端点 |
| **Task** | 带状态追踪的结构化任务请求 |
| **Skill** | Agent 暴露的能力单元 |
| **Message** | 任务相关的消息传递 |

---

**Q11：什么是 Agent Card？它的格式是什么？**

Agent Card 是 Agent 的能力声明（位于 `/.well-known/agent.json`）：

```json
{
  "name": "code-review-agent",
  "description": "代码审查专家，擅长安全漏洞检测",
  "version": "1.0",
  "capabilities": {
    "skills": ["security-review", "performance-review"],
    "streaming": true
  },
  "security": {
    "schemes": ["oauth2"],
    "scopes": ["read:code", "write:comment"]
  },
  "endpoint": "https://api.example.com/agents/code-review"
}
```

---

**Q12：MCP 与 A2A 的关系是什么？**

**互补关系，各司其职**：

| 协议 | 连接 | 类比 |
|------|------|------|
| MCP | Agent ↔ 工具/数据 | AI 的 USB-C |
| A2A | Agent ↔ Agent | AI 的 HTTP |

两者共同构成 AI Agent 技术栈的两层：
```
┌──────────────────────────────────────┐
│  A2A（Agent 协作层）                  │  Agent ↔ Agent
├──────────────────────────────────────┤
│  MCP（Agent 工具层）                  │  Agent ↔ 工具/数据
└──────────────────────────────────────┘
```

---

**Q13：MCP 的发现机制是什么？**

1. MCP Client 连接 MCP Server 时
2. Server 自动暴露可用的 Tools、Resources、Prompts
3. Client 获取完整的工具列表和 Schema
4. Client 将工具注册到 Agent 的工具集中

---

**Q14：A2A 的发现机制是什么？**

1. Agent 发布自己的 Agent Card 到 `/.well-known/agent.json`
2. 其他 Agent 通过 URL 发现并读取 Agent Card
3. 根据 Agent Card 的 capabilities 判断是否协作
4. 通过 A2A 协议进行通信

---

**Q15：MCP 的传输协议是什么？**

JSON-RPC over 两种传输：
1. **stdio**：本地通信，AI 应用直接调用本地 MCP Server
2. **HTTP + SSE**：远程通信，Server 通过 Server-Sent Events 返回结果

---

**Q16：MCP 的消息格式是什么？**

基于 JSON-RPC 2.0：

```json
// 请求
{
  "jsonrpc": "2.0",
  "method": "tools/call",
  "params": {
    "name": "search",
    "arguments": {"query": "..."}
  },
  "id": 1
}

// 响应
{
  "jsonrpc": "2.0",
  "result": {"content": "..."},
  "id": 1
}
```

---

**Q17：MCP Server 如何实现？**

使用官方 SDK：

```python
# TypeScript
from mcp.server import Server
from mcp.types import Tool

server = Server("my-server")

@server.list_tools()
async def list_tools():
    return [
        Tool(
            name="search",
            description="搜索文档",
            inputSchema={...}
        )
    ]

@server.call_tool()
async def call_tool(name, arguments):
    # 执行工具逻辑
    return {"content": result}
```

---

**Q18：MCP 的 Tool Schema 是什么格式？**

```json
{
  "name": "search_database",
  "description": "在数据库中搜索记录",
  "inputSchema": {
    "type": "object",
    "properties": {
      "query": {
        "type": "string",
        "description": "SQL WHERE 子句"
      },
      "table": {
        "type": "string",
        "enum": ["users", "orders"]
      }
    },
    "required": ["query"]
  }
}
```

---

**Q19：MCP 的 Resources 是什么？如何使用？**

Resources 是 MCP Server 暴露的只读数据：

```python
@server.list_resources()
async def list_resources():
    return [
        Resource(
            uri="file://config.json",
            name="配置文件",
            mimeType="application/json"
        )
    ]
```

Agent 可以读取 Resources 作为上下文。

---

**Q20：A2A 的 Task 生命周期是什么？**

```
SUBMITTED → WORKING → (COMPLETED | FAILED | CANCELED)
                ↓
           INPUT_REQUIRED  → (等待外部输入后继续)
```

Task 包含完整的状态流转历史，可追踪。

---

**Q21：MCP Server 的认证机制是什么？**

MCP 支持 OAuth 2.1 认证：
1. Client 向 Authorization Server 请求 Token
2. Client 使用 Token 访问 MCP Server
3. Server 验证 Token 并检查 Scope 权限

---

**Q22：A2A 的 Skill 与 MCP 的 Tool 有什么区别？**

| 维度 | A2A Skill | MCP Tool |
|------|-----------|----------|
| 粒度 | 粗粒度（能力包）| 细粒度（单个操作）|
| 用途 | 任务委派 | 能力调用 |
| 交互 | 任务级别 | 操作级别 |
| 协议 | A2A | MCP |

一个 Skill 可能包含多个 Tool。

---

**Q23：MCP 的 SDK 有哪些？**

| 语言 | SDK | 下载量 |
|------|-----|-------|
| TypeScript | `@modelcontextprotocol/sdk` | 最多 |
| Python | `mcp` | 活跃 |
| Java | 社区实现 | 较少 |
| Go | 社区实现 | 活跃 |

---

**Q24：MCP Server 如何处理错误？**

```json
// 错误响应
{
  "jsonrpc": "2.0",
  "error": {
    "code": -32603,
    "message": "工具执行失败",
    "data": {"detail": "超时"}
  },
  "id": 1
}
```

Client 收到错误后可以重试或通知用户。

---

**Q25：A2A 的消息类型有哪些？**

| 类型 | 说明 |
|------|------|
| `task/submit` | 提交新任务 |
| `task/get` | 获取任务状态 |
| `task/sendEvent` | 发送任务事件 |
| `task/sendMessage` | 发送消息 |
| `tasks/subscribe` | 订阅任务更新 |

---

**Q26：MCP 的 SSE（Server-Sent Events）是什么？**

MCP Server 向 Client 推送通知的机制：

```
HTTP POST /mcp
Accept: text/event-stream

event: message
data: {"jsonrpc": "2.0", "method": "notifications/message", "params": {...}}
```

用于实时推送工具执行进度、日志等。

---

**Q27：A2A 的 streaming 是什么？**

A2A 支持流式任务执行：
1. Client 订阅任务更新
2. Server 通过 SSE 推送任务进度
3. Client 实时显示执行状态

---

**Q28：MCP 的规范演进历程是什么？**

| 时间 | 事件 |
|------|------|
| 2024年11月 | Anthropic 发布 MCP |
| 2025年3月 | OpenAI 支持 MCP |
| 2025年11月 | MCP 新增 Tasks 原语 + Streamable HTTP |
| 2025年12月 | MCP 捐赠给 Linux 基金会 |
| 2026年1月 | MCP Apps（SEP-1865）支持交互式 UI |

---

**Q29：A2A 的规范演进历程是什么？**

| 时间 | 事件 |
|------|------|
| 2025年4月 | Google 发布 A2A，50+ 合作伙伴 |
| 2025年7月 | A2A v0.3，支持 gRPC 和签名卡 |
| 2026年 | A2A v1.0 成为行业标准 |

---

**Q30：MCP 和 A2A 的治理机构是什么？**

| 协议 | 治理 | 基金会 |
|------|------|-------|
| MCP | Linux 基金会 | Agentic AI Foundation（AAIF）|
| A2A | Google + 合作伙伴 | Linux 基金会 |

两者都在 Linux 基金会下，有互操作的可能。

---

## 二、进阶篇（40题）

---

**Q31：如何在实际项目中同时使用 MCP 和 A2A？**

典型架构：
```
用户请求 → Agent（使用 A2A 委派子任务）
    ↓
子任务 → Specialist Agent（使用 MCP 调用工具）
```

例如：研究 Agent 通过 A2A 委派给代码审查 Agent，代码审查 Agent 通过 MCP 调用 GitHub 工具。

---

**Q32：MCP Server 如何实现流式输出？**

```python
async def call_tool(name, arguments):
    async for chunk in search_engine.stream_search(arguments["query"]):
        # 通过 SSE 推送每个 chunk
        yield {"content": chunk}
```

Client 接收流式响应并逐步展示。

---

**Q33：MCP Server 的安全最佳实践有哪些？**

1. **只读工具优先**：尽量提供只读工具
2. **参数校验**：严格校验输入参数
3. **权限控制**：按 OAuth Scope 限制权限
4. **超时控制**：每个工具设置超时
5. **日志审计**：记录所有调用

---

**Q34：如何设计一个 MCP Server 实现 GitHub 集成？**

```python
class GitHubMCPServer:
    @server.list_tools()
    def list_tools(self):
        return [
            Tool(name="list_repos", description="列出仓库", ...),
            Tool(name="create_issue", description="创建 Issue", ...),
            Tool(name="search_code", description="搜索代码", ...),
        ]

    @server.call_tool()
    async def call_tool(self, name, arguments):
        if name == "create_issue":
            return await self.github.create_issue(**arguments)
```

---

**Q35：A2A 中如何实现任务委派？**

```python
async def delegate_task(agent_card, task):
    # 通过 Agent Card 发现 Agent
    client = A2AClient(agent_card.endpoint)

    # 提交任务
    task_result = await client.submit_task(task)

    # 获取结果
    return await client.get_task_result(task_result.task_id)
```

---

**Q36：MCP 的 Tasks 原语是什么？**

2025年11月新增的异步任务支持：

```python
# 创建异步任务
task = await server.create_task({
    "name": "batch_search",
    "params": {"queries": [...]}
})

# 订阅进度
async for update in server.subscribe_task(task.id):
    print(update.progress)

# 获取结果
result = await server.get_task_result(task.id)
```

---

**Q37：如何实现 MCP Server 的高可用？**

1. **多实例部署**：多个 MCP Server 实例
2. **健康检查**：Client 定期检查 Server 状态
3. **故障转移**：Server 不可用时切换到备用
4. **状态外置**：任务状态存 Redis

---

**Q38：A2A 中 Agent 如何协商通信方式？**

1. **能力声明**：Agent Card 声明支持的通信方式
2. **协商过程**：Client 询问 Server 支持的方式
3. **选择最优**：选择双方都支持的最优方式

---

**Q39：MCP Server 的测试如何做？**

```python
async def test_mcp_server():
    # 启动测试 Server
    async with MCPTestServer(my_server) as server:
        # 连接 Client
        client = MCPClient(server.url)

        # 测试工具发现
        tools = await client.list_tools()
        assert len(tools) > 0

        # 测试工具调用
        result = await client.call_tool("search", {"query": "test"})
        assert result is not None
```

---

**Q40：如何实现 MCP Server 的访问控制？**

```python
@server.call_tool()
async def call_tool(name, arguments, context):
    # 获取调用者身份
    caller = context.identity

    # 检查权限
    if not has_permission(caller, name):
        raise PermissionError(f"无权调用 {name}")

    # 执行工具
    return await execute_tool(name, arguments)
```

---

**Q41：A2A 的 Skill 授权机制是什么？**

```json
{
  "name": "code-review",
  "scopes": ["read:repository", "write:comment"],
  "authorization": {
    "type": "oauth2",
    "flow": "client-credentials"
  }
}
```

Client 必须获得相应 Scope 的授权才能调用 Skill。

---

**Q42：MCP Server 的错误处理最佳实践是什么？**

1. **分类错误**：工具不存在 vs 执行失败 vs 权限不足
2. **友好消息**：返回用户可理解的错误描述
3. **错误码规范**：使用标准错误码
4. **重试建议**：错误消息中包含重试建议

---

**Q43：如何在 Cursor IDE 中使用 MCP Server？**

1. 安装 MCP Server：`npm install -g @anthropic/mcp-server`
2. 配置 Cursor：Settings → MCP → 添加 Server
3. 填写 Server URL 和认证信息
4. Cursor 自动发现并注册工具

---

**Q44：A2A 中如何实现任务的暂停和恢复？**

```python
# 暂停任务
await client.pause_task(task_id)

# 恢复任务
await client.resume_task(task_id, {"user_input": "..."})
```

任务状态持久化，支持长时间运行的任务。

---

**Q45：MCP Server 的性能优化有哪些？**

1. **连接池**：复用数据库/网络连接
2. **批量操作**：合并多个小操作为一个调用
3. **缓存**：缓存频繁访问的数据
4. **异步 I/O**：全异步化提升吞吐

---

**Q46：A2A 的消息签名是什么？**

v0.3 新增的签名机制：
1. Server 对 Agent Card 做数字签名
2. Client 验证签名确保 Card 未被篡改
3. 防止恶意 Agent 伪装身份

---

**Q47：如何实现 MCP Server 的监控？**

```python
@server.call_tool()
async def call_tool(name, arguments):
    start_time = time.time()
    try:
        result = await execute_tool(name, arguments)
        metrics.increment(f"mcp.{name}.success")
        return result
    except Exception as e:
        metrics.increment(f"mcp.{name}.error")
        raise
    finally:
        metrics.histogram(f"mcp.{name}.duration", time.time() - start_time)
```

---

**Q48：A2A 中如何处理超时？**

```python
try:
    result = await client.submit_task(task, timeout=30)
except TimeoutError:
    # 任务超时，可选择重试或转人工
    await client.cancel_task(task.id)
    return {"status": "timeout", "action": "retry"}
```

---

**Q49：MCP 的 stdio 传输与 HTTP 传输如何选择？**

| 场景 | 推荐传输 | 原因 |
|------|---------|------|
| 本地工具 | stdio | 低延迟、简单 |
| 远程服务 | HTTP + SSE | 支持流式、可穿越防火墙 |
| 高并发 | HTTP | stdio 受限于进程 |

---

**Q50：如何在 Kubernetes 部署 MCP Server？**

```yaml
apiVersion: apps/v1
kind: Deployment
metadata:
  name: mcp-server
spec:
  replicas: 3
  template:
    spec:
      containers:
      - name: mcp-server
        image: my-mcp-server:latest
        ports:
        - containerPort: 8080
        env:
        - name: AUTH_TOKEN
          valueFrom:
            secretKeyRef:
              name: mcp-secrets
              key: auth-token
```

---

**Q51：A2A 的任务优先级如何实现？**

```python
# 提交带优先级的任务
task = Task(
    payload={...},
    priority=TaskPriority.HIGH
)

# Server 按优先级调度
async for update in server.process_tasks():
    next_task = queue.pop_highest_priority()
    await process(next_task)
```

---

**Q52：MCP Server 如何实现增量更新？**

1. **轮询模式**：Client 定期轮询工具列表变化
2. **WebSocket**：建立长连接，Server 推送更新
3. **SSE**：通过 Server-Sent Events 推送

---

**Q53：A2A 的任务历史如何查询？**

```python
# 查询任务历史
history = await client.get_task_history(
    agent_id="code-reviewer",
    status=TaskStatus.COMPLETED,
    from_date="2026-07-01",
    to_date="2026-07-09"
)

for task in history.tasks:
    print(f"{task.id}: {task.result}")
```

---

**Q54：MCP Server 的日志规范是什么？**

| 字段 | 说明 |
|------|------|
| trace_id | 链路追踪 ID |
| server_name | Server 名称 |
| tool_name | 调用的工具 |
| params | 参数（脱敏）|
| duration | 执行时长 |
| result_size | 结果大小 |
| error | 错误信息 |

---

**Q55：如何实现 MCP Server 的版本管理？**

```python
@server.list_tools()
async def list_tools():
    return [
        Tool(
            name="search",
            version="1.0",  # 工具版本
            description="...",
            inputSchema={...}
        )
    ]
```

Client 可根据版本决定是否使用。

---

**Q56：A2A 的任务取消如何实现？**

```python
# Client 取消任务
await client.cancel_task(task_id)

# Server 处理取消
@server.on_task_cancel()
async def handle_cancel(task_id):
    task = await get_task(task_id)
    if task.can_cancel():
        await task.cancel()
        await task.cleanup()
```

---

**Q57：MCP Server 的连接管理如何做？**

```python
class ConnectionPool:
    def __init__(self, max_connections=10):
        self.pool = asyncio.Queue(max_connections)

    async def acquire(self):
        conn = await self.pool.get()
        return conn

    async def release(self, conn):
        await self.pool.put(conn)

    async def __aenter__(self):
        return await self.acquire()

    async def __aexit__(self, *args):
        conn = await self.acquire()
        await self.release(conn)
```

---

**Q58：A2A 中如何实现任务的依赖链？**

```python
task = Task(
    payload={...},
    dependencies=["task_id_1", "task_id_2"]  # 依赖的任务
)

# Server 确保依赖任务完成后才执行
async for update in server.process_tasks():
    if all(dep.status == COMPLETED for dep in task.dependencies):
        await process(task)
```

---

**Q59：MCP Server 如何防止滥用？**

1. **速率限制**：每个 Client 的调用频率限制
2. **配额控制**：每天/每月的调用配额
3. **IP 白名单**：限制可访问的 IP
4. **Token 验证**：OAuth Token 验证

---

**Q60：如何在现有系统上封装 MCP Server？**

```python
class ExistingSystemMCPServer:
    def __init__(self, existing_api):
        self.api = existing_api

    @server.call_tool()
    async def call_tool(self, name, arguments):
        # 将 MCP 调用转换为内部 API 调用
        result = await self.api.call(name, arguments)
        return {"content": result}
```

---

**Q61：A2A 的多语言实现有哪些？**

| 语言 | SDK/库 | 状态 |
|------|--------|------|
| TypeScript | `@a2a-org/a2a-sdk` | 官方 |
| Python | `a2a` | 官方 |
| Go | `go-a2a` | 社区 |
| Java | `java-a2a` | 社区 |

---

**Q62：MCP Server 如何实现数据脱敏？**

```python
@server.call_tool()
async def call_tool(name, arguments):
    result = await execute(name, arguments)

    # 脱敏处理
    if name == "get_user":
        result = desensitize(result, fields=["phone", "id_card"])

    return result
```

---

**Q63：A2A 中 Agent 如何动态发现彼此？**

1. **中央注册表**：所有 Agent 注册到中央目录
2. **广播发现**：Agent 启动时广播 Card
3. **DNS-SD**：通过 DNS 服务发现
4. **手动配置**：配置文件指定 Agent 地址

---

**Q64：MCP Server 的容器化部署如何做？**

```dockerfile
FROM node:20-alpine
WORKDIR /app
COPY package*.json ./
RUN npm ci --production
COPY . .
EXPOSE 8080
CMD ["node", "dist/server.js"]
```

---

**Q65：A2A 的任务结果如何持久化？**

```python
# 任务结果持久化
await db.save_task_result(
    task_id=task.id,
    result=task.result,
    metadata={"duration": duration, "tokens": tokens}
)

# 结果查询
result = await db.get_task_result(task_id)
```

---

**Q66：MCP Server 的健康检查如何实现？**

```python
@server.http_get("/health")
async def health():
    checks = {
        "database": await check_database(),
        "cache": await check_cache(),
        "external_api": await check_external()
    }

    status = "healthy" if all(checks.values()) else "degraded"
    return {"status": status, "checks": checks}
```

---

**Q67：A2A 的任务重试机制如何实现？**

```python
async def submit_with_retry(task, max_retries=3):
    for attempt in range(max_retries):
        try:
            return await client.submit_task(task)
        except TransientError:
            if attempt == max_retries - 1:
                raise
            await asyncio.sleep(exponential_backoff(attempt))
```

---

**Q68：MCP Server 的灰度发布如何做？**

1. **版本共存**：新旧版本同时运行
2. **流量分配**：按 Client 逐步切换
3. **功能开关**：通过开关控制新旧版本
4. **监控对比**：对比新旧版本指标

---

**Q69：A2A 的消息确认机制是什么？**

```python
# Server 发送消息
await client.send_message(task_id, message)

# Client 确认收到
@server.on_message_ack()
async def handle_ack(message_id):
    await mark_message_delivered(message_id)
```

---

**Q70：MCP 与 OpenAPI 规范的关系是什么？**

| 维度 | OpenAPI | MCP |
|------|---------|-----|
| 面向 | 开发者/API 网关 | AI Agent |
| 用途 | REST API 文档 | 工具发现与调用 |
| 层级 | HTTP API | 运行时协议 |
| 关系 | 很多 MCP Server 底层是 REST API | MCP 包装 REST API |

---

## 三、精通与原理篇（20题）

---

**Q71：MCP 的协议设计原则是什么？**

1. **简单性**：最小化的协议原语
2. **可扩展**：通过能力发现机制支持扩展
3. **安全**：基于 OAuth 2.1 的标准认证
4. **互操作**：跨平台、跨语言

---

**Q72：A2A 的协议设计原则是什么？**

1. **任务为中心**：以 Task 为核心抽象
2. **状态可见**：任务状态全程可追踪
3. **异步优先**：支持长时间运行的任务
4. **可组合**：支持任务的嵌套和依赖

---

**Q73：MCP 的 JSON-RPC 2.0 消息规范详解**

请求：
```json
{
  "jsonrpc": "2.0",
  "method": "tools/call",
  "params": {
    "name": "string",
    "arguments": {}
  },
  "id": "number | string"
}
```

响应：
```json
{
  "jsonrpc": "2.0",
  "result": {},
  "id": "number | string"
}
```

错误：
```json
{
  "jsonrpc": "2.0",
  "error": {
    "code": "number",
    "message": "string",
    "data": {}
  },
  "id": "number | string"
}
```

---

**Q74：A2A 的任务状态机如何设计？**

```
                    ┌─────────────┐
                    │ SUBMITTED   │
                    └──────┬──────┘
                           │
                           ▼
                    ┌─────────────┐
                    │ WORKING     │◄────┐
                    └──────┬──────┘     │
                           │            │
              ┌────────────┼────────────┘
              │            │
              ▼            ▼
       ┌──────────┐  ┌─────────────┐
       │COMPLETED │  │INPUT_REQUIRED│
       └──────────┘  └──────┬──────┘
                             │
                             ▼
                      ┌──────────┐
                      │ RESUMED  │
                      └──────────┘
```

---

**Q75：MCP Server 如何实现能力协商？**

```python
@server.initialize()
async def initialize(params):
    client_info = params.clientInfo

    # 协商能力
    server_capabilities = {
        "tools": True,
        "resources": True,
        "prompts": True
    }

    # 检查 Client 支持的能力
    client_caps = params.capabilities
    return {
        "protocolVersion": "2025-11-01",
        "capabilities": server_capabilities,
        "serverInfo": {"name": "my-server", "version": "1.0"}
    }
```

---

**Q76：A2A 的 Skill 抽象与 MCP Tool 的抽象有何不同？**

| 维度 | A2A Skill | MCP Tool |
|------|-----------|----------|
| 抽象层次 | 高（能力包）| 低（单个操作）|
| 适用粒度 | 任务委派 | 原子操作 |
| 调用方式 | 任务级别 | 操作级别 |
| 状态管理 | 有（Task 生命周期）| 无（无状态）|

---

**Q77：MCP 的安全模型如何设计？**

1. **传输安全**：TLS 加密
2. **认证**：OAuth 2.1 + JWT
3. **授权**：Scope 细粒度控制
4. **审计**：完整调用日志
5. **数据隔离**：多租户数据隔离

---

**Q78：A2A 的信任模型如何设计？**

1. **身份验证**：Agent Card 签名验证
2. **能力验证**：Skill 授权检查
3. **数据验证**：消息完整性校验
4. **审计追踪**：所有交互记录

---

**Q79：MCP Server 的架构模式有哪些？**

| 模式 | 特点 | 适用场景 |
|------|------|---------|
| 单进程 | 简单、本地 | 原型开发 |
| 客户端-服务器 | 远程调用 | 生产部署 |
| 微服务 | 独立部署 | 工具多样化 |
| 网关模式 | 统一入口 | 多 Server 聚合 |

---

**Q80：A2A 中任务的端到端追踪如何实现？**

```python
# 根任务
root_task = Task(
    id="root-123",
    trace_id="trace-abc"
)

# 子任务继承 trace_id
sub_task = Task(
    id="sub-456",
    parent_id="root-123",
    trace_id="trace-abc"
)

# 通过 trace_id 串联整个调用链
```

---

**Q81：MCP 的协议版本管理如何做？**

```python
# Server 声明支持的版本
SERVER_VERSIONS = ["2024-11-01", "2025-11-01"]

@server.initialize()
async def initialize(params):
    client_version = params.protocolVersion

    if client_version not in SERVER_VERSIONS:
        # 尝试降级或报错
        raise ProtocolError(f"不支持的协议版本: {client_version}")

    return {"protocolVersion": client_version}
```

---

**Q82：A2A 的消息队列模式如何实现？**

```python
class A2AMessageQueue:
    async def publish(self, agent_id, message):
        await self.queue.push({
            "agent_id": agent_id,
            "message": message,
            "timestamp": time.time()
        })

    async def subscribe(self, agent_id, callback):
        async for item in self.queue.subscribe(agent_id):
            await callback(item)
```

---

**Q83：MCP Server 的插件机制如何设计？**

```python
class MCPServer:
    def __init__(self):
        self.tools = {}
        self.plugins = []

    def register_plugin(self, plugin):
        # 插件注册自己的工具
        tools = plugin.get_tools()
        self.tools.update({t.name: t for t in tools})
        self.plugins.append(plugin)

    def load_plugins_from_dir(self, dir_path):
        for plugin_file in os.listdir(dir_path):
            plugin = import_module(plugin_file)
            self.register_plugin(plugin)
```

---

**Q84：A2A 的任务编排如何与工作流引擎集成？**

```python
# A2A 任务作为 BPMN 节点
workflow = WorkflowDefinition(
    steps=[
        Step(id="research", agent="researcher-agent"),
        Step(id="analyze", agent="analyst-agent", depends_on=["research"]),
        Step(id="report", agent="writer-agent", depends_on=["analyze"])
    ]
)

# 工作流引擎驱动 A2A 任务
for step in workflow.topological_order():
    agent_card = await discover_agent(step.agent)
    result = await a2a_client.submit_task(agent_card, step.payload)
    workflow.update_step(step.id, result)
```

---

**Q85：MCP 的 SSE 推送机制原理是什么？**

1. Client 发送 HTTP POST 请求
2. Server 保持连接，打开 SSE 流
3. Server 推送事件：`event: message\ndata: {...}\n\n`
4. Client 接收并处理事件
5. 连接关闭则推送结束

---

**Q86：A2A 的 gRPC 传输如何实现？**

v0.3 新增的 gRPC 支持：

```protobuf
service A2A {
  rpc SubmitTask(Task) returns (TaskSubmitResponse);
  rpc GetTask(GetTaskRequest) returns (Task);
  rpc SubscribeTask(SubscribeTaskRequest) returns (stream TaskEvent);
}
```

性能优于 HTTP，适合高并发场景。

---

**Q87：MCP 的多租户隔离如何实现？**

```python
@server.call_tool()
async def call_tool(name, arguments, context):
    # 获取租户 ID
    tenant_id = context.auth.claims["tenant_id"]

    # 隔离数据访问
    db = get_tenant_db(tenant_id)

    # 执行工具，限定租户数据
    result = await execute_tool(name, arguments, db=db)

    return result
```

---

**Q88：A2A 的任务优先级调度算法如何设计？**

```python
class PriorityScheduler:
    def schedule(self, tasks):
        # 多级队列
        queues = {
            "critical": [],
            "high": [],
            "normal": [],
            "low": []
        }

        for task in tasks:
            queues[task.priority].append(task)

        # 高优先级先执行
        for priority in ["critical", "high", "normal", "low"]:
            while queues[priority]:
                yield queues[priority].pop(0)
```

---

**Q89：MCP 与 A2A 的互操作如何实现？**

```
MCP Tool ← Agent ← A2A → Agent → MCP Tool
```

例如：Research Agent（A2A 接收任务）→ 调用 GitHub MCP Tool → 返回结果给 Research Agent。

---

**Q90：MCP/A2A 的未来演进方向是什么？**

1. **协议融合**：MCP 和 A2A 可能合并
2. **标准化加速**：Linux 基金会推动互操作标准
3. **生态系统**：大量 Server/Agent 开源
4. **企业采纳**：企业级安全和治理完善

---

## 四、企业级开发篇（10题）

---

**Q91：企业级 MCP/A2A 系统的完整架构是什么？**

```
┌──────────────────────────────────────────────────────┐
│                    接入层（API Gateway）                   │
│        鉴权 / 限流 / 协议路由 / 协议转换                    │
├──────────────────────────────────────────────────────┤
│                    MCP 层                               │
│  ┌─────────┐  ┌─────────┐  ┌─────────┐             │
│  │DB Server│  │API Server│ │FS Server│  ← MCP Server  │
│  └─────────┘  └─────────┘  └─────────┘             │
├──────────────────────────────────────────────────────┤
│                    A2A 层                               │
│  ┌─────────┐  ┌─────────┐  ┌─────────┐             │
│  │Supervisor│ │Specialist│ │Specialist│  ← Agent     │
│  └────┬────┘  └────┬────┘  └────┬────┘             │
│       └────────────┼────────────┘                     │
│                    │ A2A 通信                          │
├──────────────────────────────────────────────────────┤
│                    治理层                               │
│     认证授权 / 审计日志 / 配额管理 / 监控告警              │
├──────────────────────────────────────────────────────┤
│                    存储层                               │
│     任务状态 / Agent Card / 配置中心 / 监控数据           │
└──────────────────────────────────────────────────────┘
```

---

**Q92：MCP Server 的企业级安全方案是什么？**

1. **双向 TLS**：Client 和 Server 双向认证
2. **OAuth 2.1**：标准认证，Scope 细粒度授权
3. **审计日志**：所有调用的完整记录
4. **数据加密**：传输和存储加密
5. **入侵检测**：异常调用模式检测

---

**Q93：A2A 系统的 SLA 保障方案是什么？**

| 指标 | SLA 目标 | 保障措施 |
|------|---------|---------|
| 任务成功率 | 99.5% | 多副本 + 熔断 |
| 任务延迟 | p99 < 30s | 超时控制 + 降级 |
| Agent 可发现性 | 99.9% | 多注册中心 |
| 通信可靠性 | 99.99% | 消息持久化 + 重试 |

---

**Q94：MCP Server 的 CI/CD 流程如何设计？**

```
代码提交 → 单元测试 → MCP 协议测试
    → 安全扫描 → 镜像构建 → Stage 环境验证
    → 灰度发布 → 全量上线 → 监控验证
```

关键：协议兼容性测试。

---

**Q95：A2A 系统的成本控制方案有哪些？**

1. **Token 计量**：每个任务的 Token 消耗
2. **Agent 配额**：每个 Agent 的资源配额
3. **优先级定价**：不同优先级任务不同价格
4. **批量折扣**：大批量任务优惠

---

**Q96：如何构建 MCP/A2A 生态的监控系统？**

```python
# 指标收集
metrics = {
    "mcp_calls_total": Counter("mcp", "calls", ["tool"]),
    "mcp_latency": Histogram("mcp", "latency", ["tool"]),
    "a2a_tasks_total": Counter("a2a", "tasks", ["status"]),
    "a2a_latency": Histogram("a2a", "latency", ["agent"])
}

# 告警规则
alerts = [
    Alert(condition="mcp_calls_error_rate > 0.05", severity="high"),
    Alert(condition="a2a_tasks_timeout_rate > 0.1", severity="high")
]
```

---

**Q97：MCP Server 的多语言 SDK 如何实现？**

基于 Protocol Buffers 定义接口：

```protobuf
syntax = "proto3";

service MCP {
  rpc Initialize(InitializeRequest) returns (InitializeResponse);
  rpc ListTools(ListToolsRequest) returns (ListToolsResponse);
  rpc CallTool(CallToolRequest) returns (CallToolResponse);
}
```

各语言生成 SDK 实现。

---

**Q98：如何设计一个基于 MCP/A2A 的企业知识管理平台？**

完整方案：
1. **MCP Server 层**：文档 MCP Server、搜索 MCP Server、权限 MCP Server
2. **A2A Agent 层**：文档理解 Agent、搜索 Agent、分析 Agent、报告 Agent
3. **编排层**：Supervisor Agent 负责任务分解和协调
4. **治理层**：认证授权、审计、合规

---

**Q99：MCP/A2A 系统的性能优化方案有哪些？**

| 环节 | 优化方案 |
|------|---------|
| MCP 连接 | 连接池复用 |
| MCP 调用 | 批量工具调用 |
| A2A 通信 | gRPC 替代 HTTP |
| 状态存储 | Redis 缓存 |
| Agent 发现 | 本地缓存 |

---

**Q100：MCP/A2A 系统的灾难恢复方案是什么？**

1. **多区域部署**：主备区域自动切换
2. **状态持久化**：任务状态存 PostgreSQL
3. **Agent 注册表**：多副本部署
4. **MCP Server 池**：故障自动转移
5. **数据备份**：定期备份配置和状态

---

## 附录：10个实战训练项目

| # | 项目名称 | 技术栈 | 难度 | 核心学习点 |
|---|---------|--------|------|-----------|
| 1 | **MCP Server 最小实现** | TypeScript/MCP SDK | 入门 | MCP 协议 + 工具注册 |
| 2 | **GitHub MCP Server** | TypeScript/MCP SDK | 入门 | 真实 API 封装 |
| 3 | **A2A Agent 发现系统** | Python/A2A SDK | 进阶 | Agent Card + 发现机制 |
| 4 | **MCP + A2A 组合使用** | TS/Python | 进阶 | 协议栈完整实现 |
| 5 | **数据库 MCP Server** | Python/MCP | 进阶 | SQL 工具 + 安全 |
| 6 | **MCP 企业工具平台** | TS/Python + Redis | 精通 | 高可用 + 监控 |
| 7 | **A2A 多 Agent 协作** | Python/A2A + LangGraph | 精通 | 任务委派 + 状态管理 |
| 8 | **MCP/A2A 评测平台** | Python | 精通 | 协议兼容性测试 |
| 9 | **企业知识管理平台** | TS/Go + MCP/A2A | 企业级 | 完整生态 |
| 10 | **跨组织协作系统** | 多语言 + A2A | 企业级 | 联邦架构 |

---

*文档版本：2026年7月 | 数据来源：综合 DevTk.AI、OpenClaw、Channel 等技术社区最新面试资料*
