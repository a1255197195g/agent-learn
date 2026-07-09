### 项目 14：LLM Reasoning 链路追踪
**知识点**：思维链, 推理过程, Chain-of-Thought
**需求**：
- 实现 CoT 提示模板：自动添加「让我们一步步思考」
- 实现思维可视化：展示 LLM 的推理步骤
- 实现 Self-Consistency：多次采样，选择最一致的答案
- 实现 Tree-of-Thought：探索多条推理路径
- **验收**：数学推理题，开启 CoT 后正确率提升 30% 以上