import { defineStore } from 'pinia'
import { ref } from 'vue'
import { settingsService, type UpdateSettingsData } from '@/services/settings'
import type { Settings } from '@/types'

export const useSettingsStore = defineStore('settings', () => {
  const settings = ref<Settings>({
    defaultModel: 'gpt-3.5-turbo',
    defaultTemperature: 0.7,
    defaultTopP: undefined,
    defaultMaxTokens: undefined,
    apiKeys: {}
  })
  const loading = ref(false)

  async function fetchSettings() {
    loading.value = true
    try {
      const response = await settingsService.get()
      settings.value = response.data
    } finally {
      loading.value = false
    }
  }

  async function updateSettings(data: UpdateSettingsData) {
    loading.value = true
    try {
      await settingsService.update(data)
      if (data.defaultModel) settings.value.defaultModel = data.defaultModel
      if (data.defaultTemperature !== undefined) settings.value.defaultTemperature = data.defaultTemperature
      if (data.defaultTopP !== undefined) settings.value.defaultTopP = data.defaultTopP
      if (data.defaultMaxTokens !== undefined) settings.value.defaultMaxTokens = data.defaultMaxTokens
      if (data.apiKeys) {
        settings.value.apiKeys = { ...settings.value.apiKeys, ...data.apiKeys }
      }
    } finally {
      loading.value = false
    }
  }

  return {
    settings,
    loading,
    fetchSettings,
    updateSettings
  }
})
