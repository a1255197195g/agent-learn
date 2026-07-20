<template>
  <AdminView v-if="isAdmin" />
  <div v-else>
    <template v-if="authChecked">
      <LoginView v-if="showLogin" @success="handleAuthSuccess" @skip="showLogin = false" />
      <template v-else>
        <div class="app-nav">
          <span class="app-logo">AI 助手</span>
          <a href="/admin" class="admin-link">管理后台</a>
        </div>
        <div class="app-content">
          <ChatView />
        </div>
      </template>
    </template>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted } from 'vue'
import ChatView from './views/ChatView.vue'
import LoginView from './views/LoginView.vue'
import AdminView from './views/AdminView.vue'
import { useAuth } from './composables/useAuth'

const isAdmin = window.location.pathname.startsWith('/admin')
const { user, authChecked, checkAuth } = useAuth()
const showLogin = ref(false)

onMounted(async () => {
  await checkAuth()
  showLogin.value = !user.value
})

function handleAuthSuccess() {
  showLogin.value = false
}
</script>

<style>
* { box-sizing: border-box; margin: 0; padding: 0; }
body { font-family: -apple-system, BlinkMacSystemFont, 'Segoe UI', Roboto, sans-serif; }

.app-nav {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 0 16px;
  height: 48px;
  background: #fff;
  border-bottom: 1px solid #eee;
  position: sticky;
  top: 0;
  z-index: 100;
}

.nav-left { display: flex; align-items: center; gap: 20px; }
.app-logo { font-size: 16px; font-weight: 700; color: #5b73de; }
.admin-link { font-size: 13px; color: #888; text-decoration: none; }
.admin-link:hover { color: #5b73de; }

.nav-right { display: flex; align-items: center; gap: 8px; font-size: 14px; }
.nav-username { color: #555; font-size: 13px; }

.app-content { height: calc(100vh - 48px); overflow: hidden; }
</style>
