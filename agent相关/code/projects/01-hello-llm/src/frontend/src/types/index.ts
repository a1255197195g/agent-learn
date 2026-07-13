export interface ApiResponse<T = any> {
  code: number
  message: string
  data: T
  requestId?: string
  timestamp?: number
}

export interface PageResult<T = any> {
  total: number
  current: number
  size: number
  list: T[]
}

export interface TokenUsage {
  promptTokens: number
  completionTokens: number
  totalTokens: number
}

export interface ChatMessage {
  id: string
  role: 'system' | 'user' | 'assistant'
  content: string
  model?: string
  temperature?: number
  promptTokens?: number
  completionTokens?: number
  totalTokens?: number
  createdAt: string
}

export interface Conversation {
  id: string
  title: string
  systemPrompt?: string
  currentModel: string
  currentTemperature: number
  currentTopP?: number
  currentMaxTokens?: number
  messageCount: number
  totalTokens: number
  isPinned: boolean
  createdAt: string
  updatedAt: string
  lastMessage?: string
  messages?: ChatMessage[]
}

export interface User {
  userId: string
  username: string
  email: string
}

export interface AuthResponse {
  userId: string
  username: string
  email: string
  token: string
  expiresIn: number
}

export interface Settings {
  defaultModel: string
  defaultTemperature: number
  defaultTopP?: number
  defaultMaxTokens?: number
  apiKeys: {
    openai?: string
    anthropic?: string
    dashscope?: string
    deepseek?: string
  }
}

export interface ModelOption {
  value: string
  label: string
  provider: 'OpenAI' | 'Anthropic' | '通义' | 'DeepSeek'
}

export const MODEL_OPTIONS: ModelOption[] = [
  { value: 'gpt-3.5-turbo', label: 'GPT-3.5', provider: 'OpenAI' },
  { value: 'gpt-4', label: 'GPT-4', provider: 'OpenAI' },
  { value: 'gpt-4-turbo', label: 'GPT-4 Turbo', provider: 'OpenAI' },
  { value: 'gpt-4o', label: 'GPT-4o', provider: 'OpenAI' },
  { value: 'claude-3-sonnet', label: 'Claude 3 Sonnet', provider: 'Anthropic' },
  { value: 'claude-3.5-sonnet', label: 'Claude 3.5 Sonnet', provider: 'Anthropic' },
  { value: 'qwen-turbo', label: '通义千问 Turbo', provider: '通义' },
  { value: 'qwen-plus', label: '通义千问 Plus', provider: '通义' },
  { value: 'deepseek-chat', label: 'DeepSeek-V3', provider: 'DeepSeek' },
  { value: 'deepseek-reasoner', label: 'DeepSeek-R1', provider: 'DeepSeek' }
]

export interface ModelInfo {
  id: string
  name: string
  provider: 'openai' | 'anthropic' | 'dashscope' | 'deepseek'
  maxTokens: number
}

export interface TokenStats {
  total: TokenUsage
  byModel: Record<string, number>
  byDay: Array<{ date: string; tokens: number }>
}

export interface CostStats {
  totalCost: number
  currency: string
  byModel: Record<string, number>
  byProvider: Record<string, number>
}

export interface ModelInfo {
  id: string
  name: string
  provider: 'openai' | 'anthropic' | 'dashscope' | 'deepseek'
  maxTokens: number
}

export interface ChatRequest {
  conversationId?: string
  content: string
  model?: string
  temperature?: number
  topP?: number
  maxTokens?: number
  systemPrompt?: string
}

export interface ChatResponse {
  messageId: string
  conversationId: string
  content: string
  model: string
  temperature: number
  tokenUsage: TokenUsage
  finishReason: string
  latencyMs: number
  createdAt: string
}
