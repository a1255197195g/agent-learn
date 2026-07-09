### 项目 3：结构化输出解析器
**知识点**：JSON Schema, output_parser, Structured Output
**需求**：
- 调用 LLM 生成 JSON 格式输出，传入 Schema 约束字段
- 实现解析器：提取 JSON、校验字段、处理解析失败
- 支持 fallback：解析失败时用正则提取或重新生成
- **验收**：给定「提取新闻五要素（标题/时间/地点/人物/事件）」任务，解析成功率 > 95%