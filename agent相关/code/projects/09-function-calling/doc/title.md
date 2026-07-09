### 项目 9：Function Calling 实战
**知识点**：Function Calling, Tool Schema, 参数校验
**需求**：
- 定义 Tool Schema（名称、描述、参数 JSON Schema）
- 调用 OpenAI Function Calling 接口
- 解析 function_call 返回的函数名和参数
- 实现参数校验和类型转换
- **验收**：定义「查询天气」工具，LLM 能正确识别并调用，参数准确