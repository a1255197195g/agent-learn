import {{ defineStore }} from 'pinia'
import { ref, computed } from 'vue'

export const useMainStore = defineStore('main', () => {{
  // 状态
  const items = ref([])
  const currentItem = ref(null)
  const loading = ref(false)
  const total = ref(0)
  const page = ref(1)
  const pageSize = ref(20)

  // 配置
  const config = ref({{
    model: 'gpt-4o',
    temperature: 0.7,
    maxTokens: 2000
  }})

  // 计算
  const hasMore = computed(() => items.value.length < total.value)

  // Actions
  async function fetchList(params = {{}}) {{
    loading.value = true
    try {{
      const res = await api.list({{ page: page.value, pageSize: pageSize.value, ...params }})
      items.value = res.data.list || []
      total.value = res.data.total || 0
    }} finally {{
      loading.value = false
    }}
  }}

  async function fetchDetail(id) {{
    loading.value = true
    try {{
      const res = await api.detail(id)
      currentItem.value = res.data
      return res.data
    }} finally {{
      loading.value = false
    }}
  }}

  async function createItem(data) {{
    const res = await api.create(data)
    return res.data
  }}

  async function updateItem(id, data) {{
    await api.update(id, data)
    await fetchList()
  }}

  async function deleteItem(id) {{
    await api.remove(id)
    items.value = items.value.filter(i => i.id !== id)
    total.value = Math.max(0, total.value - 1)
  }}

  async function fetchConfig() {{
    const res = await api.getConfig()
    config.value = res.data || config.value
  }}

  async function saveConfig(data) {{
    await api.saveConfig(data)
    config.value = {{ ...config.value, ...data }}
  }}

  return {{
    items, currentItem, loading, total, page, pageSize,
    config, hasMore,
    fetchList, fetchDetail, createItem, updateItem, deleteItem,
    fetchConfig, saveConfig
  }}
}})
