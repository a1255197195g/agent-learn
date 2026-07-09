<script setup lang="ts">
import { ref, computed, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { useAuthStore } from '@/stores/auth'

const router = useRouter()
const authStore = useAuthStore()

const form = ref({
  username: '',
  password: ''
})

const errors = ref({
  username: '',
  password: ''
})

const isLoading = computed(() => authStore.loading)

function validateForm(): boolean {
  let isValid = true
  errors.value = { username: '', password: '' }

  if (!form.value.username.trim()) {
    errors.value.username = '请输入用户名'
    isValid = false
  }

  if (!form.value.password) {
    errors.value.password = '请输入密码'
    isValid = false
  } else if (form.value.password.length < 6) {
    errors.value.password = '密码至少6位'
    isValid = false
  }

  return isValid
}

function handleDemo() {
  authStore.setDemoMode(true)
  router.push('/')
}

async function handleSubmit() {
  if (!validateForm()) return

  try {
    await authStore.login({
      username: form.value.username,
      password: form.value.password
    })
    router.push('/')
  } catch (error: any) {
    alert(error.message || '登录失败')
  }
}
</script>

<template>
  <div class="login-page">
    <div class="login-container">
      <div class="login-card">
        <div class="login-header">
          <div class="logo">
            <div class="logo-icon">
              <svg viewBox="0 0 24 24" fill="none">
                <path d="M12 2L2 7l10 5 10-5-10-5z" fill="currentColor" opacity="0.8"/>
                <path d="M2 17l10 5 10-5M2 12l10 5 10-5" stroke="currentColor" stroke-width="2"/>
              </svg>
            </div>
            <h1 class="logo-text">你好，LLM！</h1>
          </div>
          <p class="login-subtitle">与 AI 对话，探索无限可能</p>
        </div>

        <form class="login-form" @submit.prevent="handleSubmit">
          <div class="form-group">
            <label class="form-label" for="username">用户名</label>
            <input
              id="username"
              v-model="form.username"
              type="text"
              class="form-input"
              :class="{ 'has-error': errors.username }"
              placeholder="请输入用户名"
              autocomplete="username"
            />
            <span v-if="errors.username" class="form-error">{{ errors.username }}</span>
          </div>

          <div class="form-group">
            <label class="form-label" for="password">密码</label>
            <input
              id="password"
              v-model="form.password"
              type="password"
              class="form-input"
              :class="{ 'has-error': errors.password }"
              placeholder="请输入密码"
              autocomplete="current-password"
            />
            <span v-if="errors.password" class="form-error">{{ errors.password }}</span>
          </div>

          <button type="submit" class="submit-btn" :disabled="isLoading">
            <span v-if="isLoading" class="loading-spinner"></span>
            <span v-else>登 录</span>
          </button>

          <div class="divider">
            <span>或</span>
          </div>

          <button type="button" class="demo-btn" @click="handleDemo">
            <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
              <polygon points="5 3 19 12 5 21 5 3"/>
            </svg>
            体验 Demo
          </button>
        </form>

        <div class="login-footer">
          <span class="footer-text">还没有账户？</span>
          <router-link to="/register" class="footer-link">立即注册</router-link>
        </div>
      </div>

      <div class="login-decoration">
        <div class="decoration-circle circle-1"></div>
        <div class="decoration-circle circle-2"></div>
        <div class="decoration-circle circle-3"></div>
      </div>
    </div>
  </div>
</template>

<style scoped>
.login-page {
  min-height: 100vh;
  display: flex;
  align-items: center;
  justify-content: center;
  background: linear-gradient(135deg, #0f172a 0%, #1e293b 50%, #0f172a 100%);
  padding: var(--space-lg);
}

.login-container {
  position: relative;
  width: 100%;
  max-width: 420px;
}

.login-card {
  position: relative;
  background: rgba(255, 255, 255, 0.95);
  border-radius: var(--radius-xl);
  padding: var(--space-2xl);
  box-shadow: 0 25px 50px -12px rgba(0, 0, 0, 0.25);
}

.login-header {
  text-align: center;
  margin-bottom: var(--space-xl);
}

.logo {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: var(--space-md);
}

.logo-icon {
  width: 56px;
  height: 56px;
  color: var(--color-primary);
}

.logo-icon svg {
  width: 100%;
  height: 100%;
}

.logo-text {
  font-size: var(--text-2xl);
  font-weight: 700;
  color: var(--color-text);
  letter-spacing: -0.5px;
}

.login-subtitle {
  margin-top: var(--space-sm);
  font-size: var(--text-base);
  color: var(--color-text-secondary);
}

.login-form {
  display: flex;
  flex-direction: column;
  gap: var(--space-lg);
}

.form-group {
  display: flex;
  flex-direction: column;
  gap: var(--space-xs);
}

.form-label {
  font-size: var(--text-sm);
  font-weight: 500;
  color: var(--color-text);
}

.form-input {
  height: var(--input-height);
  padding: 0 var(--space-md);
  font-size: var(--text-base);
  color: var(--color-text);
  background: var(--color-bg-secondary);
  border: 1px solid var(--color-border);
  border-radius: var(--radius-md);
  transition: all var(--transition-fast);
}

.form-input:focus {
  outline: none;
  border-color: var(--color-primary);
  box-shadow: 0 0 0 3px rgba(37, 99, 235, 0.1);
}

.form-input.has-error {
  border-color: var(--color-error);
}

.form-input::placeholder {
  color: var(--color-text-tertiary);
}

.form-error {
  font-size: var(--text-xs);
  color: var(--color-error);
}

.submit-btn {
  height: var(--input-height);
  margin-top: var(--space-sm);
  font-size: var(--text-base);
  font-weight: 600;
  color: white;
  background: linear-gradient(135deg, var(--color-primary) 0%, #4f46e5 100%);
  border-radius: var(--radius-md);
  transition: all var(--transition-fast);
  display: flex;
  align-items: center;
  justify-content: center;
}

.submit-btn:hover:not(:disabled) {
  transform: translateY(-1px);
  box-shadow: 0 4px 12px rgba(37, 99, 235, 0.4);
}

.submit-btn:disabled {
  opacity: 0.7;
  cursor: not-allowed;
}

.loading-spinner {
  width: 20px;
  height: 20px;
  border: 2px solid rgba(255, 255, 255, 0.3);
  border-top-color: white;
  border-radius: 50%;
  animation: spin 0.8s linear infinite;
}

@keyframes spin {
  to {
    transform: rotate(360deg);
  }
}

.divider {
  display: flex;
  align-items: center;
  gap: var(--space-md);
  color: var(--color-text-tertiary);
  font-size: var(--text-sm);
}

.divider::before,
.divider::after {
  content: '';
  flex: 1;
  height: 1px;
  background: var(--color-border);
}

.demo-btn {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: var(--space-sm);
  height: var(--input-height);
  font-size: var(--text-base);
  font-weight: 500;
  color: var(--color-text);
  background: var(--color-bg-secondary);
  border: 1px solid var(--color-border);
  border-radius: var(--radius-md);
  transition: all var(--transition-fast);
}

.demo-btn:hover {
  background: var(--color-bg-tertiary);
  border-color: var(--color-text-tertiary);
}

.demo-btn svg {
  width: 18px;
  height: 18px;
}

.login-footer {
  margin-top: var(--space-xl);
  text-align: center;
}

.footer-text {
  font-size: var(--text-sm);
  color: var(--color-text-secondary);
}

.footer-link {
  margin-left: var(--space-xs);
  font-size: var(--text-sm);
  font-weight: 500;
  color: var(--color-primary);
}

.login-decoration {
  position: absolute;
  top: -100px;
  left: 50%;
  transform: translateX(-50%);
  width: 300px;
  height: 300px;
  pointer-events: none;
  z-index: -1;
}

.decoration-circle {
  position: absolute;
  border-radius: 50%;
  opacity: 0.1;
}

.circle-1 {
  width: 200px;
  height: 200px;
  background: var(--color-primary);
  top: 0;
  left: 0;
}

.circle-2 {
  width: 150px;
  height: 150px;
  background: #8b5cf6;
  bottom: 0;
  right: 0;
}

.circle-3 {
  width: 100px;
  height: 100px;
  background: #06b6d4;
  top: 50%;
  left: 50%;
  transform: translate(-50%, -50%);
}
</style>
