### 项目 8：简易 Prompt 优化器
**知识点**：Prompt Engineering, 自动优化
**需求**：
- 实现 Prompt 评分函数：清晰度、具体性、约束性各维度打分
- 实现 Prompt 自动改写建议（用 LLM 评审 LLM 的 prompt）
- 支持 A/B 测试：同时跑原始 prompt 和优化后 prompt，对比效果
- 保存历史 prompt 版本及评分
- **验收**：对「帮我写一封请假邮件」这类模糊 prompt，能生成优化建议