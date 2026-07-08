import api from './api'
import type { ApiResponse, ChatResponse, ChatRequest, ChatMessage, PageResult } from '@/types'

export const chatService = {
  async chat(data: ChatRequest): Promise<ApiResponse<ChatResponse>> {
    const response = await api.post<ApiResponse<ChatResponse>>('/chat', data)
    return response.data
  },

  async chatStream(data: ChatRequest): Promise<EventSource> {
    const params = new URLSearchParams()
    if (data.conversationId) params.append('conversationId', data.conversationId)
    params.append('content', data.content)
    if (data.model) params.append('model', data.model)
    if (data.temperature !== undefined) params.append('temperature', String(data.temperature))
    if (data.topP !== undefined) params.append('topP', String(data.topP))
    if (data.maxTokens !== undefined) params.append('maxTokens', String(data.maxTokens))
    if (data.systemPrompt) params.append('systemPrompt', data.systemPrompt)

    const token = localStorage.getItem('token')
    const eventSource = new EventSource(
      `/api/v1/chat/stream?${params.toString()}`,
      { withCredentials: true }
    )

    return eventSource
  },

  async getMessages(
    conversationId: string,
    params?: { page?: number; size?: number; role?: string }
  ): Promise<ApiResponse<PageResult<ChatMessage>>> {
    const response = await api.get<ApiResponse<PageResult<ChatMessage>>>(
      `/conversations/${conversationId}/messages`,
      { params }
    )
    return response.data
  }
}
