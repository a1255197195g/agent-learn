<script setup lang="ts">
import { ref, computed, onMounted } from 'vue'
import { useConversationStore } from '@/stores/conversation'
import { useChatStore } from '@/stores/chat'

const props = defineProps<{
  isOpen: boolean
}>()

const emit = defineEmits<{
  close: []
}>()

const conversationStore = useConversationStore()
const chatStore = useChatStore()

const searchQuery = ref('')
const showNewChat = ref(false)

const pinnedConversations = computed(() => conversationStore.pinnedConversations)
const unpinnedConversations = computed(() => conversationStore.unpinnedConversations)

async function handleSelectConversation(conversation: any) {
  conversationStore.selectConversation(conversation)
  chatStore.clearMessages()
  emit('close')
}

async function handleNewConversation() {
  conversationStore.selectConversation(null)
  chatStore.clearMessages()
  showNewChat.value = false
  emit('close')
}

async function handleDeleteConversation(e: Event, id: string) {
  e.stopPropagation()
  if (confirm('确定要删除这个对话吗？')) {
    await conversationStore.deleteConversation(id)
  }
}

async function handleTogglePin(e: Event, conversation: any) {
  e.stopPropagation()
  await conversationStore.updateConversation(conversation.id, {
    isPinned: !conversation.isPinned
  })
}

function formatTime(dateStr: string): string {
  const date = new Date(dateStr)
  const now = new Date()
  const diff = now.getTime() - date.getTime()
  const days = Math.floor(diff / (1000 * 60 * 60 * 24))

  if (days === 0) {
    return date.toLocaleTimeString('zh-CN', { hour: '2-digit', minute: '2-digit' })
  } else if (days === 1) {
    return '昨天'
  } else if (days < 7) {
    return `${days}天前`
  } else {
    return date.toLocaleDateString('zh-CN', { month: 'short', day: 'numeric' })
  }
}

function truncateText(text: string, maxLength: number = 30): string {
  if (!text) return ''
  return text.length > maxLength ? text.slice(0, maxLength) + '...' : text
}

onMounted(() => {
  conversationStore.fetchConversations()
})
</script>

<template>
  <Transition name="sidebar">
    <aside v-if="isOpen" class="sidebar">
      <div class="sidebar-header">
        <button class="new-chat-btn" @click="handleNewConversation">
          <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
            <path d="M12 5v14M5 12h14" />
          </svg>
          新对话
        </button>
        <button class="close-btn" @click="emit('close')">
          <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
            <path d="M18 6L6 18M6 6l12 12" />
          </svg>
        </button>
      </div>

      <div class="search-container">
        <svg class="search-icon" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
          <circle cx="11" cy="11" r="8" />
          <path d="M21 21l-4.35-4.35" />
        </svg>
        <input
          v-model="searchQuery"
          type="text"
          class="search-input"
          placeholder="搜索对话..."
        />
      </div>

      <div class="conversations-list">
        <div v-if="pinnedConversations.length > 0" class="conversation-group">
          <div class="group-title">置顶</div>
          <div
            v-for="conv in pinnedConversations"
            :key="conv.id"
            class="conversation-item"
            :class="{ active: conversationStore.currentConversation?.id === conv.id }"
            @click="handleSelectConversation(conv)"
          >
            <div class="conversation-content">
              <div class="conversation-title">{{ conv.title }}</div>
              <div class="conversation-meta">
                <span class="conversation-model">{{ conv.currentModel }}</span>
                <span class="conversation-time">{{ formatTime(conv.updatedAt) }}</span>
              </div>
            </div>
            <div class="conversation-actions">
              <button class="action-btn" @click="handleTogglePin($event, conv)" title="取消置顶">
                <svg viewBox="0 0 24 24" fill="currentColor">
                  <path d="M16 12V4h1V2H7v2h1v8l-2 2v2h5.2v6h1.6v-6H18v-2l-2-2z"/>
                </svg>
              </button>
              <button class="action-btn delete" @click="handleDeleteConversation($event, conv.id)" title="删除">
                <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
                  <path d="M3 6h18M19 6v14a2 2 0 01-2 2H7a2 2 0 01-2-2V6M8 6V4a2 2 0 012-2h4a2 2 0 012 2v2"/>
                </svg>
              </button>
            </div>
          </div>
        </div>

        <div class="conversation-group">
          <div v-if="pinnedConversations.length > 0" class="group-title">全部对话</div>
          <div
            v-for="conv in unpinnedConversations"
            :key="conv.id"
            class="conversation-item"
            :class="{ active: conversationStore.currentConversation?.id === conv.id }"
            @click="handleSelectConversation(conv)"
          >
            <div class="conversation-content">
              <div class="conversation-title">{{ conv.title }}</div>
              <div class="conversation-preview">{{ truncateText(conv.lastMessage) }}</div>
              <div class="conversation-meta">
                <span class="conversation-model">{{ conv.currentModel }}</span>
                <span class="conversation-time">{{ formatTime(conv.updatedAt) }}</span>
              </div>
            </div>
            <div class="conversation-actions">
              <button class="action-btn" @click="handleTogglePin($event, conv)" title="置顶">
                <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
                  <path d="M16 12V4h1V2H7v2h1v8l-2 2v2h5.2v6h1.6v-6H18v-2l-2-2z"/>
                </svg>
              </button>
              <button class="action-btn delete" @click="handleDeleteConversation($event, conv.id)" title="删除">
                <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
                  <path d="M3 6h18M19 6v14a2 2 0 01-2 2H7a2 2 0 01-2-2V6M8 6V4a2 2 0 012-2h4a2 2 0 012 2v2"/>
                </svg>
              </button>
            </div>
          </div>
        </div>

        <div v-if="conversationStore.conversations.length === 0" class="empty-conversations">
          <p>暂无对话记录</p>
        </div>
      </div>
    </aside>
  </Transition>

  <Transition name="overlay">
    <div v-if="isOpen" class="sidebar-overlay" @click="emit('close')"></div>
  </Transition>
</template>

<style scoped>
.sidebar {
  width: var(--sidebar-width);
  height: 100%;
  display: flex;
  flex-direction: column;
  background: var(--color-bg-secondary);
  border-right: 1px solid var(--color-border);
  position: relative;
  z-index: 50;
}

.sidebar-header {
  display: flex;
  align-items: center;
  gap: var(--space-sm);
  padding: var(--space-md);
  border-bottom: 1px solid var(--color-border);
}

.new-chat-btn {
  flex: 1;
  display: flex;
  align-items: center;
  justify-content: center;
  gap: var(--space-sm);
  height: 40px;
  font-size: var(--text-sm);
  font-weight: 500;
  color: white;
  background: var(--color-primary);
  border-radius: var(--radius-md);
  transition: all var(--transition-fast);
}

.new-chat-btn:hover {
  background: var(--color-primary-hover);
}

.new-chat-btn svg {
  width: 18px;
  height: 18px;
}

.close-btn {
  width: 40px;
  height: 40px;
  display: flex;
  align-items: center;
  justify-content: center;
  border-radius: var(--radius-md);
  color: var(--color-text-secondary);
  transition: all var(--transition-fast);
}

.close-btn:hover {
  background: var(--color-bg-tertiary);
  color: var(--color-text);
}

.close-btn svg {
  width: 20px;
  height: 20px;
}

.search-container {
  position: relative;
  padding: var(--space-md);
}

.search-icon {
  position: absolute;
  left: calc(var(--space-md) + 12px);
  top: 50%;
  transform: translateY(-50%);
  width: 16px;
  height: 16px;
  color: var(--color-text-tertiary);
  pointer-events: none;
}

.search-input {
  width: 100%;
  height: 40px;
  padding: 0 var(--space-md) 0 40px;
  font-size: var(--text-sm);
  color: var(--color-text);
  background: var(--color-bg);
  border: 1px solid var(--color-border);
  border-radius: var(--radius-md);
  transition: all var(--transition-fast);
}

.search-input:focus {
  outline: none;
  border-color: var(--color-primary);
  box-shadow: 0 0 0 3px rgba(37, 99, 235, 0.1);
}

.search-input::placeholder {
  color: var(--color-text-tertiary);
}

.conversations-list {
  flex: 1;
  overflow-y: auto;
  padding: 0 var(--space-sm);
}

.conversation-group {
  margin-bottom: var(--space-md);
}

.group-title {
  padding: var(--space-sm) var(--space-sm);
  font-size: var(--text-xs);
  font-weight: 600;
  color: var(--color-text-tertiary);
  text-transform: uppercase;
  letter-spacing: 0.5px;
}

.conversation-item {
  display: flex;
  align-items: center;
  padding: var(--space-sm) var(--space-sm);
  border-radius: var(--radius-md);
  cursor: pointer;
  transition: all var(--transition-fast);
}

.conversation-item:hover {
  background: var(--color-bg-tertiary);
}

.conversation-item.active {
  background: var(--color-primary-light);
}

.conversation-content {
  flex: 1;
  min-width: 0;
}

.conversation-title {
  font-size: var(--text-sm);
  font-weight: 500;
  color: var(--color-text);
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.conversation-preview {
  font-size: var(--text-xs);
  color: var(--color-text-tertiary);
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
  margin-top: 2px;
}

.conversation-meta {
  display: flex;
  gap: var(--space-sm);
  margin-top: 4px;
}

.conversation-model,
.conversation-time {
  font-size: var(--text-xs);
  color: var(--color-text-tertiary);
}

.conversation-actions {
  display: flex;
  gap: 4px;
  opacity: 0;
  transition: opacity var(--transition-fast);
}

.conversation-item:hover .conversation-actions {
  opacity: 1;
}

.action-btn {
  width: 28px;
  height: 28px;
  display: flex;
  align-items: center;
  justify-content: center;
  border-radius: var(--radius-sm);
  color: var(--color-text-secondary);
  transition: all var(--transition-fast);
}

.action-btn:hover {
  background: var(--color-bg);
  color: var(--color-text);
}

.action-btn.delete:hover {
  color: var(--color-error);
}

.action-btn svg {
  width: 16px;
  height: 16px;
}

.empty-conversations {
  padding: var(--space-xl);
  text-align: center;
  color: var(--color-text-tertiary);
}

.sidebar-overlay {
  display: none;
}

.sidebar-enter-active,
.sidebar-leave-active {
  transition: transform 0.3s ease;
}

.sidebar-enter-from,
.sidebar-leave-to {
  transform: translateX(-100%);
}

.overlay-enter-active,
.overlay-leave-active {
  transition: opacity 0.3s ease;
}

.overlay-enter-from,
.overlay-leave-to {
  opacity: 0;
}

@media (max-width: 768px) {
  .sidebar {
    position: fixed;
    left: 0;
    top: 0;
    z-index: 200;
    box-shadow: var(--shadow-lg);
  }

  .close-btn {
    display: flex;
  }

  .sidebar-overlay {
    display: block;
    position: fixed;
    inset: 0;
    background: rgba(0, 0, 0, 0.5);
    z-index: 150;
  }
}
</style>
