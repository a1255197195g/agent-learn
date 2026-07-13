import api from './api'
import type { ApiResponse, ChatResponse, ChatRequest, ChatMessage, PageResult } from '@/types'

export const chatService = {
  async chat(data: ChatRequest): Promise<ApiResponse<ChatResponse>> {
    const response = await api.post<ApiResponse<ChatResponse>>('/chat', data)
    return response.data
  },

  chatStream(data: ChatRequest): EventSource {
    const params = new URLSearchParams()
    if (data.conversationId) params.append('conversationId', data.conversationId)
    params.append('content', data.content)
    if (data.model) params.append('model', data.model)
    if (data.temperature !== undefined) params.append('temperature', String(data.temperature))
    if (data.topP !== undefined) params.append('topP', String(data.topP))
    if (data.maxTokens !== undefined) params.append('maxTokens', String(data.maxTokens))
    if (data.systemPrompt) params.append('systemPrompt', data.systemPrompt)

    // Add token to URL for EventSource (cannot set custom headers)
    const token = localStorage.getItem('token') || localStorage.getItem('demo_token')
    if (token) params.append('token', token)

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
  },

  async deleteMessage(messageUuid: string): Promise<ApiResponse<void>> {
    const response = await api.delete<ApiResponse<void>>(`/chat/messages/${messageUuid}`)
    return response.data
  }
}
