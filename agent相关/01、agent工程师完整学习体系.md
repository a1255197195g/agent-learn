# Agent 工程师完整学习体系

> 面向零基础学习者，系统梳理从 LLM 基础到 Agent 工程实践的完整知识链条

---

## 目录

1. [基石：LLM 大语言模型](#1-基石llm-大语言模型)
2. [知识增强：RAG 检索增强生成](#2-知识增强rag-检索增强生成)
3. [核心：Agent 智能体](#3-核心agent-智能体)
4. [工具生态：Tool 与 MCP](#4-工具生态tool-与-mcp)
5. [记忆系统](#5-记忆系统)
6. [Agent 链路与执行原理](#6-agent-链路与执行原理)
7. [工程实践：Skill 与 Multi-Agent](#7-工程实践skill-与-multi-agent)
8. [学习路径建议](#8-学习路径建议)

---

## 1. 基石：LLM 大语言模型

### 1.1 什么是 LLM

LLM（Large Language Model，大语言模型）是一种基于深度学习的大规模预训练语言模型，能够理解、生成和推理文本。

**核心能力：**
- 文本生成（写文章、代码、摘要）
- 理解与推理（问答、逻辑推断）
- 上下文学习（In-Context Learning，无需微调即可学习新任务）
- 指令遵循（Instruction Following）
- 思维链推理（Chain-of-Thought，CoT）

### 1.2 主流 LLM 类型

| 类型 | 代表模型 | 特点 |
|------|----------|------|
| 闭源模型 | GPT-4o、Claude 3.5、Gemini 2.0 | 能力强、商业可用、API 调用 |
| 开源模型 | Llama 3.1、Qwen 2.5、Mistral | 可本地部署、成本低、可微调 |
| 开源小模型 | Qwen2.5-7B、Mistral-7B | 适合端侧/边缘部署 |
| 多模态模型 | GPT-4V、Claude 3.5 Vision、Qwen-VL | 支持图像+文本 |

### 1.3 LLM 的工作原理（极简版）

```
输入文本 → Tokenize（分词）→ 词向量嵌入 → Transformer 层层计算 → 概率分布 → 解码输出文本
```

- **Tokenize**：将文本切成一个个"词块"（token），LLM 以 token 为单位处理
- **Transformer**：注意力机制（Attention）让模型理解词与词之间的关系
- **Next Token Prediction**：根据前文预测下一个 token，逐字生成完整回复
- **温度（Temperature）**：控制随机性——低温度=确定性输出，高温度=创意输出
- **Top-p / Top-k**：控制生成时采样的多样性

### 1.4 与 Agent 的关系

LLM 是 Agent 的"大脑"，负责理解、规划和推理。但仅有 LLM 是不够的：
- **LLM 本身是无状态的**——不记得对话历史
- **LLM 不知道当前时间**——不知道今天是星期几
- **LLM 无法执行动作**——不能搜索网页、发邮件、操作文件
- **LLM 知识有截止日期**——不知道最新新闻

这些问题都需要 Agent 框架来解决。

### 1.5 关键 API 参数

```python
response = client.chat.completions.create(
    model="gpt-4o",
    messages=[
        {"role": "system", "content": "你是一个助手"},
        {"role": "user", "content": "什么是 Agent？"}
    ],
    temperature=0.7,       # 随机性
    max_tokens=2048,       # 最大输出 token 数
    top_p=0.9,            # 采样策略
    tools=[],             # 工具定义（Agent 核心）
    stream=False          # 是否流式输出
)
```

---

## 2. 知识增强：RAG 检索增强生成

### 2.1 什么是 RAG

RAG（Retrieval-Augmented Generation，检索增强生成）是一种将**外部知识检索**与**LLM 生成**结合的技术架构。

**解决的问题：**
- LLM 知识过时 → 检索最新文档
- LLM 幻觉（胡说八道）→ 基于真实文档回答
- LLM 无法覆盖私有知识 → 接入企业/个人知识库

### 2.2 RAG 工作流程

```
用户问题
  │
  ▼
┌─────────────────────────┐
│  1. Query 改写/向量化    │  ← 把问题转成向量
└────────────┬────────────┘
             │
             ▼
┌─────────────────────────┐
│  2. 向量检索             │  ← 在知识库中找最相关的文档
│     (Vector Search)      │
└────────────┬────────────┘
             │
             ▼
┌─────────────────────────┐
│  3. Context 组装         │  ← 把检索结果拼到 prompt 里
└────────────┬────────────┘
             │
             ▼
┌─────────────────────────┐
│  4. LLM 生成答案          │  ← 基于上下文回答
└─────────────────────────┘
             │
             ▼
         最终答案
```

### 2.3 核心技术组件

#### 2.3.1 文档处理（Document Processing）

```python
# 文档切分策略
from langchain.text_splitter import RecursiveCharacterTextSplitter

splitter = RecursiveCharacterTextSplitter(
    chunk_size=500,      # 每个块的最大 token 数
    chunk_overlap=50,    # 块之间的重叠 token（保持上下文连贯）
    separators=["\n\n", "\n", "。", " "]  # 分割优先级
)
chunks = splitter.split_text(long_document)
```

#### 2.3.2 向量化（Embedding）

```python
# 将文本块转换为向量
from openai import OpenAI

client = OpenAI()
response = client.embeddings.create(
    model="text-embedding-3-small",
    input="文本块内容"
)
vector = response.data[0].embedding  # 一个 1536 维的浮点数数组
```

#### 2.3.3 向量数据库（Vector Database）

| 数据库 | 特点 |
|--------|------|
| Pinecone | 云托管、易用、托管向量数据库 |
| Weaviate | 开源、支持混合搜索 |
| Chroma | 轻量、适合本地/实验 |
| Milvus | 大规模、开源、国产 |
| Qdrant | 高性能、开源、支持过滤 |

```python
# 存储向量
collection.add(
    ids=["1", "2", "3"],
    embeddings=[vec1, vec2, vec3],
    documents=["文档内容1", "文档内容2", "文档内容3"]
)

# 检索
results = collection.query(
    query_embeddings=[query_vector],
    n_results=3  # 返回最相似的 3 条
)
```

#### 2.3.4 检索策略

| 策略 | 说明 |
|------|------|
| 纯向量检索 | 基于语义相似度 |
| 混合检索 | 向量检索 + 关键词检索（BM25）的融合 |
| 重排序（Rerank） | 先粗筛再精排，提升相关性 |
| Self-RAG | LLM 自己判断是否需要检索 |
| Query 改写 | 同义词替换、问题扩展，提升召回率 |

### 2.4 RAG 评估指标

| 指标 | 衡量内容 |
|------|----------|
| Context Precision | 检索到的上下文是否相关 |
| Context Recall | 正确答案是否在检索结果中 |
| Answer Faithfulness | 生成的回答是否忠实于上下文 |
| Answer Relevance | 回答是否切题 |

---

## 3. 核心：Agent 智能体

### 3.1 什么是 Agent

**Agent（智能体）= LLM（大模型）+ 规划能力 + 工具使用能力 + 记忆能力**

简单来说，Agent 是一个能够**感知环境、自主决策、执行动作**的智能系统。它不只是回答问题，而是能够：

- 接收复杂目标（如"帮我订一张下周三去上海的机票"）
- 拆解成多个子步骤
- 调用工具（搜索、API、计算）完成每个步骤
- 最终完成目标

### 3.2 Agent 的核心组件

```
┌──────────────────────────────────────────┐
│              Agent 系统                   │
│                                          │
│  ┌────────────┐    ┌──────────────┐     │
│  │   规划器   │───▶│   工具集     │     │
│  │ (Planner)  │    │  (Tools)     │     │
│  └─────┬──────┘    └──────────────┘     │
│        │                                   │
│  ┌─────▼──────┐    ┌──────────────┐     │
│  │   记忆     │◀───│   执行器     │     │
│  │ (Memory)   │    │  (Executor)  │     │
│  └────────────┘    └──────────────┘     │
│        │                                   │
│  ┌─────▼──────────────────────────┐     │
│  │        LLM（大模型大脑）         │     │
│  └────────────────────────────────┘     │
└──────────────────────────────────────────┘
```

### 3.3 Agent 的推理循环（Agent Loop）

这是 Agent 最重要的执行原理：

```
用户输入目标
    │
    ▼
┌──────────────────────────────────────────┐
│  步骤 1：思考（Think）                    │
│  LLM 分析目标，决定下一步该做什么          │
└────────────┬─────────────────────────────┘
             │
             ▼
┌──────────────────────────────────────────┐
│  步骤 2：行动（Act）                       │
│  调用工具 / 搜索 / 计算 / 生成回复         │
└────────────┬─────────────────────────────┘
             │
             ▼
┌──────────────────────────────────────────┐
│  步骤 3：观察（Observe）                   │
│  获取工具返回的结果                        │
└────────────┬─────────────────────────────┘
             │
             ▼
┌──────────────────────────────────────────┐
│  步骤 4：判断（Reflect）                   │
│  目标是否达成？结果是否满意？              │
│  ─ 未完成 → 返回步骤 1，继续循环           │
│  ─ 已完成 → 输出最终结果                   │
└──────────────────────────────────────────┘
```

**一个具体例子——"帮我查一下北京今天的天气"：**

```
用户: "北京今天天气怎么样？"

第1轮循环:
  Think: 用户想知道北京今天的天气，需要调用天气查询工具
  Act:   调用 weather_tool(query="北京今天天气")
  Observe: 工具返回 "北京今天晴，26°C，空气质量良"
  Reflect: 结果完整，可以回答用户了

  → 最终回复: "北京今天天气晴朗，气温26°C，空气质量良好。"
```

**一个更复杂的例子——"帮我分析 AAPL 股票并给出是否值得投资的建议"：**

```
用户: "分析 AAPL 股票并给出投资建议"

第1轮循环:
  Think: 需要先获取 AAPL 的最新股价、财务数据、新闻
  Act:   调用 stock_api_tool(symbol="AAPL")
  Observe: 获取到股价 $182.50，年报数据等
  Reflect: 数据获取成功，但还需要新闻和行业分析

第2轮循环:
  Think: 需要获取最新新闻和市场分析师观点
  Act:   调用 news_search_tool(query="AAPL stock analysis 2026")
  Observe: 获取到近期新闻和分析报告
  Reflect: 数据足够，可以综合分析了

第3轮循环:
  Think: 调用金融分析工具生成报告
  Act:   调用 analysis_tool(data={...})
  Observe: 获取到分析结论
  Reflect: 所有信息齐备，生成最终报告

  → 输出完整的投资分析报告
```

### 3.4 Agent 的规划策略

#### 3.4.1 思维链（Chain-of-Thought, CoT）

让 LLM 显式输出推理步骤：

```
问题: 小明有5个苹果，小红给了他3个，小明吃掉了2个，还剩多少？
思考: 小明原来有5个苹果。小红给了3个，所以有5+3=8个。
      小明吃掉了2个，所以还剩8-2=6个。
答案: 还剩6个苹果。
```

#### 3.4.2 思维树（Tree-of-Thought, ToT）

在每个决策点探索多条路径，评估后选择最优：

```
问题: 如何优化这个代码性能？

分支 A: 改用 C++ 重写
  ├─ 评估: 工作量大，但性能提升显著
  └─ 选择: 暂不采纳，工作量太大

分支 B: 添加缓存层
  ├─ 评估: 工作量中等，性能提升明显
  └─ 选择: ✓ 采纳

分支 C: 数据库索引优化
  ├─ 评估: 工作量小，对查询性能有帮助
  └─ 选择: ✓ 采纳

最终方案: B + C
```

#### 3.4.3 ReAct（Reasoning + Acting）

将推理和行动交织：

```python
THOUGHT: 我需要先确认...
ACTION: call_tool(...)
OBSERVATION: 结果显示...
THOUGHT: 根据结果，我需要...
ACTION: call_tool(...)
# ... 循环
```

### 3.5 Agent 的范式

| 范式 | 说明 | 代表框架 |
|------|------|----------|
| **Single-Agent** | 单个 Agent 完成所有任务 | LangChain Agents, OpenAI Assistants |
| **Multi-Agent** | 多个 Agent 协作分工 | AutoGen, CrewAI, MetaGPT |
| **Agentic RAG** | Agent 驱动 RAG，动态决定检索策略 | - |
| **Agentic Workflow** | 用 Agent 编排复杂业务流程 | - |

---

## 4. 工具生态：Tool 与 MCP

### 4.1 Tool（工具）是什么

Tool（工具）是 Agent 与外部世界交互的桥梁。Agent 通过调用工具来：

- 搜索网页获取实时信息
- 查询数据库获取私有数据
- 调用 API 执行操作（发邮件、创建日程）
- 执行代码（计算、数据分析）
- 操作文件系统

**没有工具的 LLM 只能"纸上谈兵"，有了工具才能真正"动手做事"。**

### 4.2 工具的定义与调用

#### 4.2.1 工具的定义结构

```python
# 一个典型的工具定义
weather_tool = {
    "name": "get_weather",
    "description": "查询指定城市的天气信息",
    "parameters": {
        "type": "object",
        "properties": {
            "city": {
                "type": "string",
                "description": "城市名称，例如：北京、上海"
            },
            "date": {
                "type": "string",
                "description": "日期，格式为 YYYY-MM-DD，默认为今天"
            }
        },
        "required": ["city"]
    }
}
```

#### 4.2.2 工具调用的完整流程

```python
from openai import OpenAI

client = OpenAI()

tools = [
    {
        "type": "function",
        "function": {
            "name": "get_weather",
            "description": "查询城市天气",
            "parameters": {
                "type": "object",
                "properties": {
                    "city": {"type": "string", "description": "城市名"}
                },
                "required": ["city"]
            }
        }
    }
]

response = client.chat.completions.create(
    model="gpt-4o",
    messages=[{"role": "user", "content": "北京今天热吗？"}],
    tools=tools,
    tool_choice="auto"
)

# LLM 决定调用工具
tool_calls = response.choices[0].message.tool_calls
if tool_calls:
    for call in tool_calls:
        print(f"调用工具: {call.function.name}")
        print(f"参数: {call.function.arguments}")

        # 模拟执行工具
        if call.function.name == "get_weather":
            result = execute_weather_tool(call.function.arguments)
```

#### 4.2.3 常用工具类型

| 工具类型 | 用途 | 示例 |
|----------|------|------|
| 搜索工具 | 获取实时信息 | Web Search, DuckDuckGo |
| API 工具 | 调用外部服务 | HTTP Request, REST API |
| 代码执行 | 运行代码 | Python REPL, Jupyter |
| 文件工具 | 读写文件 | Read, Write, List |
| 数据库工具 | 查询数据 | SQL Query, Vector DB |
| 计算工具 | 数学计算 | Calculator |

### 4.3 MCP（Model Context Protocol）— 工具调用的标准化协议

#### 4.3.1 什么是 MCP

**MCP（Model Context Protocol，模型上下文协议）** 是 Anthropic 在 2024 年底推出的开放协议，旨在标准化 AI 模型与外部工具/数据源的连接方式。

**解决的问题：**
- 每个 AI 平台都有自己的工具定义格式 → MCP 统一标准
- 不同工具需要重复开发适配器 → MCP 一次开发，到处使用
- 工具生态碎片化 → MCP 构建可共享的工具生态

#### 4.3.2 MCP 架构

```
┌─────────────┐         ┌─────────────┐         ┌─────────────┐
│   Host App  │         │   MCP       │         │   MCP       │
│  (Cursor/   │◀═══════▶│   Server    │◀═══════▶│   Client    │
│  Claude App) │  stdio  │ (工具服务)  │  stdio  │ (工具提供方) │
└─────────────┘         └─────────────┘         └─────────────┘
```

- **MCP Host**：使用 MCP 的应用（如 Cursor IDE、Claude Desktop）
- **MCP Server**：提供工具和数据的服务端（封装工具逻辑）
- **MCP Client**：运行在 Host 中，与 Server 通信的客户端

#### 4.3.3 MCP Server 示例

```python
# 一个简单的 MCP Server（使用 Python SDK）
from mcp.server.fastmcp import FastMCP

mcp = FastMCP("我的工具服务器")

@mcp.tool()
def get_weather(city: str) -> str:
    """查询城市天气"""
    return f"{city}今天晴天，26°C"

@mcp.tool()
def send_email(to: str, subject: str, body: str) -> str:
    """发送邮件"""
    # 实际实现会调用邮件 API
    return f"邮件已发送给 {to}"

@mcp.resource("file://docs/{path}")
def read_doc(path: str) -> str:
    """读取文档资源"""
    with open(f"docs/{path}") as f:
        return f.read()
```

#### 4.3.4 MCP vs 传统 Tool 调用的区别

| 维度 | 传统 Tool Calling | MCP |
|------|-------------------|-----|
| **标准化** | 各厂商自定义格式 | 统一协议 |
| **可复用性** | 需为每个平台单独适配 | 一次开发，多处使用 |
| **工具发现** | 手动注册 | 自动发现（通过 Server） |
| **数据访问** | 有限 | 支持文件、数据库、API 等多种资源 |
| **生态** | 封闭、碎片化 | 开放、正在快速扩张 |

#### 4.3.5 MCP 生态资源

- **MCP 官方仓库**: `modelcontextprotocol`
- **MCP Servers**: GitHub 上有数百个社区贡献的 MCP Server
- **Cursor IDE**: 内置 MCP 支持，可在设置中配置 MCP Server

### 4.4 Tool + Agent 的关系图

```
         Agent（智能体）
            │
            │ 决定调用哪些工具
            ▼
      ┌───────────┐
      │  Tool     │  ←─── 工具定义（名称、描述、参数）
      │  Registry │
      └─────┬─────┘
            │
    ┌───────┼────────┐
    ▼       ▼        ▼
┌───────┐ ┌───────┐ ┌───────┐
│ MCP   │ │ Web   │ │ Code  │
│ Server│ │ Search│ │ Runner│
└───┬───┘ └───┬───┘ └───┬───┘
    │         │         │
    ▼         ▼         ▼
 外部服务   搜索引擎   执行代码
```

---

## 5. 记忆系统

### 5.1 为什么 Agent 需要记忆

LLM 是无状态的——每次请求都是独立的对话，不会自动记住之前的交互。Agent 的记忆系统让 Agent 能够：

- 跨对话记住用户偏好（"我叫小明"）
- 在长任务中保持上下文（"接上一步，继续"）
- 积累经验（"上次这样做效果最好"）

### 5.2 记忆的分层架构

```
┌─────────────────────────────────────┐
│         长期记忆 (Long-Term)         │  ← 持久化存储，跨会话
│  知识库、用户画像、经验总结           │
├─────────────────────────────────────┤
│         工作记忆 (Working)           │  ← 当前会话的上下文
│  会话历史、最近的思考和行动           │
├─────────────────────────────────────┤
│         短期记忆 (Short-Term)        │  ← 当前步骤的临时信息
│  工具返回值、即时计算结果            │
└─────────────────────────────────────┘
```

### 5.3 记忆的实现方式

#### 5.3.1 对话历史记忆（短期/工作记忆）

```python
# 最基础的记忆：把对话历史全部塞进 messages
messages = [
    {"role": "system", "content": "你是小明的生活助理"},
    {"role": "user", "content": "我叫张三"},
    {"role": "assistant", "content": "好的，张三先生，很高兴认识您！"},
    {"role": "user", "content": "我叫什么名字？"},
    # Agent 可以从历史中知道答案
]
```

**问题**：对话历史会越来越长，超过 LLM 的上下文窗口限制（通常是 128K token），且 token 越多，成本越高。

#### 5.3.2 记忆摘要（Summarization）

```python
# 定期压缩对话历史
def summarize_if_needed(messages, threshold=20):
    if len(messages) > threshold:
        # 用 LLM 总结之前的对话
        summary = llm.summarize(messages[:-5])
        return [
            {"role": "system", "content": f"之前的对话摘要：{summary}"},
            *messages[-5:]  # 保留最近几条
        ]
    return messages
```

#### 5.3.3 向量记忆（语义记忆）

```python
# 将记忆存储为向量，检索最相关的记忆
class VectorMemory:
    def __init__(self):
        self.collections = {}  # collection_name -> (vectors, texts)

    def add(self, text: str, metadata: dict):
        vec = embed(text)  # 向量化
        self.collections.setdefault(metadata.get("category", "default"), [])
        self.collections[metadata["category"]].append((vec, text, metadata))

    def recall(self, query: str, top_k=5) -> list:
        query_vec = embed(query)
        all_items = [item for items in self.collections.values() for item in items]
        # 按相似度排序
        ranked = sorted(all_items, key=lambda x: cosine_similarity(query_vec, x[0]))
        return ranked[:top_k]

# 使用
memory = VectorMemory()
memory.add("用户喜欢科幻电影", metadata={"category": "preference"})
memory.add("用户的生日是6月1日", metadata={"category": "personal"})

# 检索
relevant = memory.recall("有什么电影推荐吗？")
# → 可能召回 "用户喜欢科幻电影" 这条记忆
```

#### 5.3.4 记忆分级策略

```python
# 综合策略：混合使用多种记忆
class HybridMemory:
    def get_context(self, query: str, max_tokens: int = 8000):
        # 1. 获取最近的对话（短期记忆）
        recent = self.get_recent_messages(max_tokens=4000)

        # 2. 从向量记忆中检索相关记忆
        relevant_memories = self.memory.recall(query, top_k=5)

        # 3. 获取用户画像（长期记忆）
        user_profile = self.get_user_profile()

        return {
            "recent": recent,
            "memories": relevant_memories,
            "profile": user_profile
        }
```

### 5.4 记忆在 Agent 中的使用

```python
def agent_with_memory(user_input: str):
    # 1. 检索相关记忆
    context = memory.get_context(user_input)

    # 2. 构建带记忆的 prompt
    messages = [
        {"role": "system", "content": f"用户信息：{context['profile']}"},
        {"role": "system", "content": f"相关记忆：{context['memories']}"},
        {"role": "assistant", "content": f"（之前对话：{context['recent']}）"},
        {"role": "user", "content": user_input}
    ]

    # 3. LLM 推理
    response = llm.chat(messages)

    # 4. 将新交互写入记忆
    memory.add(user_input, metadata={"role": "user"})
    memory.add(response.content, metadata={"role": "assistant"})

    return response
```

---

## 6. Agent 链路与执行原理

### 6.1 什么是 Agent 链路（Agent Chain）

Agent 链路是将多个**步骤**、**工具**、**判断节点**串联起来，形成完整任务流程的机制。

**类比：**
- LLM 是单个工人
- Agent 是有了工位的工人（知道自己的职责）
- Agent 链路是一条**流水线**，每个环节完成特定任务

### 6.2 链路编排模式

#### 6.2.1 顺序执行（Sequential）

```
A → B → C → D
```

一个步骤的输出是下一个步骤的输入。

```python
# LangChain Expression Language (LCEL) 示例
chain = prompt | llm | output_parser
```

```python
# 更复杂的顺序链
from langchain_core.output_parsers import StrOutputParser

chain = (
    RunnableParallel({"context": retriever, "question": RunnablePassthrough()})
    | prompt
    | llm
    | StrOutputParser()
)
```

#### 6.2.2 并行执行（Parallel / Fan-out）

```
        ┌──→ B ──→ 输出B ──┐
输入 ───┤──→ C ──→ 输出C ──▶ 最终结果
        └──→ D ──→ 输出D ──┘
```

多个步骤同时执行，提高效率。

```python
from langchain_core.runnables import RunnableParallel

chain = RunnableParallel({
    "weather": get_weather_tool,
    "news": get_news_tool,
    "stocks": get_stock_tool
})
# 三个工具同时调用，互不依赖
```

#### 6.2.3 条件路由（Route）

```
输入 → [条件判断] → 路由到不同处理分支
```

```python
def route(intent: str) -> str:
    if "投诉" in intent:
        return "complaint_chain"
    elif "购买" in intent:
        return "purchase_chain"
    else:
        return "general_chain"

chain = (
    prompt
    | llm
    | (route, {"complaint_chain": ..., "purchase_chain": ..., "general_chain": ...})
)
```

#### 6.2.4 循环执行（Loop）

```
输入 → 推理 → 行动 → 观察 → [判断] → (未完成) → 推理 → ...
                        ↓ (完成)
                      输出
```

这就是前面章节提到的 **Agent 执行循环**，是 Agent 链路的核心模式。

### 6.3 完整的 Agent 执行流程图

```
用户: "帮我把这周的代码提交记录整理成周报"

┌─────────────────────────────────────────────────────────┐
│ 第 1 轮推理循环                                          │
│                                                          │
│  Think: 需要先获取这周的 git 提交记录                      │
│  Act:   调用 git_log_tool(from="2026-07-01", to="2026-07-07")
│  Observe: 获取到 47 条提交记录                           │
│  Reflect: 数据量大，需要分类整理，再生成周报               │
└────────────────────────┬────────────────────────────────┘
                         │
                         ▼
┌─────────────────────────────────────────────────────────┐
│ 第 2 轮推理循环                                          │
│                                                          │
│  Think: 调用代码分析工具，对提交进行分类                   │
│  Act:   调用 analyze_commits_tool(commits=所有提交)       │
│  Observe: 分类完成：新增功能 15 条，Bug 修复 8 条...       │
│  Reflect: 数据整理完毕，可以生成周报了                     │
└────────────────────────┬────────────────────────────────┘
                         │
                         ▼
┌─────────────────────────────────────────────────────────┐
│ 第 3 轮推理循环                                          │
│                                                          │
│  Think: 调用周报生成工具                                  │
│  Act:   调用 generate_report_tool(data=分类结果)          │
│  Observe: 周报生成完成                                   │
│  Reflect: 任务完成！                                      │
└────────────────────────┬────────────────────────────────┘
                         │
                         ▼
用户看到周报: "本周共 47 条提交，新增功能 15 项..."
```

### 6.4 链路执行框架对比

| 框架 | 语言 | 特点 |
|------|------|------|
| **LangChain** | Python/JS | 生态最全，文档丰富，但较复杂 |
| **LlamaIndex** | Python/JS | 数据连接更强，专注于 RAG |
| **AutoGen** | Python | 微软开源，Multi-Agent 协作能力强 |
| **CrewAI** | Python | 角色驱动的 Multi-Agent 框架 |
| **MetaGPT** | Python | 类似软件公司，多 Agent 协作 |
| **Dify** | - | 无代码/低代码平台，可视化编排 |
| **Flowise** | - | 可视化 LangChain，适合快速原型 |

---

## 7. 工程实践：Skill 与 Multi-Agent

### 7.1 Skill（技能）是什么

**Skill（技能）** 是对 Agent 能力的封装。一个 Skill 通常包含：

- **定义**：这个技能做什么
- **触发条件**：什么情况下激活这个技能
- **执行逻辑**：具体如何执行
- **工具集**：需要的工具
- **提示词**：指导 LLM 如何使用这个技能

```
Skill = 提示词模板 + 工具集 + 执行流程 + 触发规则
```

**类比：**
- LLM = 人的大脑（能思考）
- Tool = 人的手（能行动）
- Memory = 人的记忆
- Skill = 人的专业技能（比如"会骑自行车"）
- Agent = 完整的人（大脑+手+记忆+技能）

### 7.2 Skill 的设计模式

```python
# 一个"邮件写作技能"的示例
class EmailWritingSkill:
    name = "邮件写作"
    description = "根据用户需求撰写专业邮件"

    tools = [draft_tool, grammar_check_tool]

    system_prompt = """
你是一个专业的商务邮件撰写专家。
你会根据以下要素撰写邮件：
- 收件人
- 邮件主题
- 邮件目的
- 语气风格（正式/友好/紧急）
- 关键信息

每次写邮件前，先确认以上要素都已明确。
"""

    def can_handle(self, user_input: str) -> float:
        """判断是否能处理这个请求，返回置信度"""
        keywords = ["邮件", "发邮件", "写信", "email"]
        score = sum(k in user_input for k in keywords) / len(keywords)
        return score

    def execute(self, user_input: str, context: dict):
        # 使用专门的 prompt 生成邮件
        ...
```

### 7.3 Multi-Agent 系统

Multi-Agent（多智能体）系统由多个 Agent 组成，每个 Agent 有自己的角色和职责，协作完成复杂任务。

#### 7.3.1 Multi-Agent 的优势

| 优势 | 说明 |
|------|------|
| **专业分工** | 每个 Agent 专注一件事，做精不做杂 |
| **并行处理** | 多个 Agent 同时工作，提高效率 |
| **可扩展** | 增加新角色只需添加新 Agent |
| **容错性** | 单个 Agent 失败不影响整体 |
| **复杂任务** | 能处理单个 Agent 无法完成的复杂流程 |

#### 7.3.2 协作模式

```
                    ┌───────────────┐
                    │   Orchestrator │  ← 主编排器（总指挥）
                    │   (总负责)      │
                    └───────┬───────┘
                            │ 分配任务
              ┌─────────────┼─────────────┐
              ▼             ▼             ▼
        ┌──────────┐ ┌──────────┐ ┌──────────┐
        │ Researcher│ │ Coder    │ │ Reviewer │
        │ (研究员)  │ │ (编码员)  │ │ (审核员)  │
        └─────┬────┘ └─────┬────┘ └─────┬────┘
              │            │            │
              ▼            │            │
        研究报告           │            │
              │            │            │
              └────────────┼────────────┘
                           ▼
                    ┌──────────────┐
                    │  最终输出     │
                    └──────────────┘
```

#### 7.3.3 Multi-Agent 框架对比

| 框架 | 适用场景 | 复杂度 |
|------|----------|--------|
| **CrewAI** | 角色协作型任务 | 低 |
| **AutoGen** | 灵活的多 Agent 对话 | 中 |
| **MetaGPT** | 软件开发流程 | 中 |
| **LangGraph** | 复杂状态机式流程 | 高 |

#### 7.3.4 CrewAI 示例

```python
from crewai import Agent, Task, Crew

# 定义 Agent（角色）
researcher = Agent(
    role="行业研究员",
    goal="收集并分析目标行业的最新动态",
    backstory="你是一名资深的行业分析师，擅长从公开信息中提炼关键洞察",
    tools=[search_tool, browsing_tool]
)

writer = Agent(
    role="报告撰写员",
    goal="将研究内容整理成专业的分析报告",
    backstory="你是一名专业的商业报告撰写师，文字功底扎实，表达清晰",
    tools=[]
)

reviewer = Agent(
    role="质量审核员",
    goal="审核报告质量，确保准确性和可读性",
    backstory="你是一名严格的质量审核员，追求完美，不放过任何错误",
    tools=[]
)

# 定义 Task（任务）
task1 = Task(
    description="搜索并分析 2026 年 AI Agent 行业的市场动态",
    agent=researcher
)

task2 = Task(
    description="根据研究结果撰写一份 2000 字的分析报告",
    agent=writer,
    context=[task1]  # 依赖 task1 的输出
)

task3 = Task(
    description="审核报告，检查事实准确性和逻辑连贯性",
    agent=reviewer,
    context=[task2]
)

# 组建团队并执行
crew = Crew(agents=[researcher, writer, reviewer], tasks=[task1, task2, task3])
result = crew.kickoff()

print(result)
```

### 7.4 Skill vs Tool vs Agent 的区分

| 概念 | 定义 | 粒度 | 关系 |
|------|------|------|------|
| **Tool** | 执行特定操作的功能 | 最细（单一操作） | Agent 调用 Tool |
| **Skill** | 一组相关的工具+流程+提示词 | 中等（技能封装） | Agent 使用 Skill |
| **Agent** | 具备感知、决策、行动能力的实体 | 最粗（完整智能体） | Agent 包含 Skill 和 Tool |
| **MCP** | 连接工具的标准协议 | 协议层 | 工具通过 MCP 暴露给 Agent |

```
     ┌────────────────────────────────┐
     │         Agent（智能体）          │
     │                                 │
     │   Skill（技能1） Skill（技能2）  │
     │   ┌─────────┐    ┌─────────┐   │
     │   │  Tool   │    │  Tool   │   │
     │   │  Tool   │    │  Tool   │   │
     │   └─────────┘    └─────────┘   │
     │       ↑              ↑          │
     │       └── MCP ──────┘          │
     └────────────────────────────────┘
```

---

## 8. 学习路径建议

### 8.1 四阶段学习路线

```
第一阶段（1-2周）：夯实基础
├── 理解 LLM 基本原理和 API 调用
├── 掌握 Prompt Engineering（提示词工程）
└── 学会使用 LangChain 或 LlamaIndex

第二阶段（2-3周）：核心能力
├── 深入理解 Agent 的推理循环
├── 掌握 Tool Calling 的原理和实践
├── 学习 RAG 技术栈（Embedding + 向量数据库）
└── 实现基础的 Agent 系统

第三阶段（2-3周）：工程进阶
├── 学习记忆系统的设计与实现
├── 掌握 Multi-Agent 协作模式
├── 理解 MCP 协议及工具生态
└── 学习链路编排和流程控制

第四阶段（持续）：生产实践
├── 学习 LangGraph / AutoGen 等框架
├── 掌握 Agent 评估和调优方法
├── 了解安全、监控、成本控制
└── 参与开源项目，持续积累
```

### 8.2 必读书籍与资源

#### 书籍
| 书名 | 难度 | 覆盖内容 |
|------|------|----------|
| 《Hands-On LLM Applications》 | 入门 | LLM 基础 + LangChain |
| 《Building LLM Applications》 | 进阶 | RAG、Agent、工程实践 |
| 《Practical Agents》 | 进阶 | Multi-Agent 系统设计 |

#### 开源项目（推荐阅读源码）
- **LangChain**：https://github.com/langchain-ai/langchain
- **AutoGen**：https://github.com/microsoft/autogen
- **CrewAI**：https://github.com/crewai/crewai
- **LlamaIndex**：https://github.com/run-llama/llama_index

#### 学习社区
- LangChain Discord / GitHub Discussions
- Hugging Face 社区
- Cursor 官方文档和示例

### 8.3 核心概念关系总览

```
┌─────────────────────────────────────────────────────────────┐
│                        Agent 智能体                          │
│                                                             │
│  ┌───────────┐  ┌───────────┐  ┌───────────┐  ┌─────────┐ │
│  │   LLM     │  │  Memory   │  │  Planning │  │  Tools  │ │
│  │ (大脑)    │  │ (记忆)    │  │  (规划)   │  │ (工具)  │ │
│  └─────┬─────┘  └─────┬─────┘  └─────┬─────┘  └────┬────┘ │
│        │              │              │              │       │
│        ▼              ▼              ▼              ▼       │
│  ┌─────────┐    ┌──────────┐  ┌──────────┐  ┌──────────┐ │
│  │Transformer│  │向量存储  │  │  CoT/ToT │  │ MCP/Tool │ │
│  │  + RLHF  │  │对话历史  │  │  ReAct   │  │ Calling  │ │
│  └─────────┘  └──────────┘  └──────────┘  └──────────┘ │
│                                                             │
│        ┌──────────────────────────────────┐               │
│        │         Skill（技能封装）          │               │
│        │   提示词模板 + 工具集 + 执行流程    │               │
│        └──────────────────────────────────┘               │
└─────────────────────────────────────────────────────────────┘
```

### 8.4 从新手到进阶的里程碑

| 阶段 | 里程碑 | 检验标准 |
|------|--------|----------|
| 入门 | 能调用 LLM API 并写基础 Prompt | 能写出一个能回答通用问题的 Agent |
| 初级 | 能构建 RAG 系统 | 能基于私有文档回答问题 |
| 中级 | 能开发带工具调用的 Agent | 能让 Agent 搜索网页、执行代码 |
| 高级 | 能设计 Multi-Agent 系统 | 能用多个 Agent 协作完成复杂任务 |
| 专家 | 能优化 Agent 性能、安全、成本 | 能构建生产级别的 Agent 系统 |

---

## 附录：术语表

| 术语 | 全称 | 解释 |
|------|------|------|
| LLM | Large Language Model | 大语言模型 |
| RAG | Retrieval-Augmented Generation | 检索增强生成 |
| Agent | AI Agent / Intelligent Agent | 智能体，能自主决策和行动 |
| Tool | Tool / Function | 工具，Agent 执行动作的手段 |
| MCP | Model Context Protocol | 模型上下文协议，工具调用标准 |
| Skill | Skill / Capability | 技能，对 Agent 能力的封装 |
| Memory | Memory System | 记忆系统，让 Agent 记住信息 |
| Chain | Chain / Pipeline | 链路，多步骤串联的执行流程 |
| CoT | Chain-of-Thought | 思维链，显式推理步骤 |
| ToT | Tree-of-Thought | 思维树，探索多条解决路径 |
| ReAct | Reasoning + Acting | 推理与行动交织的范式 |
| Embedding | Text Embedding | 将文本转为向量表示 |
| Vector DB | Vector Database | 向量数据库，存储和检索向量 |
| Token | Token | LLM 处理文本的基本单位 |
| Temperature | Temperature | 控制输出的随机性 |
| Multi-Agent | Multi-Agent System | 多智能体系统，多个 Agent 协作 |
| LCEL | LangChain Expression Language | LangChain 的链式表达语言 |
| Hallucination | Hallucination | 幻觉，LLM 生成不真实的内容 |

---

*文档版本：v1.0 | 更新日期：2026-07-08*
