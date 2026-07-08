<script setup lang="ts">
import { ref, watch, nextTick } from 'vue'

const props = defineProps<{
  value: string
  isStreaming: boolean
  isLoading: boolean
  temperature: number
  maxTokens: number
}>()

const emit = defineEmits<{
  'update:value': [value: string]
  send: [content: string]
  stop: []
  'temperature-change': [temp: number]
  'max-tokens-change': [tokens: number]
}>()

const inputRef = ref<HTMLTextAreaElement | null>(null)
const localValue = ref(props.value)
const showSettings = ref(false)

watch(
  () => props.value,
  (newVal) => {
    localValue.value = newVal
  }
)

function handleInput(e: Event) {
  const target = e.target as HTMLTextAreaElement
  localValue.value = target.value
  emit('update:value', target.value)
  autoResize()
}

function handleKeydown(e: KeyboardEvent) {
  if (e.key === 'Enter' && !e.shiftKey) {
    e.preventDefault()
    handleSend()
  }
}

function handleSend() {
  if (!localValue.value.trim() || props.isStreaming) return
  emit('send', localValue.value.trim())
}

function handleStop() {
  emit('stop')
}

function autoResize() {
  nextTick(() => {
    if (inputRef.value) {
      inputRef.value.style.height = 'auto'
      inputRef.value.style.height = Math.min(inputRef.value.scrollHeight, 200) + 'px'
    }
  })
}

function handleTemperatureChange(e: Event) {
  const target = e.target as HTMLInputElement
  emit('temperature-change', parseFloat(target.value))
}

function handleMaxTokensChange(e: Event) {
  const target = e.target as HTMLInputElement
  emit('max-tokens-change', parseInt(target.value))
}
</script>

<template>
  <div class="chat-input-container">
    <div class="input-wrapper">
      <textarea
        ref="inputRef"
        :value="localValue"
        class="input-textarea"
        placeholder="输入消息... (Shift + Enter 换行)"
        rows="1"
        @input="handleInput"
        @keydown="handleKeydown"
        :disabled="isStreaming"
      ></textarea>

      <div class="input-actions">
        <button
          v-if="isStreaming"
          class="stop-btn"
          @click="handleStop"
          title="停止生成"
        >
          <svg viewBox="0 0 24 24" fill="currentColor">
            <rect x="6" y="6" width="12" height="12" rx="2"/>
          </svg>
        </button>
        <button
          v-else
          class="send-btn"
          :disabled="!localValue.trim() || isLoading"
          @click="handleSend"
        >
          <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
            <path d="M22 2L11 13M22 2l-7 20-4-9-9-4 20-7z"/>
          </svg>
        </button>
      </div>
    </div>

    <div class="input-footer">
      <div class="params-section">
        <button
          class="params-toggle"
          :class="{ active: showSettings }"
          @click="showSettings = !showSettings"
        >
          <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
            <circle cx="12" cy="12" r="3"/>
            <path d="M19.4 15a1.65 1.65 0 0 0 .33 1.82l.06.06a2 2 0 0 1 0 2.83 2 2 0 0 1-2.83 0l-.06-.06a1.65 1.65 0 0 0-1.82-.33 1.65 1.65 0 0 0-1 1.51V21a2 2 0 0 1-2 2 2 2 0 0 1-2-2v-.09A1.65 1.65 0 0 0 9 19.4a1.65 1.65 0 0 0-1.82.33l-.06.06a2 2 0 0 1-2.83 0 2 2 0 0 1 0-2.83l.06-.06a1.65 1.65 0 0 0 .33-1.82 1.65 1.65 0 0 0-1.51-1H3a2 2 0 0 1-2-2 2 2 0 0 1 2-2h.09A1.65 1.65 0 0 0 4.6 9a1.65 1.65 0 0 0-.33-1.82l-.06-.06a2 2 0 0 1 0-2.83 2 2 0 0 1 2.83 0l.06.06a1.65 1.65 0 0 0 1.82.33H9a1.65 1.65 0 0 0 1-1.51V3a2 2 0 0 1 2-2 2 2 0 0 1 2 2v.09a1.65 1.65 0 0 0 1 1.51 1.65 1.65 0 0 0 1.82-.33l.06-.06a2 2 0 0 1 2.83 0 2 2 0 0 1 0 2.83l-.06.06a1.65 1.65 0 0 0-.33 1.82V9a1.65 1.65 0 0 0 1.51 1H21a2 2 0 0 1 2 2 2 2 0 0 1-2 2h-.09a1.65 1.65 0 0 0-1.51 1z"/>
          </svg>
          参数
        </button>

        <div v-if="showSettings" class="params-panel">
          <div class="param-item">
            <label class="param-label">
              Temperature
              <span class="param-value">{{ temperature.toFixed(1) }}</span>
            </label>
            <input
              type="range"
              :value="temperature"
              min="0"
              max="2"
              step="0.1"
              class="param-slider"
              @input="handleTemperatureChange"
            />
            <div class="param-hints">
              <span>精确</span>
              <span>创意</span>
            </div>
          </div>

          <div class="param-item">
            <label class="param-label">
              Max Tokens
              <span class="param-value">{{ maxTokens }}</span>
            </label>
            <input
              type="range"
              :value="maxTokens"
              min="256"
              max="8192"
              step="256"
              class="param-slider"
              @input="handleMaxTokensChange"
            />
            <div class="param-hints">
              <span>256</span>
              <span>8192</span>
            </div>
          </div>
        </div>
      </div>

      <div class="input-hint">
        <kbd>Enter</kbd> 发送 · <kbd>Shift</kbd> + <kbd>Enter</kbd> 换行
      </div>
    </div>
  </div>
</template>

<style scoped>
.chat-input-container {
  max-width: 800px;
  margin: 0 auto;
}

.input-wrapper {
  display: flex;
  align-items: flex-end;
  gap: var(--space-sm);
  padding: var(--space-sm);
  background: var(--color-bg-secondary);
  border: 1px solid var(--color-border);
  border-radius: var(--radius-xl);
  transition: all var(--transition-fast);
}

.input-wrapper:focus-within {
  border-color: var(--color-primary);
  box-shadow: 0 0 0 3px rgba(37, 99, 235, 0.1);
}

.input-textarea {
  flex: 1;
  min-height: 24px;
  max-height: 200px;
  padding: var(--space-sm) var(--space-md);
  font-size: var(--text-base);
  line-height: 1.5;
  color: var(--color-text);
  background: transparent;
  border: none;
  resize: none;
  overflow-y: auto;
}

.input-textarea:focus {
  outline: none;
}

.input-textarea::placeholder {
  color: var(--color-text-tertiary);
}

.input-textarea:disabled {
  opacity: 0.6;
  cursor: not-allowed;
}

.input-actions {
  display: flex;
  gap: var(--space-xs);
  padding-bottom: var(--space-xs);
}

.send-btn,
.stop-btn {
  width: 40px;
  height: 40px;
  display: flex;
  align-items: center;
  justify-content: center;
  border-radius: var(--radius-md);
  transition: all var(--transition-fast);
}

.send-btn {
  background: var(--color-primary);
  color: white;
}

.send-btn:hover:not(:disabled) {
  background: var(--color-primary-hover);
  transform: scale(1.05);
}

.send-btn:disabled {
  opacity: 0.5;
  cursor: not-allowed;
}

.stop-btn {
  background: var(--color-error);
  color: white;
  animation: pulse 1.5s infinite;
}

.stop-btn:hover {
  transform: scale(1.05);
}

.send-btn svg,
.stop-btn svg {
  width: 20px;
  height: 20px;
}

@keyframes pulse {
  0%, 100% {
    opacity: 1;
  }
  50% {
    opacity: 0.7;
  }
}

.input-footer {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-top: var(--space-sm);
  padding: 0 var(--space-md);
}

.params-section {
  position: relative;
}

.params-toggle {
  display: flex;
  align-items: center;
  gap: var(--space-xs);
  padding: var(--space-xs) var(--space-sm);
  font-size: var(--text-xs);
  color: var(--color-text-secondary);
  border-radius: var(--radius-sm);
  transition: all var(--transition-fast);
}

.params-toggle:hover,
.params-toggle.active {
  background: var(--color-bg-secondary);
  color: var(--color-text);
}

.params-toggle svg {
  width: 16px;
  height: 16px;
}

.params-panel {
  position: absolute;
  bottom: 100%;
  left: 0;
  margin-bottom: var(--space-sm);
  padding: var(--space-md);
  background: var(--color-bg);
  border: 1px solid var(--color-border);
  border-radius: var(--radius-lg);
  box-shadow: var(--shadow-lg);
  min-width: 280px;
}

.param-item {
  margin-bottom: var(--space-md);
}

.param-item:last-child {
  margin-bottom: 0;
}

.param-label {
  display: flex;
  justify-content: space-between;
  font-size: var(--text-sm);
  font-weight: 500;
  color: var(--color-text);
  margin-bottom: var(--space-xs);
}

.param-value {
  color: var(--color-primary);
  font-weight: 600;
}

.param-slider {
  width: 100%;
  height: 4px;
  appearance: none;
  background: var(--color-border);
  border-radius: var(--radius-full);
  cursor: pointer;
}

.param-slider::-webkit-slider-thumb {
  appearance: none;
  width: 16px;
  height: 16px;
  background: var(--color-primary);
  border-radius: var(--radius-full);
  cursor: pointer;
  transition: transform var(--transition-fast);
}

.param-slider::-webkit-slider-thumb:hover {
  transform: scale(1.2);
}

.param-hints {
  display: flex;
  justify-content: space-between;
  margin-top: var(--space-xs);
  font-size: var(--text-xs);
  color: var(--color-text-tertiary);
}

.input-hint {
  font-size: var(--text-xs);
  color: var(--color-text-tertiary);
}

.input-hint kbd {
  display: inline-block;
  padding: 2px 6px;
  font-family: inherit;
  font-size: 11px;
  background: var(--color-bg-secondary);
  border: 1px solid var(--color-border);
  border-radius: var(--radius-sm);
  margin: 0 2px;
}
</style>
