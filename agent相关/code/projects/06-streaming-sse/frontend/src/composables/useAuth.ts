// composables/useAuth.ts
import { ref, readonly } from 'vue'

export interface UserInfo {
  id: number
  username: string
  nickname: string
}

const user = ref<UserInfo | null>(null)
const authChecked = ref(false)

export function useAuth() {
  async function checkAuth() {
    try {
      const res = await fetch('/api/auth/me', { credentials: 'include' })
      if (res.ok) {
        const result = await res.json()
        user.value = result.data
      } else {
        user.value = null
      }
    } catch {
      user.value = null
    } finally {
      authChecked.value = true
    }
  }

  async function login(username: string, password: string) {
    const res = await fetch('/api/auth/login', {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      credentials: 'include',
      body: JSON.stringify({ username, password }),
    })
    const result = await res.json()
    if (result.code !== 200) throw new Error(result.message)
    user.value = result.data
  }

  async function register(username: string, password: string, nickname: string) {
    const res = await fetch('/api/auth/register', {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      credentials: 'include',
      body: JSON.stringify({ username, password, nickname }),
    })
    const result = await res.json()
    if (result.code !== 200) throw new Error(result.message)
  }

  async function logout() {
    await fetch('/api/auth/logout', { method: 'POST', credentials: 'include' })
    user.value = null
  }

  return {
    user: readonly(user),
    authChecked: readonly(authChecked),
    checkAuth,
    login,
    register,
    logout,
  }
}
