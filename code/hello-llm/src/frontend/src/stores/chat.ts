import { defineStore } from 'pinia'
import { ref } from 'vue'
import { chatService } from '@/services/chat'
import { useConversationStore } from './conversation'
import { useAuthStore } from './auth'
import type { ChatMessage, ChatRequest } from '@/types'

const DEMO_RESPONSES = [
  '你好！很高兴能和你对话。我是基于大型语言模型的 AI 助手，可以帮助你回答各种问题。',
  '这是一个很好的问题！让我来为你详细解答...',
  '根据我的理解，这涉及到几个重要的概念。让我为你分析一下：\n\n1. 首先，我们需要理解基本原理\n2. 然后，分析具体应用场景\n3. 最后，给出实践建议',
  '你提到了一个很有趣的话题！以下是我的看法：\n\n我们可以从多个角度来看待这个问题。',
  '让我来回答你的问题：\n\n```javascript\nconst greeting = "Hello, World!";\nconsole.log(greeting);\n```\n\n这是一个经典的编程示例。',
  '好的，让我来帮你处理这个问题。你需要考虑以下几个方面：\n\n- 输入验证\n- 数据处理\n- 错误处理\n- 结果返回',
]

function getRandomDemoResponse(): string {
  const index = Math.floor(Math.random() * DEMO_RESPONSES.length)
  return DEMO_RESPONSES[index]
}

export const useChatStore = defineStore('chat', () => {
  const messages = ref<ChatMessage[]>([])
  const inputValue = ref('')
  const isStreaming = ref(false)
  const isLoading = ref(false)
  const currentModel = ref('gpt-3.5-turbo')
  const temperature = ref(0.7)
  const maxTokens = ref(2048)

  let eventSource: EventSource | null = null

  function addMessage(message: ChatMessage) {
    messages.value.push(message)
  }

  function updateLastMessage(content: string) {
    if (messages.value.length > 0) {
      const lastMessage = messages.value[messages.value.length - 1]
      if (lastMessage.role === 'assistant') {
        lastMessage.content = content
      }
    }
  }

  function appendToLastMessage(token: string) {
    if (messages.value.length > 0) {
      const lastMessage = messages.value[messages.value.length - 1]
      if (lastMessage.role === 'assistant') {
        lastMessage.content += token
      }
    }
  }

  function clearMessages() {
    messages.value = []
  }

  async function sendMessage(content: string) {
    if (!content.trim() || isStreaming.value) return

    const authStore = useAuthStore()
    const conversationStore = useConversationStore()

    const userMessage: ChatMessage = {
      id: `temp-${Date.now()}-user`,
      role: 'user',
      content,
      createdAt: new Date().toISOString()
    }
    addMessage(userMessage)
    inputValue.value = ''

    const assistantMessage: ChatMessage = {
      id: `temp-${Date.now()}-assistant`,
      role: 'assistant',
      content: '',
      createdAt: new Date().toISOString()
    }
    addMessage(assistantMessage)

    isStreaming.value = true
    isLoading.value = true

    // Demo 模式：模拟回复
    if (authStore.isDemoMode) {
      await simulateDemoResponse()
      return
    }

    const requestData: ChatRequest = {
      conversationId: conversationStore.currentConversation?.id,
      content,
      model: currentModel.value,
      temperature: temperature.value,
      maxTokens: maxTokens.value,
      systemPrompt: conversationStore.currentConversation?.systemPrompt
    }

    try {
      eventSource = chatService.chatStream(requestData)

      eventSource.onmessage = (event) => {
        const data = JSON.parse(event.data)

        switch (data.event) {
          case 'token':
            appendToLastMessage(data.content)
            break
          case 'finish':
            isLoading.value = false
            break
          case 'error':
            console.error('Chat error:', data.message)
            isLoading.value = false
            break
          case 'done':
            isStreaming.value = false
            if (eventSource) {
              eventSource.close()
              eventSource = null
            }
            break
        }
      }

      eventSource.onerror = () => {
        isStreaming.value = false
        isLoading.value = false
        if (eventSource) {
          eventSource.close()
          eventSource = null
        }
      }
    } catch (error) {
      console.error('Failed to send message:', error)
      isStreaming.value = false
      isLoading.value = false
    }
  }

  async function simulateDemoResponse() {
    const demoResponse = getRandomDemoResponse()
    const words = demoResponse.split('')

    for (const word of words) {
      await new Promise(resolve => setTimeout(resolve, 30 + Math.random() * 30))
      appendToLastMessage(word)
    }

    isLoading.value = false
    isStreaming.value = false
  }

  function stopStreaming() {
    if (eventSource) {
      eventSource.close()
      eventSource = null
    }
    isStreaming.value = false
    isLoading.value = false
  }

  function setModel(model: string) {
    currentModel.value = model
  }

  function setTemperature(temp: number) {
    temperature.value = temp
  }

  function setMaxTokens(tokens: number) {
    maxTokens.value = tokens
  }

  function setInputValue(value: string) {
    inputValue.value = value
  }

  return {
    messages,
    inputValue,
    isStreaming,
    isLoading,
    currentModel,
    temperature,
    maxTokens,
    addMessage,
    updateLastMessage,
    appendToLastMessage,
    clearMessages,
    sendMessage,
    stopStreaming,
    setModel,
    setTemperature,
    setMaxTokens,
    setInputValue
  }
})
