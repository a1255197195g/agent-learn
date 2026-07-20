<template>
  <div class="chat-layout">
    <!-- 左侧栏：历史会话列表 -->
    <aside class="sidebar">
      <el-button class="new-chat-btn" type="primary" :icon="Plus" @click="handleNewConversation">
        新会话
      </el-button>
      <el-scrollbar class="conversation-list">
        <div
          v-for="conv in conversations"
          :key="conv.id"
          class="conversation-item"
          :class="{ active: conv.id === chat.conversationId.value }"
          @click="handleLoadConversation(conv.id)"
        >
          <el-icon><ChatDotRound /></el-icon>
          <span class="conv-title">{{ conv.title }}</span>
        </div>
        <div v-if="conversations.length === 0" class="no-conversations">暂无历史会话</div>
      </el-scrollbar>
    </aside>

    <!-- 右侧：主对话区 -->
    <main class="chat-main">
      <div class="chat-header">
        <span class="header-title">AI 助手</span>
        <span class="header-tip">LangChain4j + SSE 流式输出</span>
        <div class="header-user">
          <template v-if="user">
            <el-avatar :size="28" class="user-avatar">{{ (user.nickname || user.username)[0] }}</el-avatar>
            <span class="username">{{ user.nickname || user.username }}</span>
            <el-button link size="small" @click="handleLogout">退出</el-button>
          </template>
          <el-button v-else link size="small" @click="showLoginModal = true">登录</el-button>
        </div>
      </div>

      <el-scrollbar ref="scrollbarRef" class="message-list">
        <div class="message-container">
          <div v-if="chat.messages.length === 0" class="welcome">
            <el-icon class="welcome-icon"><MagicStick /></el-icon>
            <p class="welcome-title">有什么可以帮您？</p>
            <p class="welcome-sub">支持流式输出与工具调用实时展示</p>
          </div>

          <div v-for="msg in chat.messages" :key="msg.id" class="message-row" :class="msg.role">
            <el-avatar :size="36" :class="['avatar', msg.role]">
              <el-icon v-if="msg.role === 'assistant'"><MagicStick /></el-icon>
              <el-icon v-else><User /></el-icon>
            </el-avatar>

            <div class="bubble-wrapper">
              <!-- 文本气泡（工具调用集成在内部） -->
              <div class="bubble" :class="msg.role">
                <!-- 工具调用区块 -->
                <template v-if="msg.toolCalls.length">
                  <div v-for="(tool, idx) in msg.toolCalls" :key="idx" class="tool-inline" :class="tool.status">
                    <el-icon class="tool-icon">
                      <Loading v-if="tool.status === 'calling'" />
                      <CircleCheck v-else />
                    </el-icon>
                    <div class="tool-info">
                      <div class="tool-name">{{ tool.status === 'calling' ? '正在调用' : '已完成' }} · {{ tool.toolName }}</div>
                      <div class="tool-args">入参：{{ tool.arguments }}</div>
                      <div v-if="tool.result" class="tool-result">结果：{{ tool.result }}</div>
                    </div>
                  </div>
                  <div v-if="msg.content" class="tool-divider" />
                </template>
                <div v-if="msg.role === 'assistant'" v-html="renderMarkdown(msg.content)" class="markdown-body" />
                <span v-else>{{ msg.content }}</span>
                <span v-if="msg.streaming" class="typing-cursor">▍</span>
              </div>

              <!-- 复制按钮（仅 AI 消息，流式结束后显示） -->
              <div v-if="msg.role === 'assistant' && !msg.streaming && msg.content" class="copy-actions">
                <el-button
                  link
                  size="small"
                  class="copy-btn"
                  @click="copyMessage(msg.id, msg.content)"
                >
                  <el-icon><component :is="copiedIds.has(msg.id) ? Select : CopyDocument" /></el-icon>
                  {{ copiedIds.has(msg.id) ? '已复制' : '复制' }}
                </el-button>
              </div>
            </div>
          </div>

          <!-- 等待第一个 token 到达时的 loading 气泡 -->
          <div v-if="isWaiting" class="message-row assistant">
            <el-avatar :size="36" class="avatar assistant">
              <el-icon><MagicStick /></el-icon>
            </el-avatar>
            <div class="bubble assistant loading-bubble">
              <span class="dot" /><span class="dot" /><span class="dot" />
            </div>
          </div>
        </div>
      </el-scrollbar>

      <!-- 输入区 -->
      <div class="input-area">
        <el-input
          v-model="inputText"
          type="textarea"
          :rows="3"
          placeholder="输入消息，Enter 发送，Shift+Enter 换行"
          resize="none"
          @keydown.enter.exact.prevent="handleSend"
        />
        <div class="send-actions">
          <span class="input-tip">Enter 发送 · Shift+Enter 换行</span>
          <el-button
            v-if="chat.sending.value"
            type="danger"
            plain
            :icon="CircleClose"
            @click="chat.stopGenerating()"
          >
            停止生成
          </el-button>
          <el-button
            v-else
            type="primary"
            :icon="Promotion"
            :disabled="!inputText.trim()"
            @click="handleSend"
          >
            发送
          </el-button>
        </div>
      </div>
      <!-- 登录弹窗（游客点击"登录"时） -->
      <el-dialog v-model="showLoginModal" width="420px" :show-close="true" align-center>
      <LoginView dialog @success="() => { showLoginModal = false; loadConversations() }" @skip="showLoginModal = false" />
      </el-dialog>
    </main>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, computed, nextTick, onMounted, watch } from 'vue'
import { ElScrollbar } from 'element-plus'
import { Plus, ChatDotRound, MagicStick, User, Loading, CircleCheck, CircleClose, Promotion, CopyDocument, Select } from '@element-plus/icons-vue'
import MarkdownIt from 'markdown-it'
import { useChatStream } from '../composables/useChatStream'
import { useAuth } from '../composables/useAuth'
import LoginView from './LoginView.vue'

const md = new MarkdownIt({ breaks: true, html: false })
function renderMarkdown(text: string) {
  return md.render(text || '')
}

const chat = useChatStream()
const { user, logout } = useAuth()
const inputText = ref('')
const scrollbarRef = ref<InstanceType<typeof ElScrollbar>>()
const conversations = reactive<{ id: string; title: string }[]>([])
const showLoginModal = ref(false)
const copiedIds = reactive(new Set<string>())
const userScrolled = ref(false)

const isWaiting = computed(() => {
  if (!chat.sending.value) return false
  const last = chat.messages[chat.messages.length - 1]
  return !last || last.role === 'user'
})

watch(
  () => chat.messages.map(m => m.content + m.streaming),
  () => {
    const last = chat.messages[chat.messages.length - 1]
    if (last?.streaming) scrollToBottom()
  },
)

function copyMessage(id: string, content: string) {
  const doCopy = () => {
    copiedIds.add(id)
    setTimeout(() => copiedIds.delete(id), 2000)
  }
  if (navigator.clipboard && window.isSecureContext) {
    navigator.clipboard.writeText(content).then(doCopy)
  } else {
    // HTTP 环境回退：textarea + execCommand
    const ta = document.createElement('textarea')
    ta.value = content
    ta.style.cssText = 'position:fixed;opacity:0'
    document.body.appendChild(ta)
    ta.select()
    document.execCommand('copy')
    document.body.removeChild(ta)
    doCopy()
  }
}

function scrollToBottom() {
  if (userScrolled.value) return
  nextTick(() => scrollbarRef.value?.setScrollTop(999999))
}

async function loadConversations() {
  try {
    const res = await fetch('/api/chat/conversations', { credentials: 'include' })
    if (res.ok) conversations.splice(0, conversations.length, ...(await res.json()))
  } catch {
    // 游客未登录，忽略
  }
}

function handleNewConversation() {
  chat.startNewConversation()
}

async function handleLoadConversation(id: string) {
  await chat.loadConversation(id)
  scrollToBottom()
}

async function handleSend() {
  const text = inputText.value.trim()
  if (!text || chat.sending.value) return
  inputText.value = ''
  userScrolled.value = false
  await chat.sendMessage(
    text,
    (newId) => conversations.unshift({ id: newId, title: '新会话' }),
    (id, title) => { const c = conversations.find((c) => c.id === id); if (c) c.title = title },
  )
  scrollToBottom()
}

async function handleLogout() {
  await logout()
  conversations.splice(0, conversations.length)
  chat.startNewConversation()
}

onMounted(() => {
  loadConversations()
  nextTick(() => {
    const wrap = scrollbarRef.value?.wrapRef
    if (wrap) {
      wrap.addEventListener('scroll', () => {
        const atBottom = wrap.scrollHeight - wrap.scrollTop - wrap.clientHeight < 60
        userScrolled.value = !atBottom
      })
    }
  })
})
</script>

<style scoped>
.chat-layout { display: flex; height: 100%; background: #f7f7fb; overflow: hidden; }

/* 左侧栏 */
.sidebar { width: 260px; background: #1f2029; color: #fff; display: flex; flex-direction: column; padding: 16px 12px; flex-shrink: 0; }
.new-chat-btn { width: 100%; margin-bottom: 12px; }
.conversation-list { flex: 1; }
.conversation-item { display: flex; align-items: center; gap: 8px; padding: 10px 12px; border-radius: 8px; cursor: pointer; color: #c7c7d1; font-size: 14px; transition: background .2s; user-select: none; }
.conversation-item:hover { background: #2a2b36; }
.conversation-item.active { background: #363749; color: #fff; }
.conv-title { overflow: hidden; text-overflow: ellipsis; white-space: nowrap; flex: 1; }
.no-conversations { text-align: center; color: #666; font-size: 13px; padding: 20px; }

/* 右侧主区域 */
.chat-main { flex: 1; display: flex; flex-direction: column; overflow: hidden; }
.chat-header { display: flex; align-items: center; gap: 12px; padding: 14px 24px; background: #fff; border-bottom: 1px solid #ebeef5; flex-shrink: 0; }
.header-title { font-size: 16px; font-weight: 600; color: #303133; }
.header-tip { font-size: 12px; color: #909399; }
.header-user { margin-left: auto; display: flex; align-items: center; gap: 8px; flex-shrink: 0; }
.user-avatar { background: linear-gradient(135deg, #667eea, #764ba2); color: #fff; font-size: 13px; flex-shrink: 0; vertical-align: middle; }
.username { font-size: 13px; color: #606266; line-height: 1; }

.message-list { flex: 1; overflow: hidden; }
.message-container { padding: 24px 15%; min-height: 100%; }

/* 欢迎提示 */
.welcome { display: flex; flex-direction: column; align-items: center; justify-content: center; padding: 80px 0; }
.welcome-icon { font-size: 48px; margin-bottom: 16px; color: #667eea; }
.welcome-title { font-size: 20px; font-weight: 600; color: #303133; margin-bottom: 8px; }
.welcome-sub { font-size: 14px; color: #909399; }

/* 消息行 */
.message-row { display: flex; gap: 12px; margin-bottom: 24px; align-items: flex-start; }
.message-row.user { flex-direction: row-reverse; }
.avatar.assistant { background: linear-gradient(135deg, #667eea, #764ba2); }
.avatar.user { background: #dcdfe6; color: #606266; }

/* 气泡容器 */
.bubble-wrapper { max-width: 70%; }
.message-row.user .bubble-wrapper { display: flex; flex-direction: column; align-items: flex-end; }

/* 文本气泡 */
.bubble { padding: 12px 16px; border-radius: 16px; line-height: 1.7; font-size: 14px; word-break: break-word; position: relative; }
.bubble.user { background: linear-gradient(135deg, #667eea, #764ba2); color: #fff; border-bottom-right-radius: 4px; }
.bubble.assistant { background: #fff; color: #303133; border: 1px solid #ebeef5; border-bottom-left-radius: 4px; box-shadow: 0 1px 2px rgba(0,0,0,.04); }
.bubble.assistant :deep(.markdown-body pre) { background: #282c34; color: #eee; padding: 12px 16px; border-radius: 8px; overflow-x: auto; margin: 8px 0; font-size: 13px; }
.bubble.assistant :deep(.markdown-body code) { font-family: 'Fira Code', Consolas, monospace; }
.bubble.assistant :deep(.markdown-body p) { margin: 0 0 8px; }
.bubble.assistant :deep(.markdown-body p:last-child) { margin-bottom: 0; }
.bubble.assistant :deep(.markdown-body ul), .bubble.assistant :deep(.markdown-body ol) { padding-left: 20px; margin: 4px 0 8px; }
.bubble.assistant :deep(.markdown-body img) { max-width: 100%; height: auto; border-radius: 6px; display: block; margin: 8px 0; }
.bubble.assistant :deep(.markdown-body table) { border-collapse: collapse; width: 100%; margin: 8px 0; font-size: 13px; }
.bubble.assistant :deep(.markdown-body th), .bubble.assistant :deep(.markdown-body td) { border: 1px solid #dcdfe6; padding: 6px 12px; text-align: left; }
.bubble.assistant :deep(.markdown-body th) { background: #f5f7fa; font-weight: 600; }
.bubble.assistant :deep(.markdown-body tr:nth-child(even) td) { background: #fafafa; }

/* 打字机光标 */
.typing-cursor { display: inline-block; margin-left: 2px; animation: blink 1s step-start infinite; color: #667eea; }
@keyframes blink { 50% { opacity: 0; } }

/* 工具调用内嵌区块 */
.tool-inline { display: flex; gap: 8px; align-items: flex-start; padding: 6px 0; font-size: 13px; }
.tool-inline.calling .tool-icon { animation: spin 1s linear infinite; color: #e6a23c; }
.tool-inline.done .tool-icon { color: #67c23a; }
.tool-icon { margin-top: 2px; flex-shrink: 0; }
@keyframes spin { from { transform: rotate(0deg); } to { transform: rotate(360deg); } }
.tool-name { font-weight: 600; color: #303133; }
.tool-args, .tool-result { color: #909399; margin-top: 2px; font-size: 12px; word-break: break-all; }
.tool-result { color: #67c23a; }
.tool-divider { height: 1px; background: #ebeef5; margin: 8px 0; }

/* 复制按钮 */
.copy-actions { margin-top: 4px; }
.copy-btn { color: #909399 !important; font-size: 12px; padding: 2px 4px !important; }
.copy-btn:hover { color: #667eea !important; }

/* 输入区 */
.input-area { padding: 16px 15%; background: #fff; border-top: 1px solid #ebeef5; flex-shrink: 0; }
.send-actions { display: flex; justify-content: space-between; align-items: center; margin-top: 8px; }
.input-tip { font-size: 12px; color: #c0c4cc; }

/* loading 三点动画 */
.loading-bubble { display: flex; align-items: center; gap: 5px; padding: 14px 18px; }
.dot { width: 7px; height: 7px; border-radius: 50%; background: #c0c4cc; animation: bounce 1.2s infinite ease-in-out; }
.dot:nth-child(2) { animation-delay: .2s; }
.dot:nth-child(3) { animation-delay: .4s; }
@keyframes bounce { 0%, 80%, 100% { transform: scale(0.7); opacity: .5; } 40% { transform: scale(1); opacity: 1; } }
</style>
