import api from './api'
import type { ApiResponse, Settings } from '@/types'

export interface UpdateSettingsData {
  defaultModel?: string
  defaultTemperature?: number
  defaultTopP?: number
  defaultMaxTokens?: number
  apiKeys?: Record<string, string>
}

export const settingsService = {
  async get(): Promise<ApiResponse<Settings>> {
    const response = await api.get<ApiResponse<Settings>>('/settings')
    return response.data
  },

  async update(data: UpdateSettingsData): Promise<ApiResponse<void>> {
    const response = await api.put<ApiResponse<void>>('/settings', data)
    return response.data
  }
}
