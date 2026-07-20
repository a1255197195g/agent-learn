<template>
  <div :class="dialog ? 'login-dialog-wrap' : 'login-page'">
    <div :class="dialog ? 'login-card-flat' : 'login-card'">
      <div class="logo">
        <el-icon class="logo-icon"><MagicStick /></el-icon>
        <span class="logo-text">AI 助手</span>
      </div>

      <el-tabs v-model="activeTab" class="auth-tabs">
        <el-tab-pane label="登录" name="login">
          <el-form @submit.prevent="handleLogin" class="auth-form">
            <el-form-item>
              <el-input v-model="loginForm.username" placeholder="用户名" :prefix-icon="User" />
            </el-form-item>
            <el-form-item>
              <el-input v-model="loginForm.password" type="password" placeholder="密码"
                :prefix-icon="Lock" show-password @keydown.enter="handleLogin" />
            </el-form-item>
            <el-button type="primary" class="submit-btn" :loading="loading" @click="handleLogin">
              登录
            </el-button>
          </el-form>
        </el-tab-pane>

        <el-tab-pane label="注册" name="register">
          <el-form @submit.prevent="handleRegister" class="auth-form">
            <el-form-item>
              <el-input v-model="registerForm.username" placeholder="用户名（3-20位）" :prefix-icon="User" />
            </el-form-item>
            <el-form-item>
              <el-input v-model="registerForm.nickname" placeholder="昵称（可选）" :prefix-icon="EditPen" />
            </el-form-item>
            <el-form-item>
              <el-input v-model="registerForm.password" type="password" placeholder="密码（6-32位）"
                :prefix-icon="Lock" show-password @keydown.enter="handleRegister" />
            </el-form-item>
            <el-button type="primary" class="submit-btn" :loading="loading" @click="handleRegister">
              注册
            </el-button>
          </el-form>
        </el-tab-pane>
      </el-tabs>

      <p v-if="errorMsg" class="error-msg">{{ errorMsg }}</p>

      <div class="guest-hint">
        <el-button link @click="$emit('skip')">以游客身份继续</el-button>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive } from 'vue'
import { MagicStick, User, Lock, EditPen } from '@element-plus/icons-vue'
import { useAuth } from '../composables/useAuth'

defineProps<{ dialog?: boolean }>()
const emit = defineEmits<{ (e: 'success'): void; (e: 'skip'): void }>()

const { login, register } = useAuth()
const activeTab = ref('login')
const loading = ref(false)
const errorMsg = ref('')

const loginForm = reactive({ username: '', password: '' })
const registerForm = reactive({ username: '', password: '', nickname: '' })

async function handleLogin() {
  if (!loginForm.username || !loginForm.password) {
    errorMsg.value = '请填写用户名和密码'
    return
  }
  loading.value = true
  errorMsg.value = ''
  try {
    await login(loginForm.username, loginForm.password)
    emit('success')
  } catch (e: unknown) {
    errorMsg.value = e instanceof Error ? e.message : '登录失败'
  } finally {
    loading.value = false
  }
}

async function handleRegister() {
  if (!registerForm.username || !registerForm.password) {
    errorMsg.value = '请填写用户名和密码'
    return
  }
  loading.value = true
  errorMsg.value = ''
  try {
    await register(registerForm.username, registerForm.password, registerForm.nickname)
    // 注册成功后自动登录
    await login(registerForm.username, registerForm.password)
    emit('success')
  } catch (e: unknown) {
    errorMsg.value = e instanceof Error ? e.message : '注册失败'
  } finally {
    loading.value = false
  }
}
</script>

<style scoped>
.login-page {
  min-height: 100vh;
  display: flex;
  align-items: center;
  justify-content: center;
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
}

.login-card {
  width: 380px;
  background: #fff;
  border-radius: 16px;
  padding: 36px 32px 28px;
  box-shadow: 0 20px 60px rgba(0, 0, 0, 0.15);
}

/* 弹窗模式：无背景包装，紧凑内边距 */
.login-dialog-wrap { width: 100%; }
.login-card-flat { width: 100%; padding: 8px 4px 0; }
.login-card-flat .logo { margin-bottom: 20px; }

.logo {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 10px;
  margin-bottom: 28px;
}

.logo-icon {
  font-size: 32px;
  color: #667eea;
}

.logo-text {
  font-size: 22px;
  font-weight: 700;
  color: #303133;
}

.auth-tabs :deep(.el-tabs__header) {
  margin-bottom: 20px;
}

.auth-form {
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.submit-btn {
  width: 100%;
  margin-top: 8px;
  height: 40px;
  font-size: 15px;
}

.error-msg {
  color: #f56c6c;
  font-size: 13px;
  text-align: center;
  margin: 8px 0 0;
}

.guest-hint {
  text-align: center;
  margin-top: 16px;
  padding-top: 16px;
  border-top: 1px solid #f0f0f0;
}
</style>
