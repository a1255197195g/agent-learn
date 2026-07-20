// composables/useChatStream.ts
import { reactive, ref, nextTick } from 'vue'

/** 单条聊天消息的前端展示模型 */
export interface ChatMessage {
  id: string
  role: 'user' | 'assistant'
  content: string
  toolCalls: ToolCallTrace[]
  streaming: boolean
}

/** 单次工具调用的展示模型 */
export interface ToolCallTrace {
  toolName: string
  arguments?: string
  result?: string
  status: 'calling' | 'done'
}

interface ChatEventData {
  type: string
  sessionId: string
  data: Record<string, unknown>
  timestamp: number
}

/**
 * 封装 SSE 流式对话的核心逻辑（见文档6.9）。
 * 发请求、逐行解析 data 事件、按 type 更新响应式消息列表。
 * 组件只需绑定 messages 即可，无需关心解析细节。
 */
export function useChatStream() {
  const messages = reactive<ChatMessage[]>([])
  const conversationId = ref<string | null>(null)
  const sending = ref(false)
  const abortController = ref<AbortController | null>(null)
  const currentMessageId = ref<string | null>(null)

  /** "新会话"：仅重置本地状态，不请求后端（懒创建，见文档4.7） */
  function startNewConversation() {
    conversationId.value = null
    messages.splice(0, messages.length)
  }

  /** 加载历史消息，点击左侧历史列表时"回放" */
  async function loadConversation(id: string) {
    const res = await fetch(`/api/chat/conversations/${id}/messages`, { credentials: 'include' })
    if (!res.ok) return
    const list = await res.json()
    conversationId.value = id
    messages.splice(
      0,
      messages.length,
      ...list.map((m: Record<string, unknown>) => ({
        id: String(m.id),
        role: m.role as 'user' | 'assistant',
        content: m.content as string,
        toolCalls: ((m.toolCalls as ToolCallTrace[] | null) || []).map((t) => ({
          ...t,
          status: 'done' as const,
        })),
        streaming: false,
      })),
    )
  }

  /**
   * 发送一条消息并处理 SSE 流式响应。
   * 使用原生 fetch + ReadableStream 手动解析 SSE，
   * 因为 EventSource 不支持 POST body（见文档6.8）。
   */
  async function sendMessage(
    text: string,
    onConversationCreated?: (id: string) => void,
    onTitleUpdated?: (id: string, title: string) => void,
  ) {
    if (!text.trim() || sending.value) return
    sending.value = true

    messages.push({ id: crypto.randomUUID(), role: 'user', content: text, toolCalls: [], streaming: false })

    let assistantMsg: ChatMessage | null = null

    const handleEvent = (event: ChatEventData) => {
      switch (event.type) {
        case 'message_start':
          currentMessageId.value = event.data.messageId as string
          messages.push({
            id: event.data.messageId as string,
            role: 'assistant',
            content: '',
            toolCalls: [],
            streaming: true,
          })
          assistantMsg = messages[messages.length - 1]
          break
        case 'token':
          if (assistantMsg) assistantMsg.content += event.data.content as string
          break
        case 'tool_call':
          console.log('[tool_call] assistantMsg=', assistantMsg, 'event=', event.data)
          assistantMsg?.toolCalls.push({
            toolName: event.data.toolName as string,
            arguments: event.data.arguments as string,
            status: 'calling',
          })
          break
        case 'tool_result': {
          // 来自 onToolExecuted 回调，用 nextTick 延迟更新，确保 Vue 先渲染 calling 状态
          const trace = assistantMsg?.toolCalls.find(
            (t) => t.toolName === (event.data.toolName as string) && t.status === 'calling',
          )
          if (trace) {
            const result = event.data.result as string
            nextTick(() => { trace.status = 'done'; trace.result = result })
          }
          break
        }
        case 'message_end':
          if (assistantMsg) assistantMsg.streaming = false
          break
        case 'conversation_created':
          conversationId.value = event.data.conversationId as string
          onConversationCreated?.(event.data.conversationId as string)
          break
        case 'conversation_title_updated':
          onTitleUpdated?.(event.data.conversationId as string, event.data.title as string)
          break
        case 'error':
          if (assistantMsg) {
            assistantMsg.content += `\n\n⚠️ ${event.data.message as string}`
            assistantMsg.streaming = false
          }
          break
      }
    }

    try {
      abortController.value = new AbortController()
      const response = await fetch('/api/chat/stream', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        credentials: 'include',
        signal: abortController.value.signal,
        body: JSON.stringify({ message: text, conversationId: conversationId.value }),
      })
      if (!response.body) throw new Error('浏览器不支持流式响应')

      const reader = response.body.getReader()
      const decoder = new TextDecoder('utf-8')
      let buffer = ''

      while (true) {
        const { value, done } = await reader.read()
        if (done) break
        buffer += decoder.decode(value, { stream: true })

        // SSE 以 \n\n 分隔每条事件，最后一段可能不完整，留到下次拼接
        const parts = buffer.split('\n\n')
        buffer = parts.pop() ?? ''

        for (const part of parts) {
          const line = part.replace(/^data:\s*/, '')
          if (!line) continue
          try {
            handleEvent(JSON.parse(line) as ChatEventData)
          } catch {
            // 忽略非 JSON 行
          }
        }
      }
    } catch (err: unknown) {
      if (err instanceof DOMException && err.name === 'AbortError') {
        if (assistantMsg) (assistantMsg as ChatMessage).streaming = false
      } else {
        if (assistantMsg) {
          (assistantMsg as ChatMessage).content += '\n\n⚠️ 请求失败，请重试'
          ;(assistantMsg as ChatMessage).streaming = false
        }
      }
    } finally {
      sending.value = false
      abortController.value = null
      currentMessageId.value = null
      if (assistantMsg) (assistantMsg as ChatMessage).streaming = false
    }
  }

  async function stopGenerating() {
    abortController.value?.abort()
    const msgId = currentMessageId.value
    if (msgId) {
      try {
        await fetch('/api/chat/stop', {
          method: 'POST',
          headers: { 'Content-Type': 'application/json' },
          credentials: 'include',
          keepalive: true,
          body: JSON.stringify({ messageId: msgId }),
        })
      } catch {
        // 忽略通知失败，前端已中止读取
      }
    }
  }

  return { messages, conversationId, sending, startNewConversation, loadConversation, sendMessage, stopGenerating }
}
