### 项目 20：Rerank 精排系统
**知识点**：Rerank, Cross-Encoder, 分数融合
**需求**：
- 实现两阶段检索：粗召回（100条）→ Rerank 精排（Top-10）
- 接入 Rerank API（如 Cohere Rerank 或 BGE-Reranker）
- 实现分数融合：Rerank 得分 + 向量检索得分的加权组合
- **验收**：精排后的 Top-5 答案相关性明显优于直接向量检索的 Top-5