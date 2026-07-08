import { defineStore } from 'pinia'
import { ref, computed } from 'vue'
import { authService, type LoginData, type RegisterData } from '@/services/auth'
import type { User } from '@/types'

export const useAuthStore = defineStore('auth', () => {
  const user = ref<User | null>(null)
  const token = ref<string | null>(localStorage.getItem('token') || localStorage.getItem('demo_token'))
  const loading = ref(false)
  const isDemoMode = ref(localStorage.getItem('demo_token') !== null)

  const isAuthenticated = computed(() => !!token.value)

  async function login(data: LoginData) {
    loading.value = true
    try {
      const response = await authService.login(data)
      token.value = response.data.token
      user.value = {
        userId: response.data.userId,
        username: response.data.username,
        email: response.data.email
      }
      localStorage.setItem('token', response.data.token)
      return response.data
    } finally {
      loading.value = false
    }
  }

  async function register(data: RegisterData) {
    loading.value = true
    try {
      const response = await authService.register(data)
      token.value = response.data.token
      user.value = {
        userId: response.data.userId,
        username: response.data.username,
        email: response.data.email
      }
      localStorage.setItem('token', response.data.token)
      return response.data
    } finally {
      loading.value = false
    }
  }

  function checkAuth() {
    const storedToken = localStorage.getItem('token') || localStorage.getItem('demo_token')
    if (storedToken) {
      token.value = storedToken
      if (localStorage.getItem('demo_token')) {
        isDemoMode.value = true
        user.value = {
          userId: 'demo-user',
          username: 'Demo User',
          email: 'demo@example.com'
        }
      }
    }
  }

  function setDemoMode(enabled: boolean) {
    if (enabled) {
      const demoToken = 'demo-token-' + Date.now()
      token.value = demoToken
      isDemoMode.value = true
      localStorage.setItem('demo_token', demoToken)
      user.value = {
        userId: 'demo-user',
        username: 'Demo User',
        email: 'demo@example.com'
      }
    }
  }

  async function logout() {
    try {
      if (!isDemoMode.value) {
        await authService.logout()
      }
    } finally {
      user.value = null
      token.value = null
      isDemoMode.value = false
      localStorage.removeItem('token')
      localStorage.removeItem('demo_token')
    }
  }

  return {
    user,
    token,
    loading,
    isAuthenticated,
    isDemoMode,
    login,
    register,
    logout,
    checkAuth,
    setDemoMode
  }
})
