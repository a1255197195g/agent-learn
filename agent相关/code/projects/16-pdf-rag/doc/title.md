### 项目 16：PDF 知识库问答
**知识点**：文档解析, chunk 策略, Embedding 存储
**需求**：
- 上传 PDF，自动解析文本（用 pdfplumber 或 pymupdf）
- 实现 chunk 策略：支持固定字数 / 段落 / 语义分割
- 对 chunk 列表批量生成 Embedding
- 将 Embedding + 原文 + 元数据（页码、来源）存入向量数据库（用 Chroma 或 Qdrant）
- **验收**：上传一本 200 页的技术书籍，能成功解析并存储