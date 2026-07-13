<script setup lang="ts">
import { ref, watch, nextTick, onMounted } from 'vue'
import type { ChatMessage } from '@/types'
import MarkdownRenderer from './MarkdownRenderer.vue'
import { useChatStore } from '@/stores/chat'

const props = defineProps<{
  message: ChatMessage
  index: number
}>()

const chatStore = useChatStore()

const isCopied = ref(false)
const isConfirmingDelete = ref(false)

async function copyContent() {
  try {
    await navigator.clipboard.writeText(props.message.content)
    isCopied.value = true
    setTimeout(() => {
      isCopied.value = false
    }, 2000)
  } catch (err) {
    console.error('Failed to copy:', err)
  }
}

async function confirmDelete() {
  if (isConfirmingDelete.value) return
  isConfirmingDelete.value = true
  try {
    await chatStore.deleteMessage(props.index)
  } catch (err) {
    console.error('Failed to delete message:', err)
  } finally {
    isConfirmingDelete.value = false
  }
}

function formatTime(dateStr: string): string {
  const date = new Date(dateStr)
  return date.toLocaleTimeString('zh-CN', {
    hour: '2-digit',
    minute: '2-digit'
  })
}

const roleLabel = {
  user: '我',
  assistant: 'AI',
  system: '系统'
}

const roleIcon = {
  user: `<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="M20 21v-2a4 4 0 0 0-4-4H8a4 4 0 0 0-4 4v2"/><circle cx="12" cy="7" r="4"/></svg>`,
  assistant: `<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="M12 2L2 7l10 5 10-5-10-5z"/><path d="M2 17l10 5 10-5"/><path d="M2 12l10 5 10-5"/></svg>`
}
</script>

<template>
  <div class="message-bubble" :class="message.role">
    <div class="message-avatar">
      <div v-if="message.role === 'user'" class="avatar user-avatar">
        <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
          <path d="M20 21v-2a4 4 0 0 0-4-4H8a4 4 0 0 0-4 4v2"/>
          <circle cx="12" cy="7" r="4"/>
        </svg>
      </div>
      <div v-else class="avatar ai-avatar">
        <svg viewBox="0 0 24 24" fill="none">
          <path d="M12 2L2 7l10 5 10-5-10-5z" fill="currentColor" opacity="0.8"/>
          <path d="M2 17l10 5 10-5M2 12l10 5 10-5" stroke="currentColor" stroke-width="2"/>
        </svg>
      </div>
    </div>

    <div class="message-content">
      <div class="message-header">
        <span class="role-label">{{ roleLabel[message.role] }}</span>
        <span class="message-time">{{ formatTime(message.createdAt) }}</span>
      </div>

      <div class="message-body">
        <MarkdownRenderer
          v-if="message.role === 'assistant'"
          :content="message.content"
        />
        <pre v-else class="message-text">{{ message.content }}</pre>
      </div>

      <div v-if="(message.role === 'assistant' || message.role === 'user') && message.content" class="message-actions">
        <button class="action-btn" :class="{ copied: isCopied }" @click="copyContent" title="复制">
          <svg v-if="!isCopied" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
            <rect x="9" y="9" width="13" height="13" rx="2" ry="2"/>
            <path d="M5 15H4a2 2 0 0 1-2-2V4a2 2 0 0 1 2-2h9a2 2 0 0 1 2 2v1"/>
          </svg>
          <svg v-else viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
            <polyline points="20 6 9 17 4 12"/>
          </svg>
          <span>{{ isCopied ? '已复制' : '复制' }}</span>
        </button>
        <button
          v-if="message.role === 'user'"
          class="action-btn delete-btn"
          :class="{ confirming: isConfirmingDelete }"
          :disabled="isConfirmingDelete"
          @click="confirmDelete"
          title="删除这一对问答"
        >
          <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
            <polyline points="3 6 5 6 21 6"/>
            <path d="M19 6l-1 14a2 2 0 0 1-2 2H8a2 2 0 0 1-2-2L5 6"/>
            <path d="M10 11v6M14 11v6"/>
            <path d="M9 6V4a2 2 0 0 1 2-2h2a2 2 0 0 1 2 2v2"/>
          </svg>
          <span>{{ isConfirmingDelete ? '删除中…' : '删除' }}</span>
        </button>
      </div>

      <div v-if="message.totalTokens" class="message-meta">
        <span>Tokens: {{ message.totalTokens }}</span>
      </div>
    </div>
  </div>
</template>

<style scoped>
.message-bubble {
  display: flex;
  gap: var(--space-md);
  max-width: 100%;
}

.message-bubble.user {
  flex-direction: row-reverse;
}

.message-avatar {
  flex-shrink: 0;
}

.avatar {
  width: 36px;
  height: 36px;
  border-radius: var(--radius-full);
  display: flex;
  align-items: center;
  justify-content: center;
}

.user-avatar {
  background: linear-gradient(135deg, var(--color-primary) 0%, #8b5cf6 100%);
  color: white;
}

.ai-avatar {
  background: linear-gradient(135deg, #0f172a 0%, #1e293b 100%);
  color: white;
}

.avatar svg {
  width: 18px;
  height: 18px;
}

.message-content {
  flex: 1;
  min-width: 0;
}

.message-header {
  display: flex;
  align-items: center;
  gap: var(--space-sm);
  margin-bottom: var(--space-xs);
}

.message-bubble.user .message-header {
  flex-direction: row-reverse;
}

.role-label {
  font-size: var(--text-xs);
  font-weight: 600;
  color: var(--color-text-secondary);
}

.message-time {
  font-size: var(--text-xs);
  color: var(--color-text-tertiary);
}

.message-body {
  padding: var(--space-md);
  border-radius: var(--radius-xl);
  word-wrap: break-word;
  overflow-wrap: break-word;
}

.message-bubble.user .message-body {
  background: var(--color-user-message);
  border-bottom-right-radius: var(--radius-sm);
}

.message-bubble.assistant .message-body {
  background: var(--color-bg-secondary);
  border-bottom-left-radius: var(--radius-sm);
}

.message-bubble.system .message-body {
  background: var(--color-bg-tertiary);
  font-size: var(--text-sm);
  color: var(--color-text-secondary);
}

.message-text {
  font-family: inherit;
  font-size: var(--text-base);
  line-height: 1.6;
  white-space: pre-wrap;
  margin: 0;
  background: none;
  padding: 0;
}

.message-actions {
  display: flex;
  gap: var(--space-sm);
  margin-top: var(--space-sm);
  opacity: 0;
  transition: opacity var(--transition-fast);
}

.message-bubble:hover .message-actions {
  opacity: 1;
}

.message-bubble.user .message-actions {
  justify-content: flex-end;
}

.action-btn {
  display: flex;
  align-items: center;
  gap: var(--space-xs);
  padding: var(--space-xs) var(--space-sm);
  font-size: var(--text-xs);
  color: var(--color-text-secondary);
  background: var(--color-bg);
  border-radius: var(--radius-sm);
  transition: all var(--transition-fast);
}

.action-btn:hover {
  color: var(--color-text);
  background: var(--color-bg-tertiary);
}

.action-btn.copied {
  color: var(--color-success);
}

.action-btn svg {
  width: 14px;
  height: 14px;
}

.action-btn.delete-btn:hover {
  color: #ef4444;
  background: rgba(239, 68, 68, 0.08);
}

.action-btn.delete-btn.confirming {
  color: var(--color-text-tertiary);
  pointer-events: none;
}

.message-meta {
  margin-top: var(--space-xs);
  font-size: var(--text-xs);
  color: var(--color-text-tertiary);
}

.message-bubble.user .message-meta {
  text-align: right;
}
</style>
