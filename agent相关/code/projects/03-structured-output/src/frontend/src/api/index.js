import axios from 'axios'

const client = axios.create({
  baseURL: '/api/v1/structuredoutput',
  timeout: 30000,
  headers: { 'Content-Type': 'application/json' }
})

client.interceptors.request.use(config => {
  const token = localStorage.getItem('token')
  if (token) {
    config.headers.Authorization = `Bearer ${token}`
  }
  return config
})

client.interceptors.response.use(
  response => response.data,
  error => {
    const message = error.response?.data?.message || error.message || '请求失败'
    return Promise.reject(new Error(message))
  }
)

export default {
  // 通用 CRUD
  create(data) { return client.post('/create', data) },
  detail(id) { return client.get(`/${id}`) },
  list(params) { return client.get('/list', { params }) },
  update(id, data) { return client.put(`/${id}`, data) },
  remove(id) { return client.delete(`/${id}`) },

  // 配置
  getConfig() { return client.get('/config') },
  saveConfig(data) { return client.put('/config', data) },

  // 历史
  getHistory(params) { return client.get('/history', { params }) },
  clearHistory() { return client.delete('/history') },

  // 统计
  getStats() { return client.get('/stats') },

  // 流式 (EventSource)
  stream(data, onMessage, onError) {
    const token = localStorage.getItem('token') || ''
    const url = `/api/v1/structuredoutput/stream?token=${encodeURIComponent(token)}`
    const es = new EventSource(url)
    es.onmessage = (e) => {
      try {
        const d = JSON.parse(e.data)
        onMessage(d)
      } catch {}
    }
    es.onerror = (e) => {
      onError && onError(e)
      es.close()
    }
    // POST data via separate channel if needed
    return es
  }
}
