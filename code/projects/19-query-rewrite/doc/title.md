### 项目 19：Query 改写与扩展
**知识点**：Query 改写, 同义词扩展, 意图识别
**需求**：
- 实现 Query 改写：用 LLM 将口语化 query 转为检索友好的表述
- 实现 Query 扩展：生成 3-5 个同义 query，合并检索结果
- 实现 HyDE（Hypothetical Document Embeddings）：让 LLM 先生成假设答案，再用假设答案检索
- 实现意图分类：判断 query 是否需要检索（有些问题 LLM 直接答更好）
- **验收**：对「我手机卡了怎么办」这类口语 query，改写后检索召回质量提升