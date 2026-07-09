<template>
  <div class="home">
    <!-- 功能说明 -->
    <section class="intro-section card">
      <div class="intro-header">
        <h2 class="section-title">LLM Reasoning 链路追踪</h2>
      </div>
      <div class="intro-body">
        <div class="knowledge-tags">
          <span class="tag" v-for="(k, i) in knowledge" :key="i">{ k }</span>
        </div>
        <ul class="need-list">
          <li key="0">CoT 可视化</li>
<li key="1">推理步骤展示</li>
<li key="2">Self-Consistency</li>
<li key="3">Tree-of-Thought</li>
        </ul>
      </div>
    </section>

    <!-- 配置区 -->
    <section class="config-section card">
      <h3 class="section-title">配置</h3>
      <div class="config-grid">
        <div class="form-group">
          <label class="label">模型</label>
          <select class="input-field" v-model="config.model">
            <option value="gpt-4o">GPT-4o</option>
            <option value="gpt-4o-mini">GPT-4o Mini</option>
            <option value="claude-3.5-sonnet">Claude 3.5 Sonnet</option>
            <option value="qwen2.5">Qwen 2.5</option>
          </select>
        </div>
        <div class="form-group">
          <label class="label">Temperature <span class="val">{ config.temperature }</span></label>
          <input type="range" min="0" max="2" step="0.1" v-model.number="config.temperature" class="range-input" />
        </div>
        <div class="form-group">
          <label class="label">Max Tokens</label>
          <input type="number" class="input-field" v-model.number="config.maxTokens" min="100" max="8000" />
        </div>
      </div>
      <div class="config-actions">
        <button class="btn btn-secondary" @click="resetConfig">重置</button>
        <button class="btn btn-primary" @click="saveConfig">保存配置</button>
      </div>
    </section>

    <!-- 操作区 -->
    <section class="action-section card">
      <h3 class="section-title">输入</h3>
      <div class="form-group">
        <label class="label">内容</label>
        <textarea
          class="textarea-field"
          v-model="form.content"
          placeholder="请输入内容..."
          rows="5"
        ></textarea>
      </div>
      <div class="action-row">
        <button class="btn btn-primary" :disabled="!form.content || loading" @click="submit">
          <span v-if="loading" class="loading-spinner"></span>
          <span v-else>提交</span>
        </button>
        <button class="btn btn-ghost" @click="clearForm">清空</button>
      </div>
    </section>

    <!-- 结果区 -->
    <section class="result-section card" v-if="result">
      <div class="result-header">
        <h3 class="section-title">结果</h3>
        <span class="badge badge-success" v-if="result.status === 'SUCCESS'">成功</span>
        <span class="badge badge-warning" v-else-if="result.status === 'PROCESSING'">处理中</span>
        <span class="badge badge-error" v-else>失败</span>
      </div>
      <div class="result-body">
        <pre class="result-content">{ result.result || result.content || '暂无结果' }</pre>
      </div>
      <div class="result-meta" v-if="result.createdAt">
        <span>生成时间：{ formatTime(result.createdAt) }</span>
      </div>
    </section>

    <!-- 历史记录 -->
    <section class="history-section card">
      <div class="history-header">
        <h3 class="section-title">历史记录</h3>
        <button class="btn btn-ghost" @click="loadHistory" v-if="history.length">刷新</button>
      </div>
      <div v-if="historyLoading" class="loading-row">
        <span class="loading-spinner"></span>
      </div>
      <div v-else-if="history.length === 0" class="empty-state">
        <div class="empty-icon">📋</div>
        <p>暂无历史记录</p>
      </div>
      <div v-else class="history-list">
        <div class="history-item" v-for="item in history" :key="item.id" @click="viewDetail(item.id)">
          <div class="history-info">
            <span class="history-name">{ item.name || '未命名' }</span>
            <span class="badge" :class="badgeClass(item.status)">{ item.status }</span>
          </div>
          <span class="history-time">{ formatTime(item.createdAt) }</span>
        </div>
      </div>
    </section>

    <!-- 统计 -->
    <section class="stats-section">
      <div class="stat-card card" v-for="(s, i) in stats" :key="i">
        <div class="stat-value">{ s.value }</div>
        <div class="stat-label">{ s.label }</div>
      </div>
    </section>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import api from '@/api'

const knowledge = ['CoT 可视化', '推理步骤展示', 'Self-Consistency', 'Tree-of-Thought']

const loading = ref(false)
const historyLoading = ref(false)
const result = ref(null)
const history = ref([])
const stats = ref([
  { label: '总数', value: '--' },
  { label: '成功率', value: '--' },
  { label: '平均耗时', value: '--' }
])

const config = reactive({
  model: 'gpt-4o',
  temperature: 0.7,
  maxTokens: 2000
})

const form = reactive({
  content: ''
})

onMounted(async () => {
  await loadConfig()
  await loadHistory()
  await loadStats()
})

async function loadConfig() {
  try {
    const res = await api.getConfig()
    Object.assign(config, res.data || {})
  } catch {}
}

async function saveConfig() {
  try {
    await api.saveConfig({ ...config })
    alert('配置已保存')
  } catch (e) {
    alert('保存失败：' + e.message)
  }
}

function resetConfig() {
  config.model = 'gpt-4o'
  config.temperature = 0.7
  config.maxTokens = 2000
}

async function submit() {
  if (!form.content) return
  loading.value = true
  result.value = null
  try {
    const data = await api.create({
      content: form.content,
      params: { ...config }
    })
    result.value = data
    await loadHistory()
    await loadStats()
  } catch (e) {
    alert('提交失败：' + e.message)
  } finally {
    loading.value = false
  }
}

function clearForm() {
  form.content = ''
  result.value = null
}

async function loadHistory() {
  historyLoading.value = true
  try {
    const res = await api.getHistory({ limit: 20 })
    history.value = res.data || []
  } catch {} finally {
    historyLoading.value = false
  }
}

async function loadStats() {
  try {
    const res = await api.getStats()
    const d = res.data || {}
    stats.value = [
      { label: '总数', value: d.totalCount ?? '--' },
      { label: '成功率', value: d.successRate ? (d.successRate * 100).toFixed(1) + '%' : '--' },
      { label: '平均耗时', value: d.avgLatencyMs ? d.avgLatencyMs + 'ms' : '--' }
    ]
  } catch {}
}

async function viewDetail(id) {
  try {
    const res = await api.detail(id)
    result.value = res.data
  } catch (e) {
    alert('加载失败：' + e.message)
  }
}

function badgeClass(status) {
  const map = { SUCCESS: 'badge-success', PROCESSING: 'badge-warning', FAILED: 'badge-error' }
  return map[status] || 'badge-default'
}

function formatTime(ts) {
  if (!ts) return '--'
  const d = new Date(ts)
  return d.toLocaleString('zh-CN', { month: '2-digit', day: '2-digit', hour: '2-digit', minute: '2-digit' })
}
</script>

<style scoped>
.home {
  display: flex;
  flex-direction: column;
  gap: 20px;
}

.card {
  padding: 24px;
}

.section-title {
  font-size: 15px;
  font-weight: 600;
  color: var(--text-primary);
  margin-bottom: 16px;
  letter-spacing: -0.2px;
}

/* Intro */
.intro-body {
  display: flex;
  flex-direction: column;
  gap: 12px;
}
.knowledge-tags {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}
.tag {
  font-size: 12px;
  padding: 4px 12px;
  background: #f0f0f2;
  color: var(--text-secondary);
  border-radius: 12px;
}
.need-list {
  list-style: none;
  display: flex;
  flex-direction: column;
  gap: 6px;
}
.need-list li {
  font-size: 13px;
  color: var(--text-secondary);
  padding-left: 14px;
  position: relative;
}
.need-list li::before {
  content: '';
  position: absolute;
  left: 0;
  top: 8px;
  width: 5px;
  height: 5px;
  background: var(--accent);
  border-radius: 50%;
}

/* Config */
.config-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(200px, 1fr));
  gap: 16px;
  margin-bottom: 16px;
}
.form-group {
  display: flex;
  flex-direction: column;
}
.val {
  color: var(--accent);
  font-weight: 500;
}
.range-input {
  width: 100%;
  margin-top: 6px;
  accent-color: var(--accent);
}
.config-actions {
  display: flex;
  gap: 8px;
  justify-content: flex-end;
}

/* Action */
.action-row {
  display: flex;
  gap: 8px;
  justify-content: flex-end;
  margin-top: 12px;
}

/* Result */
.result-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 12px;
}
.result-content {
  font-size: 13px;
  line-height: 1.7;
  color: var(--text-primary);
  white-space: pre-wrap;
  word-break: break-word;
  background: #f9f9fb;
  padding: 16px;
  border-radius: 8px;
  border: 1px solid var(--border);
}
.result-meta {
  margin-top: 12px;
  font-size: 12px;
  color: var(--text-muted);
  text-align: right;
}

/* History */
.history-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 12px;
}
.loading-row {
  text-align: center;
  padding: 20px;
}
.history-list {
  display: flex;
  flex-direction: column;
  gap: 2px;
}
.history-item {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 10px 12px;
  border-radius: 8px;
  cursor: pointer;
  transition: background 0.15s;
}
.history-item:hover {
  background: #f5f5f7;
}
.history-info {
  display: flex;
  align-items: center;
  gap: 8px;
}
.history-name {
  font-size: 13px;
  color: var(--text-primary);
}
.history-time {
  font-size: 12px;
  color: var(--text-muted);
}

/* Stats */
.stats-section {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 16px;
}
.stat-card {
  padding: 20px;
  text-align: center;
}
.stat-value {
  font-size: 28px;
  font-weight: 700;
  color: var(--text-primary);
  letter-spacing: -1px;
}
.stat-label {
  font-size: 12px;
  color: var(--text-muted);
  margin-top: 4px;
}

@media (max-width: 768px) {
  .config-grid {
    grid-template-columns: 1fr;
  }
  .stats-section {
    grid-template-columns: 1fr;
  }
}
</style>
