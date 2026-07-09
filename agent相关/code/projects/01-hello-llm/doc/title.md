### 项目 1：你好，LLM！
**知识点**：LLM API 调用、messages 结构、temperature/max_tokens 参数
**需求**：
- 调用 OpenAI / Claude / 通义 API，实现一个命令行聊天机器人
- 支持多轮对话，保存对话历史
- 能切换 `temperature`（0.0 / 0.7 / 1.5）观察输出差异
- 能切换 `top_p` 参数观察对生成的影响
- **验收**：用户输入 "讲一个程序员笑话"，不同参数下输出有可见差异