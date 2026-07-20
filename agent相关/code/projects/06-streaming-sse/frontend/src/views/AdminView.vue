<template>
  <div>
    <template v-if="authChecked">
      <LoginView v-if="showLogin" @success="handleAuthSuccess" @skip="showLogin = false" />
      <template v-else>
        <div class="admin-nav">
          <div class="nav-left">
            <span class="admin-logo">管理后台</span>
          </div>
          <div class="nav-right">
            <a href="/" class="back-link">返回前台</a>
            <template v-if="user">
              <el-avatar :size="28">{{ (user.nickname || user.username)[0] }}</el-avatar>
              <span class="nav-username">{{ user.nickname || user.username }}</span>
              <el-button link size="small" @click="handleLogout">退出</el-button>
            </template>
          </div>
        </div>

        <div class="admin-content">
          <div v-if="!user" class="login-hint">
            <el-result icon="warning" title="请先登录" sub-title="管理后台需要登录后使用">
              <template #extra>
                <el-button type="primary" @click="showLogin = true">去登录</el-button>
              </template>
            </el-result>
          </div>
          <DocumentEditorView
            v-else-if="editorState.open"
            :doc-id="editorState.docId"
            :kb-id="editorState.kbId"
            :initial-title="editorState.newTitle"
            @back="closeEditor"
            @saved="handleDocSaved"
          />
          <KnowledgeBaseView
            v-else
            @edit-doc="openEditor"
            @new-doc="openNewDoc"
          />
        </div>
      </template>
    </template>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted } from 'vue'
import LoginView from './LoginView.vue'
import KnowledgeBaseView from './KnowledgeBaseView.vue'
import DocumentEditorView from './DocumentEditorView.vue'
import { useAuth } from '../composables/useAuth'
import type { Document } from '../api/rag'

const { user, authChecked, checkAuth, logout } = useAuth()
const showLogin = ref(false)

const editorState = ref<{
  open: boolean
  docId?: number
  kbId: number
  newTitle?: string
}>({ open: false, kbId: 0 })

onMounted(async () => {
  await checkAuth()
  showLogin.value = !user.value
})

function handleAuthSuccess() {
  showLogin.value = false
}

async function handleLogout() {
  await logout()
  showLogin.value = true
}

function openEditor(docId: number, kbId: number) {
  editorState.value = { open: true, docId, kbId }
}

function openNewDoc(kbId: number) {
  editorState.value = { open: true, kbId, newTitle: '未命名文档' }
}

function closeEditor() {
  editorState.value = { open: false, kbId: 0 }
}

function handleDocSaved(_doc: Document) {}
</script>

<style scoped>
.admin-nav {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 0 16px;
  height: 48px;
  background: #1a1a2e;
  color: #fff;
  position: sticky;
  top: 0;
  z-index: 100;
}

.nav-left { display: flex; align-items: center; gap: 16px; }
.admin-logo { font-size: 16px; font-weight: 700; color: #a78bfa; }

.nav-right { display: flex; align-items: center; gap: 10px; font-size: 14px; }
.back-link { color: #a0aec0; font-size: 13px; text-decoration: none; }
.back-link:hover { color: #fff; }
.nav-username { color: #a0aec0; font-size: 13px; }

.admin-content { height: calc(100vh - 48px); overflow: hidden; }

.login-hint { display: flex; align-items: center; justify-content: center; height: 100%; }
</style>
