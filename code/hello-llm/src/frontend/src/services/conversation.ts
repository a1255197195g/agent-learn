import api from './api'
import type { ApiResponse, Conversation, PageResult, ChatMessage, PageResult as MessagePageResult } from '@/types'

export interface CreateConversationData {
  title?: string
  systemPrompt?: string
  model?: string
  temperature?: number
  topP?: number
  maxTokens?: number
}

export interface UpdateConversationData {
  title?: string
  systemPrompt?: string
  model?: string
  temperature?: number
  topP?: number
  maxTokens?: number
  isPinned?: boolean
}

export const conversationService = {
  async getList(params?: {
    page?: number
    size?: number
    status?: number
    keyword?: string
  }): Promise<ApiResponse<PageResult<Conversation>>> {
    const response = await api.get<ApiResponse<PageResult<Conversation>>>('/conversations', { params })
    return response.data
  },

  async getById(id: string): Promise<ApiResponse<Conversation>> {
    const response = await api.get<ApiResponse<Conversation>>(`/conversations/${id}`)
    return response.data
  },

  async create(data: CreateConversationData): Promise<ApiResponse<Conversation>> {
    const response = await api.post<ApiResponse<Conversation>>('/conversations', data)
    return response.data
  },

  async update(id: string, data: UpdateConversationData): Promise<ApiResponse<Conversation>> {
    const response = await api.put<ApiResponse<Conversation>>(`/conversations/${id}`, data)
    return response.data
  },

  async delete(id: string): Promise<ApiResponse<void>> {
    const response = await api.delete<ApiResponse<void>>(`/conversations/${id}`)
    return response.data
  },

  async getMessages(
    conversationId: string,
    params?: { page?: number; size?: number; role?: string }
  ): Promise<ApiResponse<MessagePageResult<ChatMessage>>> {
    const response = await api.get<ApiResponse<MessagePageResult<ChatMessage>>>(
      `/conversations/${conversationId}/messages`,
      { params }
    )
    return response.data
  }
}
