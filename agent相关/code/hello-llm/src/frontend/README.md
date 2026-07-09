# Hello LLM Frontend

基于 Vue 3 + Vite 的 AI 聊天机器人前端应用

## 技术栈

- Vue 3 (Composition API)
- TypeScript
- Vite
- Pinia (状态管理)
- Vue Router
- Axios
- Marked (Markdown 渲染)
- Highlight.js (代码高亮)

## 功能特性

- 多模型支持 (OpenAI GPT / Anthropic Claude / 通义千问)
- 流式输出
- 会话管理
- 参数调节 (Temperature / Max Tokens)
- Markdown 渲染与代码高亮
- 深色/浅色主题

## 开发

```bash
# 安装依赖
npm install

# 启动开发服务器
npm run dev

# 构建生产版本
npm run build
```

## 页面路由

- `/login` - 登录页
- `/register` - 注册页
- `/` - 聊天主页
- `/settings` - 设置页
