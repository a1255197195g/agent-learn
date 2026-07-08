import { defineStore } from 'pinia'
import { ref, computed } from 'vue'
import { conversationService, type CreateConversationData } from '@/services/conversation'
import type { Conversation } from '@/types'

export const useConversationStore = defineStore('conversation', () => {
  const conversations = ref<Conversation[]>([])
  const currentConversation = ref<Conversation | null>(null)
  const loading = ref(false)
  const total = ref(0)
  const currentPage = ref(1)
  const pageSize = ref(20)

  const pinnedConversations = computed(() =>
    conversations.value.filter((c) => c.isPinned)
  )

  const unpinnedConversations = computed(() =>
    conversations.value.filter((c) => !c.isPinned)
  )

  async function fetchConversations(params?: {
    page?: number
    size?: number
    status?: number
    keyword?: string
  }) {
    loading.value = true
    try {
      const response = await conversationService.getList({
        page: params?.page || currentPage.value,
        size: params?.size || pageSize.value,
        status: params?.status ?? 1,
        keyword: params?.keyword
      })
      if (params?.keyword) {
        conversations.value = response.data.list
      } else {
        conversations.value = response.data.list
        total.value = response.data.total
      }
    } finally {
      loading.value = false
    }
  }

  async function fetchConversation(id: string) {
    loading.value = true
    try {
      const response = await conversationService.getById(id)
      currentConversation.value = response.data
      return response.data
    } finally {
      loading.value = false
    }
  }

  async function createConversation(data?: CreateConversationData) {
    loading.value = true
    try {
      const response = await conversationService.create(data)
      const newConversation = response.data
      conversations.value.unshift(newConversation)
      currentConversation.value = newConversation
      return newConversation
    } finally {
      loading.value = false
    }
  }

  async function updateConversation(id: string, data: any) {
    loading.value = true
    try {
      const response = await conversationService.update(id, data)
      const index = conversations.value.findIndex((c) => c.id === id)
      if (index !== -1) {
        conversations.value[index] = { ...conversations.value[index], ...response.data }
      }
      if (currentConversation.value?.id === id) {
        currentConversation.value = { ...currentConversation.value, ...response.data }
      }
      return response.data
    } finally {
      loading.value = false
    }
  }

  async function deleteConversation(id: string) {
    loading.value = true
    try {
      await conversationService.delete(id)
      conversations.value = conversations.value.filter((c) => c.id !== id)
      if (currentConversation.value?.id === id) {
        currentConversation.value = null
      }
    } finally {
      loading.value = false
    }
  }

  function selectConversation(conversation: Conversation | null) {
    currentConversation.value = conversation
  }

  return {
    conversations,
    currentConversation,
    loading,
    total,
    currentPage,
    pageSize,
    pinnedConversations,
    unpinnedConversations,
    fetchConversations,
    fetchConversation,
    createConversation,
    updateConversation,
    deleteConversation,
    selectConversation
  }
})
