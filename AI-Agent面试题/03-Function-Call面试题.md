# AI Agent Function Call 面试题集（30题）

> 适用方向：AI Agent 开发工程师、大模型应用工程师、后端开发
> 难度梯度：入门（10题）→ 进阶（10题）→ 精通/原理（5题）→ 企业级开发（5题）
> 数据来源：综合 2025-2026 年互联网最新面试资料整理

---

## 一、入门篇（10题）

### 基础认知

**Q1：什么是 Function Calling？它的核心价值是什么？**

Function Calling（工具调用）是一种让大语言模型从"只会输出文本"变成"能调用外部系统"的机制。模型本身**不直接执行任何操作**，而是输出一个结构化的函数调用请求，由应用程序负责执行并返回结果。

核心价值：
- **决策自动化**：LLM 自动判断何时调用、调用什么、传什么参数，无需规则引擎
- **参数提取**：从自然语言自动提取结构化参数
- **能力扩展**：让 LLM 能操作真实世界（搜索、数据库、API等）

---

**Q2：Function Calling 的完整执行流程是什么？**

四步流程：

1. **定义工具 Schema**：准备 tools=[{name, description, parameters}]，告诉 LLM 有哪些可用工具
2. **用户提问**：用户输入自然语言任务
3. **模型推理**：LLM 判断是否需要调用工具，若需要则返回 `tool_calls: [{name, arguments}]`
4. **执行并回传**：应用程序执行工具，将结果作为 tool 消息回传给 LLM
5. **继续生成**：LLM 基于工具结果生成最终回答（或继续调用更多工具）

---

**Q3：Function Calling 与普通 API 调用的核心区别是什么？**

| 维度 | 普通 API 调用 | Function Calling |
|------|-------------|----------------|
| 调用决策 | 代码显式调用 | LLM 自动判断 |
| 参数来源 | 代码硬编码 | 从自然语言提取 |
| 返回处理 | 类型安全 | 需解析非结构化文本 |
| 适用场景 | 确定性流程 | 开放性任务 |

---

**Q4：Function Calling 中，模型本身真的在"执行"函数吗？**

**不是！** 这是最核心的认知点：
- **模型负责**：决定调用哪个函数、传什么参数（决策）
- **应用程序负责**：真正执行函数逻辑（执行）

模型只是输出一个结构化请求，真正执行的是你的代码。

---

**Q5：工具 Schema 的三个核心字段是什么？**

```json
{
  "name": "get_weather",           // 工具唯一标识
  "description": "查询指定城市的天气，返回温度和天气状况",  // 功能说明
  "parameters": {                   // 参数定义（JSON Schema）
    "type": "object",
    "properties": {
      "city": {
        "type": "string",
        "description": "城市名称，如'北京'"
      }
    },
    "required": ["city"]
  }
}
```

---

**Q6：工具描述（description）为什么非常关键？**

因为**模型完全依赖 description 决定是否调用这个工具**：
- description 写得清晰准确 → 调用准确率高
- description 写得模糊 → 模型可能忽略或误调用

好的 description 应包含：功能说明、适用场景、不适用场景、返回格式、示例。

---

**Q7：什么是 tool_choice 参数？它有哪几种取值？**

`tool_choice` 控制模型的工具调用策略：

| 值 | 含义 |
|----|------|
| `auto`（默认） | 模型自行决定是否调用、调用哪个 |
| `none` | 禁止调用工具，直接生成文本回答 |
| `{type: "function", name: "xxx"}` | 强制调用指定工具 |

---

**Q8：什么是并行 Function Calling（Parallel Function Call）？**

模型在一次响应中可以同时调用多个工具：

```json
{
  "tool_calls": [
    {"id": "call_1", "name": "get_weather", "arguments": {"city": "北京"}},
    {"id": "call_2", "name": "get_weather", "arguments": {"city": "上海"}}
  ]
}
```

应用程序并行执行所有工具，再将结果一起回传。

---

**Q9：Function Calling 与 MCP 是什么关系？**

| 维度 | Function Calling | MCP |
|------|----------------|-----|
| 解决的问题 | 模型怎么调用工具 | 工具怎么被发现和注册 |
| 层级 | 模型推理层 | 协议通信层 |
| 关系 | 是调用的基础机制 | 建立在 Function Calling 之上 |

MCP Server 暴露工具 → 客户端注册为可用工具 → 模型通过 Function Calling 调用。

---

**Q10：Function Calling 的典型应用场景有哪些？**

- **实时信息查询**：天气、股价、新闻
- **数据库查询**：自然语言转 SQL 查询
- **API 集成**：调用第三方服务（订票、购物等）
- **代码执行**：运行计算、脚本
- **文件操作**：读写文件、搜索文件

---

## 二、进阶篇（10题）

---

**Q11：Function Calling 如何处理参数校验失败？**

模型生成的参数可能不符合 Schema，**必须在校验层处理**：

```python
try:
    validated = schema.parse(llm_arguments)
except ValidationError as e:
    # 将错误信息回传给 LLM，让它重新生成
    return ToolResult(f"参数错误: {e.errors()}，请重新调用")
```

**不要静默失败**，将错误信息回传给 LLM 让它自我修正。

---

**Q12：Function Calling 中工具执行失败如何处理？**

1. **捕获异常**：网络超时、权限错误、服务不可用
2. **结构化错误**：将错误转化为友好文本
3. **回传给 LLM**：让模型决定重试、换策略或告知用户

```python
try:
    result = api.call(params)
except TimeoutError:
    return ToolResult("请求超时，请重试或使用其他方法")
except PermissionError:
    return ToolResult("权限不足，无法执行此操作")
```

---

**Q13：Function Calling 的工具粒度如何设计？**

**避免两个极端**：
- **过粗**：`do_everything` → 调用边界模糊，模型难以判断何时调用
- **过细**：`get_user_first_name` → 调用次数爆炸，Token 消耗大

**推荐**：每个工具做语义完整的一件事，且有明确的输入输出边界。

---

**Q14：如何用 Function Calling 实现重试机制？**

```python
for attempt in range(max_retries):
    result = execute_tool(tool_name, params)
    if result.is_success:
        return result
    else:
        # 回传给 LLM，让它决定下一步
        context += f"尝试失败: {result.error}，"
        response = llm.generate(context)
        if response.has_tool_calls():
            params = response.tool_calls[0].arguments
```

每次失败都让 LLM 基于错误信息重新决策。

---

**Q15：Function Calling 中如何处理长结果？**

工具返回内容可能很长（如读大文件），应**先摘要再回传**：

```python
raw_result = file_tool.read(path)
if len(raw_result) > 5000:
    summary = summarizer.compress(raw_result, max_tokens=500)
    return ToolResult(f"[已摘要]\n{summary}")
return ToolResult(raw_result)
```

避免上下文窗口溢出。

---

**Q16：Function Calling 与 ReAct 是什么关系？**

| 维度 | Function Calling | ReAct |
|------|----------------|-------|
| 角色 | 调用的**机制** | 循环的**范式** |
| 关系 | ReAct 的 Action 通常通过 Function Calling 实现 | Function Calling 是 ReAct 的实现手段之一 |

ReAct 解决"什么时候调、怎么调"，Function Calling 解决"工具怎么被调用"。

---

**Q17：Function Calling 的 strict mode 是什么？**

某些模型（如 GPT-4o）支持 `strict: true` 模式：
- 模型**必须**严格遵循 JSON Schema 输出参数
- 减少参数格式错误
- 但可能略微降低调用的灵活性

适用于对参数准确性要求高的场景。

---

**Q18：主流 LLM 的 Function Calling 有何差异？**

| 维度 | OpenAI (GPT) | Anthropic (Claude) | DeepSeek |
|------|-------------|-------------------|----------|
| 参数名 | `tool_calls` | `tool_use` | `tool_calls` |
| Schema 格式 | JSON Schema | JSON Schema | JSON Schema |
| 并行调用 | 支持 | 支持 | 支持 |
| 强制调用 | `tool_choice` | `tool_choice` | `tool_choice` |
| 禁止调用 | `"none"` | `{type: "none"}` | `"none"` |

---

**Q19：Function Calling 如何防止调用错误？**

三层防护：
1. **Schema 校验**：参数格式是否符合定义
2. **业务校验**：参数值是否在合理范围内
3. **权限校验**：当前用户是否有权调用此工具

任何一层失败都返回错误，而非静默跳过。

---

**Q20：Function Calling 的工具结果如何设计格式？**

尽量**结构化**，便于 LLM 解析：
- **成功**：返回 JSON 或表格
- **失败**：返回描述性文本，说明原因

避免返回纯文本让 LLM 自己解析。

---

## 三、精通与原理篇（5题）

---

**Q21：Function Calling 能力是如何训练出来的？**

1. **预训练**：模型从代码语料中学习函数调用的语法模式
2. **SFT 微调**：用工具调用轨迹数据微调
3. **Constrained Decoding**：推理时约束解码空间，强制输出合法 JSON
4. **RLHF**（可选）：用奖励模型优化工具选择策略

---

**Q22：Function Calling 为什么需要 Constrained Decoding？**

LLM 的输出是逐 token 生成的，可能生成不合法的 JSON（如多一个逗号、缺引号）。Constrained Decoding 在解码时约束 token 空间：
- 遇到不合法的下一个 token 时强制跳过
- 或在不合法的位置强制插入正确 token

确保输出一定是合法的 JSON。

---

**Q23：Function Calling 的准确率受哪些因素影响？**

1. **工具数量**：过多工具（>20）会降低选择准确率
2. **描述质量**：清晰准确的描述显著提升准确率
3. **参数定义**：清晰的 required/optional/description 提升参数准确率
4. **模型能力**：不同模型差异显著（GPT-4 > GPT-3.5）
5. **上下文长度**：过长上下文可能干扰注意力

---

**Q24：Function Calling 的 Agentic Loop 是什么？**

Function Calling 的执行模型是一个 while 循环：

```python
while not finished:
    response = llm.generate(messages + tools)
    if response.tool_calls:
        results = execute_all(response.tool_calls)
        messages.append(results)  # Observation 回传
    else:
        finished = True
```

这就是 Agentic Loop — Function Calling 的循环编排。

---

**Q25：Function Calling 与 Toolformer 有何本质区别？**

| 维度 | Toolformer | Function Calling |
|------|-----------|-----------------|
| 时间 | 2022 | 持续演进 |
| 本质 | 端到端微调的函数调用模型 | 提示词工程的工具调用机制 |
| 训练 | 需要微调，改变模型权重 | 无需微调，任何 LLM 通用 |
| 通用性 | 限于特定模型 | 通用 |

---

## 四、企业级开发篇（5题）

---

**Q26：企业级 Function Calling 的完整技术链路是什么？**

```
用户请求 → API Gateway → 请求校验 → 意图识别
    → 工具筛选（动态选择相关工具子集）
    → LLM 推理（携带工具 Schema）
    → Schema 校验（Zod/Pydantic）
    → 权限校验（IAM）
    → 工具执行（超时控制）
    → 结果脱敏
    → 观察回传（LLM）
    → 输出审核
    → 返回用户
```

---

**Q27：Function Calling 如何实现高可用？**

1. **熔断器**：某工具持续失败时暂时禁用
2. **降级策略**：主要工具不可用时切换备用
3. **超时控制**：每个工具独立超时，互不影响
4. **幂等设计**：重复调用不会破坏状态

---

**Q28：Function Calling 的成本优化方案有哪些？**

1. **工具筛选**：只暴露当前任务相关的工具，减少 Token 消耗
2. **结果摘要**：长结果先压缩
3. **缓存**：相同参数的重复调用走缓存
4. **模型路由**：简单工具调用用小模型

---

**Q29：Function Calling 如何实现安全审计？**

1. **调用记录**：每条记录包含 user_id、tool_name、params、result、timestamp
2. **参数脱敏**：日志中脱敏敏感参数
3. **高危标记**：删除/支付等操作标记为高危
4. **定期审计**：高危操作定期review

---

**Q30：如何用 Function Calling 构建企业知识库问答 Agent？**

完整方案：
1. **工具定义**：search_knowledge（检索知识）、get_document（获取文档详情）
2. **Schema 设计**：清晰的 description、参数定义
3. **执行流程**：Function Calling 判断检索 → 执行 → 结果回传 → LLM 生成回答
4. **安全控制**：结果脱敏、引用标注
5. **评估**：检索准确率、答案相关性

---

## 附录：10个实战训练项目

| # | 项目名称 | 技术栈 | 难度 | 核心学习点 |
|---|---------|--------|------|-----------|
| 1 | **Function Calling 最小实现** | Python/OpenAI API | 入门 | 完整跑通定义-调用-回传流程 |
| 2 | **天气查询 Bot** | Python/OpenAI API | 入门 | 单工具调用 + 参数解析 |
| 3 | **自然语言数据库查询** | Python/OpenAI + SQLite | 入门 | 工具参数校验 + SQL 安全 |
| 4 | **多工具并行调用** | Python/OpenAI API | 进阶 | 并行执行 + 结果合并 |
| 5 | **重试与降级机制** | Python/自定义 | 进阶 | 错误处理 + LLM 自我修正 |
| 6 | **MCP 工具封装** | TypeScript/MCP SDK | 精通 | MCP 协议 + Function Calling |
| 7 | **企业 API 集成** | Python/LangChain | 精通 | 工具编排 + 权限控制 |
| 8 | **Function Calling 评测平台** | Python/RAGAS | 精通 | 准确率评测 + 回归测试 |
| 9 | **生产级工具服务平台** | Go/Python + Redis | 企业级 | 高可用 + 成本控制 |
| 10 | **智能助手 Agent** | Python/AutoGen | 企业级 | 多工具协作 + 记忆系统 |

---

*文档版本：2026年7月 | 数据来源：综合 SegmentFault、阿里云、卡码笔记等技术社区最新面试资料*
