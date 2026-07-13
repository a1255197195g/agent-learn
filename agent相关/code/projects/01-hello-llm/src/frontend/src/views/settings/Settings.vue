<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { useSettingsStore } from '@/stores/settings'
import { MODEL_OPTIONS, type ModelOption } from '@/types'

const settingsStore = useSettingsStore()

const activeTab = ref('basic')
const isSaving = ref(false)
const saveMessage = ref('')

const form = ref({
  defaultModel: 'gpt-3.5-turbo',
  defaultTemperature: 0.7,
  defaultMaxTokens: 2048,
  openaiApiKey: '',
  anthropicApiKey: '',
  dashscopeApiKey: '',
  deepseekApiKey: ''
})

const providerOrder: ModelOption['provider'][] = ['OpenAI', 'Anthropic', '通义', 'DeepSeek']
const modelOptions = MODEL_OPTIONS

async function handleSave() {
  isSaving.value = true
  saveMessage.value = ''

  try {
    await settingsStore.updateSettings({
      defaultModel: form.value.defaultModel,
      defaultTemperature: form.value.defaultTemperature,
      defaultMaxTokens: form.value.defaultMaxTokens
    })
    saveMessage.value = '保存成功'
    setTimeout(() => {
      saveMessage.value = ''
    }, 3000)
  } catch (error: any) {
    saveMessage.value = error.message || '保存失败'
  } finally {
    isSaving.value = false
  }
}

async function handleSaveApiKeys() {
  isSaving.value = true
  saveMessage.value = ''

  try {
    const apiKeys: Record<string, string> = {}
    if (form.value.openaiApiKey) apiKeys.openai = form.value.openaiApiKey
    if (form.value.anthropicApiKey) apiKeys.anthropic = form.value.anthropicApiKey
    if (form.value.dashscopeApiKey) apiKeys.dashscope = form.value.dashscopeApiKey
    if (form.value.deepseekApiKey) apiKeys.deepseek = form.value.deepseekApiKey

    await settingsStore.updateSettings({ apiKeys })
    saveMessage.value = 'API Key 保存成功'
    setTimeout(() => {
      saveMessage.value = ''
    }, 3000)
  } catch (error: any) {
    saveMessage.value = error.message || '保存失败'
  } finally {
    isSaving.value = false
  }
}

onMounted(async () => {
  await settingsStore.fetchSettings()
  form.value.defaultModel = settingsStore.settings.defaultModel
  form.value.defaultTemperature = settingsStore.settings.defaultTemperature
  form.value.defaultMaxTokens = settingsStore.settings.defaultMaxTokens || 2048
})
</script>

<template>
  <div class="settings-page">
    <div class="settings-container">
      <header class="settings-header">
        <h1 class="settings-title">设置</h1>
        <p class="settings-subtitle">管理你的偏好设置和 API 配置</p>
      </header>

      <div class="settings-tabs">
        <button
          class="tab-btn"
          :class="{ active: activeTab === 'basic' }"
          @click="activeTab = 'basic'"
        >
          <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
            <circle cx="12" cy="12" r="3"/>
            <path d="M19.4 15a1.65 1.65 0 0 0 .33 1.82l.06.06a2 2 0 0 1 0 2.83 2 2 0 0 1-2.83 0l-.06-.06a1.65 1.65 0 0 0-1.82-.33 1.65 1.65 0 0 0-1 1.51V21a2 2 0 0 1-2 2 2 2 0 0 1-2-2v-.09A1.65 1.65 0 0 0 9 19.4a1.65 1.65 0 0 0-1.82.33l-.06.06a2 2 0 0 1-2.83 0 2 2 0 0 1 0-2.83l.06-.06a1.65 1.65 0 0 0 .33-1.82 1.65 1.65 0 0 0-1.51-1H3a2 2 0 0 1-2-2 2 2 0 0 1 2-2h.09A1.65 1.65 0 0 0 4.6 9a1.65 1.65 0 0 0-.33-1.82l-.06-.06a2 2 0 0 1 0-2.83 2 2 0 0 1 2.83 0l.06.06a1.65 1.65 0 0 0 1.82.33H9a1.65 1.65 0 0 0 1-1.51V3a2 2 0 0 1 2-2 2 2 0 0 1 2 2v.09a1.65 1.65 0 0 0 1 1.51 1.65 1.65 0 0 0 1.82-.33l.06-.06a2 2 0 0 1 2.83 0 2 2 0 0 1 0 2.83l-.06.06a1.65 1.65 0 0 0-.33 1.82V9a1.65 1.65 0 0 0 1.51 1H21a2 2 0 0 1 2 2 2 2 0 0 1-2 2h-.09a1.65 1.65 0 0 0-1.51 1z"/>
          </svg>
          基本设置
        </button>
        <button
          class="tab-btn"
          :class="{ active: activeTab === 'api' }"
          @click="activeTab = 'api'"
        >
          <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
            <path d="M21 2l-2 2m-7.61 7.61a5.5 5.5 0 1 1-7.778 7.778 5.5 5.5 0 0 1 7.777-7.777zm0 0L15.5 7.5m0 0l3 3L22 7l-3-3m-3.5 3.5L19 4"/>
          </svg>
          API Key
        </button>
      </div>

      <div class="settings-content">
        <div v-if="activeTab === 'basic'" class="tab-content">
          <div class="settings-section">
            <h3 class="section-title">模型偏好</h3>

            <div class="form-group">
              <label class="form-label">默认模型</label>
              <select v-model="form.defaultModel" class="form-select">
                <optgroup v-for="provider in providerOrder" :key="provider" :label="provider">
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

            <div class="form-group">
              <label class="form-label">
                默认 Temperature
                <span class="label-value">{{ form.defaultTemperature.toFixed(1) }}</span>
              </label>
              <input
                v-model.number="form.defaultTemperature"
                type="range"
                min="0"
                max="2"
                step="0.1"
                class="form-slider"
              />
              <div class="slider-hints">
                <span>精确</span>
                <span>创意</span>
              </div>
            </div>

            <div class="form-group">
              <label class="form-label">
                默认 Max Tokens
                <span class="label-value">{{ form.defaultMaxTokens }}</span>
              </label>
              <input
                v-model.number="form.defaultMaxTokens"
                type="range"
                min="256"
                max="8192"
                step="256"
                class="form-slider"
              />
              <div class="slider-hints">
                <span>256</span>
                <span>8192</span>
              </div>
            </div>
          </div>

          <div class="settings-actions">
            <span v-if="saveMessage" class="save-message">{{ saveMessage }}</span>
            <button class="save-btn" @click="handleSave" :disabled="isSaving">
              保存设置
            </button>
          </div>
        </div>

        <div v-if="activeTab === 'api'" class="tab-content">
          <div class="settings-section">
            <h3 class="section-title">API Key 配置</h3>
            <p class="section-desc">配置你的 API Key 以使用对应的 AI 模型服务</p>

            <div class="form-group">
              <label class="form-label">OpenAI API Key</label>
              <input
                v-model="form.openaiApiKey"
                type="password"
                class="form-input"
                placeholder="sk-..."
                autocomplete="off"
              />
            </div>

            <div class="form-group">
              <label class="form-label">Anthropic API Key</label>
              <input
                v-model="form.anthropicApiKey"
                type="password"
                class="form-input"
                placeholder="sk-ant-..."
                autocomplete="off"
              />
            </div>

            <div class="form-group">
              <label class="form-label">通义千问 API Key</label>
              <input
                v-model="form.dashscopeApiKey"
                type="password"
                class="form-input"
                placeholder="sk-..."
                autocomplete="off"
              />
            </div>

            <div class="form-group">
              <label class="form-label">DeepSeek API Key</label>
              <input
                v-model="form.deepseekApiKey"
                type="password"
                class="form-input"
                placeholder="sk-..."
                autocomplete="off"
              />
            </div>
          </div>

          <div class="settings-actions">
            <span v-if="saveMessage" class="save-message">{{ saveMessage }}</span>
            <button class="save-btn" @click="handleSaveApiKeys" :disabled="isSaving">
              保存 API Key
            </button>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<style scoped>
.settings-page {
  min-height: 100%;
  padding: var(--space-xl);
  background: var(--color-bg);
}

.settings-container {
  max-width: 720px;
  margin: 0 auto;
}

.settings-header {
  margin-bottom: var(--space-xl);
}

.settings-title {
  font-size: var(--text-2xl);
  font-weight: 700;
  color: var(--color-text);
  margin-bottom: var(--space-xs);
}

.settings-subtitle {
  font-size: var(--text-base);
  color: var(--color-text-secondary);
}

.settings-tabs {
  display: flex;
  gap: var(--space-sm);
  margin-bottom: var(--space-xl);
  padding-bottom: var(--space-md);
  border-bottom: 1px solid var(--color-border);
}

.tab-btn {
  display: flex;
  align-items: center;
  gap: var(--space-sm);
  padding: var(--space-sm) var(--space-md);
  font-size: var(--text-sm);
  font-weight: 500;
  color: var(--color-text-secondary);
  border-radius: var(--radius-md);
  transition: all var(--transition-fast);
}

.tab-btn:hover {
  background: var(--color-bg-secondary);
  color: var(--color-text);
}

.tab-btn.active {
  background: var(--color-primary);
  color: white;
}

.tab-btn svg {
  width: 18px;
  height: 18px;
}

.settings-content {
  background: var(--color-bg-secondary);
  border-radius: var(--radius-xl);
  padding: var(--space-xl);
}

.settings-section {
  margin-bottom: var(--space-xl);
}

.section-title {
  font-size: var(--text-lg);
  font-weight: 600;
  color: var(--color-text);
  margin-bottom: var(--space-sm);
}

.section-desc {
  font-size: var(--text-sm);
  color: var(--color-text-secondary);
  margin-bottom: var(--space-lg);
}

.form-group {
  margin-bottom: var(--space-lg);
}

.form-label {
  display: flex;
  justify-content: space-between;
  align-items: center;
  font-size: var(--text-sm);
  font-weight: 500;
  color: var(--color-text);
  margin-bottom: var(--space-sm);
}

.label-value {
  color: var(--color-primary);
  font-weight: 600;
}

.form-input,
.form-select {
  width: 100%;
  height: var(--input-height);
  padding: 0 var(--space-md);
  font-size: var(--text-base);
  color: var(--color-text);
  background: var(--color-bg);
  border: 1px solid var(--color-border);
  border-radius: var(--radius-md);
  transition: all var(--transition-fast);
}

.form-input:focus,
.form-select:focus {
  outline: none;
  border-color: var(--color-primary);
  box-shadow: 0 0 0 3px rgba(37, 99, 235, 0.1);
}

.form-input::placeholder {
  color: var(--color-text-tertiary);
}

.form-select {
  appearance: none;
  background-image: url("data:image/svg+xml,%3Csvg xmlns='http://www.w3.org/2000/svg' width='12' height='12' viewBox='0 0 24 24' fill='none' stroke='%236b7280' stroke-width='2'%3E%3Cpath d='M6 9l6 6 6-6'/%3E%3C/svg%3E");
  background-repeat: no-repeat;
  background-position: right 12px center;
  padding-right: 40px;
  cursor: pointer;
}

.form-slider {
  width: 100%;
  height: 6px;
  appearance: none;
  background: var(--color-border);
  border-radius: var(--radius-full);
  cursor: pointer;
}

.form-slider::-webkit-slider-thumb {
  appearance: none;
  width: 20px;
  height: 20px;
  background: var(--color-primary);
  border-radius: var(--radius-full);
  cursor: pointer;
  transition: transform var(--transition-fast);
}

.form-slider::-webkit-slider-thumb:hover {
  transform: scale(1.1);
}

.slider-hints {
  display: flex;
  justify-content: space-between;
  margin-top: var(--space-xs);
  font-size: var(--text-xs);
  color: var(--color-text-tertiary);
}

.settings-actions {
  display: flex;
  align-items: center;
  justify-content: flex-end;
  gap: var(--space-md);
  padding-top: var(--space-lg);
  border-top: 1px solid var(--color-border);
}

.save-message {
  font-size: var(--text-sm);
  color: var(--color-success);
}

.save-btn {
  padding: var(--space-sm) var(--space-xl);
  font-size: var(--text-sm);
  font-weight: 600;
  color: white;
  background: var(--color-primary);
  border-radius: var(--radius-md);
  transition: all var(--transition-fast);
}

.save-btn:hover:not(:disabled) {
  background: var(--color-primary-hover);
}

.save-btn:disabled {
  opacity: 0.6;
  cursor: not-allowed;
}
</style>
