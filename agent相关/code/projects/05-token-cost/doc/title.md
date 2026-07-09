### 项目 5：Token 计数器与成本估算器
**知识点**：Token 概念, tokenize, API 计费
**需求**：
- 实现 token 计数器（用 tiktoken 或直接调用 API 估算）
- 实现成本计算器：输入 model、prompt tokens、completion tokens，输出 USD/CNY 费用
- 支持主流模型（GPT-4o、Claude 3.5、Qwen2.5 等）的最新定价
- 实现预算告警：超过阈值时暂停请求
- **验收**：统计一次 50 轮对话的总 token 消耗和成本