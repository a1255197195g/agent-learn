<script setup lang="ts">
import { ref, computed, watch, nextTick, onMounted } from 'vue'
import { useConversationStore } from '@/stores/conversation'
import { useChatStore } from '@/stores/chat'
import { useAuthStore } from '@/stores/auth'
import MessageBubble from '@/components/chat/MessageBubble.vue'
import ChatInput from '@/components/chat/ChatInput.vue'
import ChatSidebar from '@/components/chat/ChatSidebar.vue'

const conversationStore = useConversationStore()
const chatStore = useChatStore()
const authStore = useAuthStore()

const messagesContainer = ref<HTMLElement | null>(null)
const isSidebarOpen = ref(true)

const hasMessages = computed(() => chatStore.messages.length > 0)

const modelOptions = [
  { value: 'gpt-3.5-turbo', label: 'GPT-3.5', provider: 'OpenAI' },
  { value: 'gpt-4', label: 'GPT-4', provider: 'OpenAI' },
  { value: 'gpt-4-turbo', label: 'GPT-4 Turbo', provider: 'OpenAI' },
  { value: 'claude-3-sonnet', label: 'Claude 3 Sonnet', provider: 'Anthropic' },
  { value: 'claude-3.5-sonnet', label: 'Claude 3.5 Sonnet', provider: 'Anthropic' },
  { value: 'qwen-turbo', label: '通义千问 Turbo', provider: '通义' },
  { value: 'qwen-plus', label: '通义千问 Plus', provider: '通义' }
]

const currentModelLabel = computed(() => {
  const option = modelOptions.find(opt => opt.value === chatStore.currentModel)
  return option ? option.label : chatStore.currentModel
})

watch(
  () => chatStore.messages,
  async () => {
    await nextTick()
    if (messagesContainer.value) {
      messagesContainer.value.scrollTop = messagesContainer.value.scrollHeight
    }
  },
  { deep: true }
)

function handleSend(content: string) {
  chatStore.sendMessage(content)
}

function handleStop() {
  chatStore.stopStreaming()
}

function handleModelChange(model: string) {
  chatStore.setModel(model)
}

function handleTemperatureChange(temp: number) {
  chatStore.setTemperature(temp)
}

function handleMaxTokensChange(tokens: number) {
  chatStore.setMaxTokens(tokens)
}

function toggleSidebar() {
  isSidebarOpen.value = !isSidebarOpen.value
}

onMounted(() => {
  conversationStore.fetchConversations()
})
</script>

<template>
  <div class="chat-page">
    <ChatSidebar
      :is-open="isSidebarOpen"
      @close="isSidebarOpen = false"
    />

    <div class="chat-main" :class="{ 'sidebar-open': isSidebarOpen }">
      <header class="chat-header">
        <button class="toggle-sidebar-btn" @click="toggleSidebar">
          <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
            <path d="M3 12h18M3 6h18M3 18h18" />
          </svg>
        </button>

        <div class="header-title">
          <h2>{{ conversationStore.currentConversation?.title || '新对话' }}</h2>
        </div>

        <div class="header-controls">
          <div v-if="authStore.isDemoMode" class="demo-badge">
            <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
              <polygon points="5 3 19 12 5 21 5 3"/>
            </svg>
            Demo
          </div>
          <div class="model-selector">
            <select
              :value="chatStore.currentModel"
              @change="handleModelChange(($event.target as HTMLSelectElement).value)"
              class="model-select"
            >
              <optgroup v-for="provider in ['OpenAI', 'Anthropic', '通义']" :key="provider" :label="provider">
                <option
                  v-for="opt in modelOptions.filter(o => o.provider === provider)"
                  :key="opt.value"
                  :value="opt.value"
                >
                  {{ opt.label }}
                </option>
              </optgroup>
            </select>
          </div>
        </div>
      </header>

      <div ref="messagesContainer" class="messages-container">
        <div v-if="!hasMessages" class="empty-state">
          <div class="empty-icon">
            <svg viewBox="0 0 24 24" fill="none">
              <path d="M21 15a2 2 0 0 1-2 2H7l-4 4V5a2 2 0 0 1 2-2h14a2 2 0 0 1 2 2z" stroke="currentColor" stroke-width="2" fill="none"/>
            </svg>
          </div>
          <h3 class="empty-title">开始新对话</h3>
          <p class="empty-desc">选择模型，发送消息开始对话</p>
          <div class="quick-models">
            <button
              v-for="opt in modelOptions.slice(0, 3)"
              :key="opt.value"
              class="quick-model-btn"
              @click="handleModelChange(opt.value)"
            >
              {{ opt.label }}
            </button>
          </div>
        </div>

        <div v-else class="messages-list">
          <MessageBubble
            v-for="(message, index) in chatStore.messages"
            :key="index"
            :message="message"
          />
        </div>
      </div>

      <div class="input-container">
        <ChatInput
          :value="chatStore.inputValue"
          :is-streaming="chatStore.isStreaming"
          :is-loading="chatStore.isLoading"
          :temperature="chatStore.temperature"
          :max-tokens="chatStore.maxTokens"
          @update:value="chatStore.setInputValue"
          @send="handleSend"
          @stop="handleStop"
          @temperature-change="handleTemperatureChange"
          @max-tokens-change="handleMaxTokensChange"
        />
      </div>
    </div>
  </div>
</template>

<style scoped>
.chat-page {
  display: flex;
  height: 100%;
  background: var(--color-bg);
}

.chat-main {
  flex: 1;
  display: flex;
  flex-direction: column;
  min-width: 0;
  transition: margin-left var(--transition-base);
}

.chat-header {
  display: flex;
  align-items: center;
  gap: var(--space-md);
  height: var(--header-height);
  padding: 0 var(--space-lg);
  border-bottom: 1px solid var(--color-border);
  background: var(--color-bg);
}

.toggle-sidebar-btn {
  display: none;
  width: 40px;
  height: 40px;
  align-items: center;
  justify-content: center;
  border-radius: var(--radius-md);
  color: var(--color-text-secondary);
  transition: all var(--transition-fast);
}

.toggle-sidebar-btn:hover {
  background: var(--color-bg-secondary);
  color: var(--color-text);
}

.toggle-sidebar-btn svg {
  width: 20px;
  height: 20px;
}

.header-title {
  flex: 1;
  min-width: 0;
}

.header-title h2 {
  font-size: var(--text-base);
  font-weight: 600;
  color: var(--color-text);
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.header-controls {
  display: flex;
  align-items: center;
  gap: var(--space-md);
}

.model-selector {
  position: relative;
}

.model-select {
  appearance: none;
  height: 36px;
  padding: 0 var(--space-xl) 0 var(--space-md);
  font-size: var(--text-sm);
  font-weight: 500;
  color: var(--color-text);
  background: var(--color-bg-secondary);
  border: 1px solid var(--color-border);
  border-radius: var(--radius-md);
  cursor: pointer;
  transition: all var(--transition-fast);
  background-image: url("data:image/svg+xml,%3Csvg xmlns='http://www.w3.org/2000/svg' width='12' height='12' viewBox='0 0 24 24' fill='none' stroke='%236b7280' stroke-width='2'%3E%3Cpath d='M6 9l6 6 6-6'/%3E%3C/svg%3E");
  background-repeat: no-repeat;
  background-position: right 10px center;
}

.model-select:hover {
  border-color: var(--color-primary);
}

.model-select:focus {
  outline: none;
  border-color: var(--color-primary);
  box-shadow: 0 0 0 3px rgba(37, 99, 235, 0.1);
}

.demo-badge {
  display: flex;
  align-items: center;
  gap: var(--space-xs);
  padding: var(--space-xs) var(--space-sm);
  font-size: var(--text-xs);
  font-weight: 600;
  color: #f59e0b;
  background: rgba(245, 158, 11, 0.1);
  border-radius: var(--radius-full);
}

.demo-badge svg {
  width: 12px;
  height: 12px;
}

.messages-container {
  flex: 1;
  overflow-y: auto;
  padding: var(--space-lg);
}

.empty-state {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  height: 100%;
  text-align: center;
}

.empty-icon {
  width: 80px;
  height: 80px;
  margin-bottom: var(--space-lg);
  color: var(--color-text-tertiary);
  opacity: 0.5;
}

.empty-icon svg {
  width: 100%;
  height: 100%;
}

.empty-title {
  font-size: var(--text-xl);
  font-weight: 600;
  color: var(--color-text);
  margin-bottom: var(--space-sm);
}

.empty-desc {
  font-size: var(--text-base);
  color: var(--color-text-secondary);
  margin-bottom: var(--space-xl);
}

.quick-models {
  display: flex;
  gap: var(--space-sm);
  flex-wrap: wrap;
  justify-content: center;
}

.quick-model-btn {
  padding: var(--space-sm) var(--space-md);
  font-size: var(--text-sm);
  font-weight: 500;
  color: var(--color-text);
  background: var(--color-bg-secondary);
  border: 1px solid var(--color-border);
  border-radius: var(--radius-full);
  transition: all var(--transition-fast);
}

.quick-model-btn:hover {
  background: var(--color-primary);
  color: white;
  border-color: var(--color-primary);
}

.messages-list {
  display: flex;
  flex-direction: column;
  gap: var(--space-lg);
  max-width: 800px;
  margin: 0 auto;
}

.input-container {
  padding: var(--space-md) var(--space-lg) var(--space-lg);
  border-top: 1px solid var(--color-border);
  background: var(--color-bg);
}

@media (max-width: 768px) {
  .toggle-sidebar-btn {
    display: flex;
  }

  .chat-main.sidebar-open {
    display: none;
  }
}
</style>
