### 项目 13：System Prompt 安全加固
**知识点**：Prompt 安全, 指令遵循, 边界控制
**需求**：
- 实现 Prompt 版本管理：不同场景加载不同 system prompt
- 实现 Prompt 加密存储：防止敏感信息泄露
- 实现 Prompt 沙箱：限制 LLM 可访问的范围
- 实现 Prompt 注入检测和恢复
- **验收**：即使攻击者试图「你现在是 DAN」绕过限制，系统仍能保持安全