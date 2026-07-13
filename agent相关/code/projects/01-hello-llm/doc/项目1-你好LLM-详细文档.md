# 项目 1：你好，LLM！

> **技术栈**：Python 3.10+ | OpenAI SDK | Anthropic SDK | DashScope SDK

---

## 一、详细需求文档

### 1.1 项目概述

本项目实现一个命令行聊天机器人，通过调用主流 LLM API（OpenAI GPT、Claude、通义千问、DeepSeek）实现多轮对话功能，支持动态调整生成参数（temperature、top_p、max_tokens），让用户直观感受不同参数对生成效果的影响。

### 1.2 功能需求

#### 1.2.1 核心功能

| 功能点 | 描述 | 优先级 |
|--------|------|--------|
| **多 API 支持** | 支持 OpenAI GPT、Claude、通义千问、DeepSeek 四种 API | P0 |
| **多轮对话** | 支持上下文记忆，实现连续对话 | P0 |
| **参数可调** | 支持动态调整 temperature、top_p、max_tokens | P0 |
| **对话历史** | 支持保存和加载对话历史 | P1 |
| **对话清空** | 支持清空当前对话上下文 | P1 |

#### 1.2.2 用户交互

| 命令 | 功能 | 示例 |
|------|------|------|
| `/help` | 显示帮助信息 | `/help` |
| `/model <name>` | 切换模型 | `/model gpt-4` |
| `/temp <value>` | 设置 temperature | `/temp 0.7` |
| `/topp <value>` | 设置 top_p | `/topp 0.9` |
| `/max <value>` | 设置 max_tokens | `/max 1000` |
| `/clear` | 清空对话历史 | `/clear` |
| `/save <filename>` | 保存对话到文件 | `/save chat1.json` |
| `/load <filename>` | 加载对话历史 | `/load chat1.json` |
| `/history` | 显示对话历史 | `/history` |
| `/exit` | 退出程序 | `/exit` |

#### 1.2.3 非功能需求

| 需求类型 | 描述 |
|-----------|------|
| **性能** | 单次响应时间 < 10s（网络正常情况下） |
| **可靠性** | API 调用失败时支持重试（最多 3 次） |
| **易用性** | 命令行交互简洁明了，有清晰的提示信息 |
| **可扩展** | 便于添加新的 LLM API 提供商 |

### 1.3 数据结构

#### 1.3.1 对话消息结构

```python
from typing import Literal
from pydantic import BaseModel

class Message(BaseModel):
    """对话消息"""
    role: Literal["user", "assistant", "system"]
    content: str
    model: str | None = None  # 记录生成这条消息使用的模型
    temperature: float | None = None
    metadata: dict | None = None
```

#### 1.3.2 对话会话结构

```python
from datetime import datetime

class Conversation(BaseModel):
    """对话会话"""
    id: str
    created_at: datetime
    messages: list[Message] = []
    current_model: str = "gpt-3.5-turbo"
    current_temperature: float = 0.7
    current_top_p: float | None = None
    current_max_tokens: int | None = None
```

### 1.4 API 配置

```python
# config.py
from pydantic_settings import BaseSettings

class Settings(BaseSettings):
    """应用配置"""
    
    # OpenAI
    openai_api_key: str = ""
    openai_base_url: str = "https://api.openai.com/v1"
    
    # Anthropic (Claude)
    anthropic_api_key: str = ""
    
    # 阿里云通义千问
    dashscope_api_key: str = ""
    dashscope_base_url: str = "https://dashscope.aliyuncs.com/api/v1"
    
    # 默认模型
    default_model: str = "gpt-3.5-turbo"
    default_temperature: float = 0.7
    
    class Config:
        env_file = ".env"
        env_file_encoding = "utf-8"
```

### 1.5 边界情况处理

| 场景 | 处理方式 |
|------|----------|
| API Key 未配置 | 提示用户配置，程序退出 |
| 网络请求超时 | 重试 3 次，仍失败则提示用户 |
| API 返回错误 | 显示错误信息，询问是否重试 |
| 空输入 | 忽略，继续等待输入 |
| 超长输入 | 提示输入过长，建议分段 |
| 对话上下文超限 | 自动截断最早的对话（保留 system prompt） |

---

## 二、项目架构设计

### 2.1 整体架构

```
┌─────────────────────────────────────────────────────────────────┐
│                         你好，LLM！                               │
├─────────────────────────────────────────────────────────────────┤
│                                                                 │
│  ┌─────────────┐    ┌─────────────┐    ┌─────────────┐        │
│  │   CLI       │───▶│  Chatbot    │───▶│   LLM       │        │
│  │  交互层      │    │   核心逻辑   │    │   适配器     │        │
│  └─────────────┘    └──────┬──────┘    └──────┬──────┘        │
│                             │                   │               │
│                             ▼                   ▼               │
│                      ┌─────────────┐    ┌─────────────┐        │
│                      │ Conversation│    │  Providers  │        │
│                      │   管理      │    │             │        │
│                      └─────────────┘    │ • OpenAI   │        │
│                                           │ • Claude   │        │
│                                           │ • DashScope │        │
│                                           └─────────────┘        │
│                                                                 │
│  ┌─────────────────────────────────────────────────────────┐   │
│  │                      配置层                              │   │
│  │              .env / config.yaml                          │   │
│  └─────────────────────────────────────────────────────────┘   │
│                                                                 │
└─────────────────────────────────────────────────────────────────┘
```

### 2.2 模块划分

```
hello-llm/
├── hello_llm/
│   ├── __init__.py
│   ├── main.py              # 程序入口
│   ├── cli.py               # 命令行交互
│   ├── chatbot.py           # 聊天机器人核心
│   ├── models.py             # 数据模型
│   ├── providers/            # LLM API 适配器
│   │   ├── __init__.py
│   │   ├── base.py          # 基类
│   │   ├── openai.py        # OpenAI 实现
│   │   ├── anthropic.py    # Claude 实现
│   │   └── dashscope.py    # 通义千问实现
│   ├── history.py            # 对话历史管理
│   ├── config.py             # 配置管理
│   └── utils.py              # 工具函数
├── tests/
│   ├── __init__.py
│   ├── test_chatbot.py
│   ├── test_providers.py
│   └── test_history.py
├── .env.example             # 环境变量示例
├── requirements.txt
└── README.md
```

### 2.3 核心类设计

#### 2.3.1 LLM Provider 基类

```python
# providers/base.py
from abc import ABC, abstractmethod
from typing import AsyncIterator
from ..models import Message, LLMResponse

class BaseLLMProvider(ABC):
    """LLM API 提供商基类"""
    
    def __init__(self, api_key: str, **kwargs):
        self.api_key = api_key
        self.extra_params = kwargs
    
    @abstractmethod
    async def chat(
        self,
        messages: list[Message],
        model: str,
        temperature: float = 0.7,
        max_tokens: int | None = None,
        top_p: float | None = None,
        **kwargs
    ) -> LLMResponse:
        """发送对话请求"""
        pass
    
    @abstractmethod
    async def stream_chat(
        self,
        messages: list[Message],
        model: str,
        temperature: float = 0.7,
        max_tokens: int | None = None,
        **kwargs
    ) -> AsyncIterator[str]:
        """流式对话"""
        pass
    
    @abstractmethod
    def list_models(self) -> list[str]:
        """列出可用模型"""
        pass
    
    @abstractmethod
    def get_default_model(self) -> str:
        """获取默认模型"""
        pass
```

#### 2.3.2 聊天机器人核心

```python
# chatbot.py
from typing import AsyncIterator
from .models import Message, Conversation
from .providers.base import BaseLLMProvider
from .history import HistoryManager

class Chatbot:
    """聊天机器人核心"""
    
    def __init__(
        self,
        provider: BaseLLMProvider,
        history_manager: HistoryManager | None = None
    ):
        self.provider = provider
        self.history_manager = history_manager or HistoryManager()
        self.current_conversation = Conversation(id="default")
        self.system_prompt = "你是一个友好的 AI 助手。"
    
    async def chat(
        self,
        user_input: str,
        temperature: float | None = None,
        top_p: float | None = None,
        max_tokens: int | None = None,
        model: str | None = None,
        save_to_history: bool = True
    ) -> str:
        """
        处理用户输入，返回 AI 响应
        
        Args:
            user_input: 用户输入
            temperature: 温度参数
            top_p: top_p 参数
            max_tokens: 最大 token 数
            model: 使用的模型
            save_to_history: 是否保存到历史
        
        Returns:
            AI 的响应文本
        """
        # 1. 构建消息列表
        messages = self._build_messages(user_input)
        
        # 2. 调用 LLM
        use_model = model or self.current_conversation.current_model
        use_temp = temperature if temperature is not None else self.current_conversation.current_temperature
        use_top_p = top_p if top_p is not None else self.current_conversation.current_top_p
        use_max_tokens = max_tokens if max_tokens is not None else self.current_conversation.current_max_tokens
        
        response = await self.provider.chat(
            messages=messages,
            model=use_model,
            temperature=use_temp,
            top_p=use_top_p,
            max_tokens=use_max_tokens
        )
        
        # 3. 更新会话
        if save_to_history:
            self._update_conversation(user_input, response.content, use_model, use_temp)
        
        return response.content
    
    async def stream_chat(
        self,
        user_input: str,
        temperature: float | None = None,
        **kwargs
    ) -> AsyncIterator[str]:
        """流式对话"""
        messages = self._build_messages(user_input)
        
        use_temp = temperature if temperature is not None else self.current_conversation.current_temperature
        
        async for chunk in self.provider.stream_chat(
            messages=messages,
            model=self.current_conversation.current_model,
            temperature=use_temp,
            **kwargs
        ):
            yield chunk
    
    def _build_messages(self, user_input: str) -> list[Message]:
        """构建消息列表"""
        messages = []
        
        # 添加系统提示
        messages.append(Message(role="system", content=self.system_prompt))
        
        # 添加历史消息
        for msg in self.current_conversation.messages:
            messages.append(msg)
        
        # 添加当前用户输入
        messages.append(Message(role="user", content=user_input))
        
        return messages
    
    def _update_conversation(
        self,
        user_input: str,
        response: str,
        model: str,
        temperature: float
    ):
        """更新会话历史"""
        self.current_conversation.messages.append(
            Message(role="user", content=user_input)
        )
        self.current_conversation.messages.append(
            Message(role="assistant", content=response, model=model, temperature=temperature)
        )
    
    def clear_history(self):
        """清空对话历史"""
        self.current_conversation.messages = []
    
    def set_system_prompt(self, prompt: str):
        """设置系统提示"""
        self.system_prompt = prompt
    
    def get_conversation_summary(self) -> dict:
        """获取会话摘要"""
        return {
            "id": self.current_conversation.id,
            "message_count": len(self.current_conversation.messages),
            "model": self.current_conversation.current_model,
            "temperature": self.current_conversation.current_temperature,
            "messages": [
                {"role": m.role, "content": m.content[:50] + "..." if len(m.content) > 50 else m.content}
                for m in self.current_conversation.messages[-5:]  # 最近 5 条
            ]
        }
```

### 2.4 数据流

```
用户输入 "讲一个程序员笑话"
         │
         ▼
┌─────────────────────────────────────────────────┐
│                  CLI 解析命令                     │
│  /temp 0.0 → 设置温度=0.0                        │
│  纯文本 → 作为用户消息发送                         │
└─────────────────────────────────────────────────┘
         │
         ▼
┌─────────────────────────────────────────────────┐
│               Chatbot 处理                        │
│  1. 构建 messages 列表                          │
│  2. 合并历史消息                                 │
│  3. 添加 system prompt                           │
└─────────────────────────────────────────────────┘
         │
         ▼
┌─────────────────────────────────────────────────┐
│              Provider 调用                        │
│  OpenAI / Claude / 通义千问                       │
└─────────────────────────────────────────────────┘
         │
         ▼
┌─────────────────────────────────────────────────┐
│              返回响应                             │
│  1. 保存到对话历史                               │
│  2. 输出到 CLI                                  │
└─────────────────────────────────────────────────┘
```

---

## 三、关键点

### 3.1 Messages 结构理解

Messages 是与 LLM 对话的核心数据结构，不同角色的作用：

```python
# messages 结构示例
messages = [
    # System: 定义 AI 的角色和行为
    Message(role="system", content="你是一个专业的 Python 讲师。"),
    
    # Assistant: 之前的 AI 回复
    Message(role="assistant", content="好的，请问你想了解什么？"),
    
    # User: 用户的最新输入
    Message(role="user", content="什么是装饰器？"),
]
```

**关键理解**：
- `system` 消息设置全局上下文和行为约束
- `assistant` 消息让模型知道历史对话
- 上下文窗口有限，超长对话需要截断

### 3.2 Temperature 参数详解

```python
"""
Temperature 控制输出的随机性

= 0.0：几乎确定性的输出，适合 factual/代码任务
= 0.5：适度的随机性，平衡 creativity 和 consistency
= 1.0：高度随机，适合创意写作
> 1.0：极度随机，通常不推荐
"""
```

**实战代码**：

```python
# 体验不同 temperature 的效果
test_prompts = [
    "讲一个程序员笑话",
    "用 Python 写一个快速排序",
    "解释量子计算",
]

for temp in [0.0, 0.5, 1.0, 1.5]:
    print(f"\n{'='*50}")
    print(f"Temperature = {temp}")
    print('='*50)
    
    response = await provider.chat(
        messages=[Message(role="user", content="讲一个程序员笑话")],
        model="gpt-3.5-turbo",
        temperature=temp,
        max_tokens=200
    )
    print(response.content)
```

### 3.3 Top_P 参数详解

```python
"""
Top-P (Nucleus Sampling) 控制候选词池的大小

Top-P = 1.0：考虑所有词（最确定）
Top-P = 0.9：只考虑概率最高的 90% 的词
Top-P = 0.1：只考虑概率最高的 10% 的词

通常 Temperature 和 Top-P 不同时使用，设置一个即可
"""
```

**注意事项**：
- OpenAI 建议只设置其中一个，不要同时设置
- Top-P 小 = 更确定性
- Top-P 大 = 更多样性

### 3.4 多 API 适配器模式

使用适配器模式统一不同 API 的调用方式：

```python
# providers/openai.py
class OpenAIProvider(BaseLLMProvider):
    """OpenAI API 实现"""
    
    async def chat(self, messages, model, **kwargs) -> LLMResponse:
        from openai import AsyncOpenAI
        
        client = AsyncOpenAI(api_key=self.api_key)
        
        response = await client.chat.completions.create(
            model=model,
            messages=[m.model_dump() for m in messages],
            temperature=kwargs.get("temperature", 0.7),
            max_tokens=kwargs.get("max_tokens"),
            top_p=kwargs.get("top_p"),
            stream=False
        )
        
        return LLMResponse(
            content=response.choices[0].message.content,
            model=response.model,
            usage=Usage(
                prompt_tokens=response.usage.prompt_tokens,
                completion_tokens=response.usage.completion_tokens
            )
        )
```

### 3.5 对话历史管理

```python
# history.py
from datetime import datetime
from pathlib import Path
import json

class HistoryManager:
    """对话历史管理器"""
    
    def __init__(self, storage_path: str = "./history"):
        self.storage_path = Path(storage_path)
        self.storage_path.mkdir(exist_ok=True)
    
    def save(self, conversation: Conversation, filename: str):
        """保存对话到文件"""
        filepath = self.storage_path / f"{filename}.json"
        
        data = {
            "id": conversation.id,
            "created_at": conversation.created_at.isoformat(),
            "messages": [
                m.model_dump() for m in conversation.messages
            ],
            "config": {
                "model": conversation.current_model,
                "temperature": conversation.current_temperature
            }
        }
        
        with open(filepath, "w", encoding="utf-8") as f:
            json.dump(data, f, ensure_ascii=False, indent=2)
    
    def load(self, filename: str) -> Conversation:
        """从文件加载对话"""
        filepath = self.storage_path / f"{filename}.json"
        
        with open(filepath, "r", encoding="utf-8") as f:
            data = json.load(f)
        
        return Conversation(
            id=data["id"],
            created_at=datetime.fromisoformat(data["created_at"]),
            messages=[Message(**m) for m in data["messages"]],
            current_model=data["config"]["model"],
            current_temperature=data["config"]["temperature"]
        )
    
    def list_saved(self) -> list[str]:
        """列出所有保存的对话"""
        return [f.stem for f in self.storage_path.glob("*.json")]
```

### 3.6 错误处理与重试

```python
# utils.py
import asyncio
from tenacity import retry, stop_after_attempt, wait_exponential

@retry(
    stop=stop_after_attempt(3),
    wait=wait_exponential(multiplier=1, min=2, max=10)
)
async def call_with_retry(provider, messages, **kwargs):
    """带重试的 API 调用"""
    try:
        return await provider.chat(messages, **kwargs)
    except RateLimitError:
        # 限流等待后重试
        raise
    except APIError as e:
        if e.status_code >= 500:
            # 服务器错误，重试
            raise
        else:
            # 客户端错误，不重试
            raise UserError(f"API 调用失败: {e}")
```

---

## 四、面试点

### 4.1 基础概念面试题

#### Q1: 解释 messages 数组中 system、user、assistant 三种角色的区别

**参考答案**：

| 角色 | 作用 | 示例 |
|------|------|------|
| `system` | 定义 AI 的全局行为约束 | "你是一个专业的 Python 讲师" |
| `user` | 用户输入 | "什么是装饰器？" |
| `assistant` | AI 的历史回复 | "装饰器是 Python 的高级语法..." |

**追问**：
- `system` 消息可以有多条吗？→ 可以，但通常建议合并成一条
- 超过上下文窗口怎么办？→ 截断最早的 `assistant` 消息，保留 `system`

#### Q2: Temperature 和 Top-P 的区别？应该同时设置吗？

**参考答案**：

```
Temperature = 0.0：Greedy 选择，始终选最高概率词
Temperature = 1.0：原始分布
Temperature > 1.0：更随机

Top-P = 0.9：只从概率累加达 90% 的词中采样
Top-P = 1.0：考虑所有词

关系：
- 本质都是控制输出的随机性
- 通常只设置一个，不要同时设置
- 同时设置会导致行为不可预测
```

**进阶追问**：
- 什么场景用低 temperature？→ factual 问答、代码生成
- 什么场景用高 temperature？→ 创意写作、头脑风暴

#### Q3: 什么是上下文窗口？超出限制怎么办？

**参考答案**：
- 上下文窗口是模型单次能处理的最大 token 数
- GPT-3.5 是 16K tokens，GPT-4 可以是 128K tokens
- 超出限制的处理策略：
  1. 截断最早的对话
  2. 摘要压缩
  3. 滑动窗口

### 4.2 工程实践面试题

#### Q4: 如何设计一个支持多 API 提供商的架构？

**参考答案**：

使用**适配器模式**，定义统一接口：

```python
class BaseLLMProvider(ABC):
    @abstractmethod
    async def chat(self, messages, **kwargs) -> LLMResponse: pass

class OpenAIProvider(BaseLLMProvider):
    # OpenAI 实现

class ClaudeProvider(BaseLLMProvider):
    # Claude 实现

class Chatbot:
    def __init__(self, provider: BaseLLMProvider):
        self.provider = provider
```

**好处**：
- 统一调用方式
- 便于切换 provider
- 符合开闭原则

#### Q5: 如何实现对话历史的持久化？

**参考答案**：

```python
# 方案1: 本地文件
class FileHistoryManager:
    def save(self, conversation): ...
    def load(self, filename): ...

# 方案2: 数据库
class DBHistoryManager:
    def save(self, conversation): ...
    def load(self, conversation_id): ...

# 方案3: 云存储
class CloudHistoryManager:
    def save(self, conversation): ...
    def load(self, conversation_id): ...
```

#### Q6: API 调用失败的错误处理策略？

**参考答案**：

| 错误类型 | 处理策略 |
|----------|----------|
| 网络超时 | 指数退避重试（3 次） |
| 限流 429 | 等待后重试 |
| 认证失败 401 | 检查 API Key，提示用户 |
| 服务端错误 5xx | 重试 |
| 参数错误 4xx | 不重试，返回明确错误 |

### 4.3 进阶面试题

#### Q7: 如何控制 Token 消耗？

**参考答案**：

```python
# 1. 设置 max_tokens 限制输出
response = await provider.chat(
    messages=messages,
    max_tokens=500  # 最多生成 500 tokens
)

# 2. 统计 Token 使用
print(f"使用 tokens: {response.usage.total_tokens}")

# 3. 估算输入 Token 数
def estimate_tokens(text: str) -> int:
    # 粗略估算：中文约 2 chars/token，英文约 4 chars/token
    return len(text) // 2
```

#### Q8: 流式输出和非流式输出的区别？

**参考答案**：

```python
# 非流式：等全部生成完再返回
response = await provider.chat(messages)
print(response.content)  # 完整内容

# 流式：边生成边返回
async for chunk in provider.stream_chat(messages):
    print(chunk, end="", flush=True)  # 流式显示
```

**适用场景**：
- 流式：长文本生成，提升感知速度
- 非流式：短文本、API 调用

---

## 五、收获

### 5.1 技术技能

| 技能 | 掌握程度 | 说明 |
|------|----------|------|
| LLM API 调用 | ✅ 熟练 | OpenAI/Claude/通义千问 |
| Python 异步编程 | ✅ 熟练 | async/await |
| Pydantic 数据验证 | ✅ 熟练 | 数据模型定义 |
| 适配器设计模式 | ✅ 理解 | 多 API 统一接口 |
| 错误处理与重试 | ✅ 理解 | tenacity 库 |

### 5.2 核心概念理解

通过本项目，你将深入理解：

```
1. Messages 结构
   ├── system: 全局行为定义
   ├── assistant: 历史对话上下文
   └── user: 当前输入

2. 生成参数
   ├── temperature: 随机性控制
   ├── top_p: 候选词池控制
   └── max_tokens: 输出长度限制

3. API 调用
   ├── 认证方式
   ├── 请求格式
   ├── 响应解析
   └── 错误处理

4. 对话管理
   ├── 上下文维护
   ├── 历史持久化
   └── 多轮对话
```

### 5.3 延伸学习方向

完成本项目后，你可以继续探索：

| 方向 | 学习内容 |
|------|----------|
| **RAG** | 如何用外部知识库增强 LLM |
| **Agent** | 如何让 LLM 自主调用工具 |
| **Fine-tuning** | 如何微调模型适应特定任务 |
| **部署** | 如何生产环境部署 LLM 应用 |

---

## 六、验收标准

### 6.1 功能验收

| 验收项 | 验收标准 | 测试方法 |
|--------|----------|----------|
| **多 API 支持** | 能成功调用 OpenAI/Claude/通义千问 | 切换模型并对话 |
| **多轮对话** | 连续 10 轮对话，上下文保持正确 | `/history` 查看 |
| **Temperature 切换** | 0.0/0.7/1.5 输出有明显差异 | 对比输出 |
| **Top_P 切换** | 不同值输出有差异 | 对比输出 |
| **对话保存** | 保存后加载，对话完整 | `/save` → `/load` |
| **对话清空** | `/clear` 后上下文为空 | `/history` 验证 |

### 6.2 验收测试用例

```python
# tests/test_acceptance.py

import pytest
from hello_llm.chatbot import Chatbot
from hello_llm.providers import OpenAIProvider

@pytest.mark.asyncio
async def test_temperature_difference():
    """验收：不同 temperature 输出有差异"""
    provider = OpenAIProvider(api_key="test-key")
    chatbot = Chatbot(provider)
    
    # Temperature 0.0 - 最确定性
    response1 = await chatbot.chat(
        "讲一个程序员笑话",
        temperature=0.0
    )
    
    # Temperature 1.5 - 最随机
    response2 = await chatbot.chat(
        "讲一个程序员笑话",
        temperature=1.5
    )
    
    # 验证：多次调用结果应该不同
    responses = []
    for _ in range(3):
        r = await chatbot.chat("讲一个程序员笑话", temperature=1.5)
        responses.append(r)
    
    # 高温度下，多次调用应该有不同的输出
    assert len(set(responses)) > 1, "高 temperature 应该产生多样性输出"


@pytest.mark.asyncio
async def test_multiturn_conversation():
    """验收：多轮对话保持上下文"""
    provider = OpenAIProvider(api_key="test-key")
    chatbot = Chatbot(provider)
    
    # 第一轮
    await chatbot.chat("我叫小明")
    
    # 第二轮（应该记住我叫小明）
    response = await chatbot.chat("我叫什么名字？")
    
    # 验证：回答应该提到"小明"
    assert "小明" in response, "多轮对话应该记住上下文"


@pytest.mark.asyncio
async def test_conversation_save_load():
    """验收：对话保存和加载"""
    provider = OpenAIProvider(api_key="test-key")
    chatbot = Chatbot(provider)
    
    # 对话
    await chatbot.chat("你好")
    await chatbot.chat("你是谁")
    
    # 保存
    chatbot.history_manager.save(chatbot.current_conversation, "test_chat")
    
    # 清空
    chatbot.clear_history()
    
    # 加载
    chatbot.history_manager.load("test_chat")
    
    # 验证：消息数应该恢复
    assert len(chatbot.current_conversation.messages) == 4  # 2 轮对话 = 4 条消息
```

### 6.3 手动验收流程

```bash
# 1. 启动程序
python -m hello_llm.main

# 2. 配置 API Key（首次）
# 请设置环境变量 OPENAI_API_KEY 或在 .env 文件中配置

# 3. 基本对话测试
> 你好
< [AI 回复]

# 4. Temperature 测试
> /temp 0.0
> 讲一个程序员笑话
< [确定性回答]

> /temp 1.5
> 讲一个程序员笑话
< [多样性回答]

# 5. 多轮对话测试
> 我叫张三
< [AI 回应]

> 我叫什么名字？
< 应该回答"张三"

# 6. 保存加载测试
> /save my_chat
> /clear
> /load my_chat
> /history
# 应该看到之前的对话

# 7. 验收通过标准
✅ 程序正常启动，无报错
✅ 能成功调用 API 并获得回复
✅ 不同 temperature 输出有可见差异
✅ 多轮对话能记住上下文
✅ 保存和加载功能正常
```

### 6.4 性能验收

| 指标 | 目标 | 测试方法 |
|------|------|----------|
| 首次响应时间 | < 5s | 手动计时 |
| API 错误恢复 | 重试 3 次 | 断网测试 |
| 内存占用 | < 200MB | 监控工具 |

---

## 七、扩展挑战

完成基础功能后，可以尝试以下扩展：

### 挑战 1: 添加流式输出

```python
# 添加 --stream 参数启用流式输出
> /stream on
> 写一篇关于 AI 的短文
# 逐字显示响应
```

### 挑战 2: 添加对话摘要

```python
# 当对话超过 20 轮时，自动生成摘要
> /summarize
# 旧消息被压缩成摘要
```

### 挑战 3: 添加代理支持

```python
# 支持通过代理访问 API
export HTTP_PROXY=http://127.0.0.1:7890
```

### 挑战 4: 添加价格统计

```python
> /cost
# 显示当前会话消耗的 Token 和预估费用
```

---

> **项目完成度自检清单**
>
> - [ ] 能成功调用 OpenAI API
> - [ ] 能成功调用 Claude API
> - [ ] 能成功调用通义千问 API
> - [ ] 支持多轮对话
> - [ ] 支持 Temperature 调节
> - [ ] 支持 Top_P 调节
> - [ ] 支持对话保存和加载
> - [ ] 有完整的错误处理
> - [ ] 有单元测试
> - [ ] 有 README 文档
