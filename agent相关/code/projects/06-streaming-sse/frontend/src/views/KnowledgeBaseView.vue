<template>
  <div class="kb-layout">
    <!-- 知识库列表 -->
    <div v-if="!selectedKb" class="kb-list-page">
      <div class="kb-header">
        <h2>知识库</h2>
        <el-button type="primary" :icon="Plus" @click="showCreateDialog = true">新建知识库</el-button>
      </div>

      <div v-if="loading" class="loading-wrap">
        <el-icon class="is-loading"><Loading /></el-icon>
      </div>
      <el-empty v-else-if="kbList.length === 0" description="暂无知识库，点击右上角新建" />
      <div v-else class="kb-grid">
        <div v-for="kb in kbList" :key="kb.id" class="kb-card" @click="openKb(kb)">
          <div class="kb-card-header">
            <el-icon class="kb-icon"><Collection /></el-icon>
            <el-tag size="small" :type="kb.roleCode === 'KB_OWNER' ? 'warning' : 'info'">
              {{ kb.roleCode === 'KB_OWNER' ? '所有者' : '成员' }}
            </el-tag>
          </div>
          <div class="kb-name">{{ kb.name }}</div>
          <div class="kb-desc">{{ kb.description || '暂无描述' }}</div>
        </div>
      </div>
    </div>

    <!-- 知识库文档列表 -->
    <div v-else class="kb-detail-page">
      <div class="kb-detail-header">
        <div class="breadcrumb">
          <el-button link :icon="ArrowLeft" @click="selectedKb = null">知识库</el-button>
          <span class="sep">/</span>
          <span class="current">{{ selectedKb.name }}</span>
        </div>
        <el-button type="primary" :icon="Plus" @click="handleCreateDoc">新建文档</el-button>
      </div>

      <div v-if="docsLoading" class="loading-wrap">
        <el-icon class="is-loading"><Loading /></el-icon>
      </div>
      <el-empty v-else-if="docs.length === 0" description="暂无文档，点击右上角新建" />
      <div v-else class="doc-list">
        <div v-for="doc in docs" :key="doc.id" class="doc-item">
          <div class="doc-info" @click="emit('edit-doc', doc.id, selectedKb!.id)">
            <el-icon class="doc-icon"><Document /></el-icon>
            <div class="doc-meta">
              <div class="doc-title">{{ doc.title }}</div>
              <div class="doc-sub">
                <el-tag size="small" :type="getStatusType(doc.embeddingStatus)" class="status-tag">
                  {{ statusLabel(doc.embeddingStatus) }}
                </el-tag>
                <el-tag v-if="doc.isPublic" size="small" type="success">公开</el-tag>
                <span class="doc-time">v{{ doc.currentVersion }} · {{ formatTime(doc.updateTime) }}</span>
              </div>
            </div>
          </div>
          <div class="doc-actions">
            <el-button link :icon="Upload" title="导入向量" @click.stop="handleIngest(doc)" />
            <el-button link :icon="Edit" @click.stop="emit('edit-doc', doc.id, selectedKb!.id)" />
            <el-popconfirm title="确认删除该文档？" @confirm="handleDeleteDoc(doc.id)">
              <template #reference>
                <el-button link :icon="Delete" type="danger" @click.stop />
              </template>
            </el-popconfirm>
          </div>
        </div>
      </div>
    </div>

    <!-- 新建知识库对话框 -->
    <el-dialog v-model="showCreateDialog" title="新建知识库" width="440px" :close-on-click-modal="false">
      <el-form :model="createForm" label-width="80px">
        <el-form-item label="名称">
          <el-input v-model="createForm.name" placeholder="请输入知识库名称" maxlength="128" show-word-limit />
        </el-form-item>
        <el-form-item label="描述">
          <el-input v-model="createForm.description" type="textarea" :rows="3"
            placeholder="可选，描述知识库用途" maxlength="512" show-word-limit />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="showCreateDialog = false">取消</el-button>
        <el-button type="primary" :loading="creating" @click="handleCreate">创建</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { ref } from 'vue'
import { Plus, Loading, Collection, ArrowLeft, Document, Edit, Delete, Upload } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import { kbApi, docApi, type KnowledgeBase, type Document as KbDocument } from '../api/rag'

const emit = defineEmits<{
  (e: 'edit-doc', docId: number, kbId: number): void
  (e: 'new-doc', kbId: number): void
}>()

const loading = ref(false)
const kbList = ref<KnowledgeBase[]>([])
const selectedKb = ref<KnowledgeBase | null>(null)
const docs = ref<KbDocument[]>([])
const docsLoading = ref(false)

const showCreateDialog = ref(false)
const creating = ref(false)
const createForm = ref({ name: '', description: '' })

async function loadKbList() {
  loading.value = true
  try { kbList.value = await kbApi.list() }
  catch (e: any) { ElMessage.error(e.message) }
  finally { loading.value = false }
}

async function openKb(kb: KnowledgeBase) {
  selectedKb.value = kb
  docsLoading.value = true
  try { docs.value = await docApi.list(kb.id) }
  catch (e: any) { ElMessage.error(e.message) }
  finally { docsLoading.value = false }
}

async function handleCreate() {
  if (!createForm.value.name.trim()) { ElMessage.warning('请输入知识库名称'); return }
  creating.value = true
  try {
    const kb = await kbApi.create(createForm.value.name.trim(), createForm.value.description.trim() || undefined)
    kbList.value.unshift(kb)
    showCreateDialog.value = false
    createForm.value = { name: '', description: '' }
    ElMessage.success('创建成功')
  } catch (e: any) {
    ElMessage.error(e.message)
  } finally {
    creating.value = false
  }
}

function handleCreateDoc() {
  if (selectedKb.value) emit('new-doc', selectedKb.value.id)
}

async function handleDeleteDoc(docId: number) {
  try {
    await docApi.delete(docId)
    docs.value = docs.value.filter(d => d.id !== docId)
    ElMessage.success('删除成功')
  } catch (e: any) {
    ElMessage.error(e.message)
  }
}

async function handleIngest(doc: KbDocument) {
  try {
    await docApi.ingest(doc.id)
    doc.embeddingStatus = 'PROCESSING'
    ElMessage.success('已提交向量化，请稍后刷新查看状态')
  } catch (e: any) {
    ElMessage.error(e.message)
  }
}

function getStatusType(status: string) {
  return { SUCCESS: 'success', FAILED: 'danger', PROCESSING: 'warning', PENDING: 'info' }[status] ?? 'info'
}

function statusLabel(status: string) {
  return { SUCCESS: '已向量化', FAILED: '向量化失败', PROCESSING: '向量化中', PENDING: '待向量化' }[status] ?? status
}

function formatTime(t: string) {
  return new Date(t).toLocaleDateString('zh-CN', { month: '2-digit', day: '2-digit', hour: '2-digit', minute: '2-digit' })
}

loadKbList()
</script>

<style scoped>
.kb-layout { height: 100vh; background: #f5f6fa; }

.kb-list-page, .kb-detail-page {
  max-width: 900px;
  margin: 0 auto;
  padding: 32px 24px;
}

.kb-header, .kb-detail-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 24px;
}

.kb-header h2 { font-size: 22px; font-weight: 600; color: #1a1a2e; }

.breadcrumb { display: flex; align-items: center; gap: 8px; font-size: 15px; }
.sep { color: #aaa; }
.current { font-weight: 600; color: #1a1a2e; }

.loading-wrap { display: flex; justify-content: center; padding: 60px; font-size: 28px; color: #aaa; }

.kb-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(260px, 1fr));
  gap: 16px;
}

.kb-card {
  background: #fff;
  border-radius: 12px;
  padding: 20px;
  cursor: pointer;
  transition: box-shadow .2s, transform .2s;
  border: 1px solid #eee;
}
.kb-card:hover { box-shadow: 0 4px 20px rgba(0,0,0,.1); transform: translateY(-2px); }

.kb-card-header { display: flex; align-items: center; justify-content: space-between; margin-bottom: 12px; }
.kb-icon { font-size: 24px; color: #5b73de; }
.kb-name { font-size: 16px; font-weight: 600; color: #1a1a2e; margin-bottom: 6px; white-space: nowrap; overflow: hidden; text-overflow: ellipsis; }
.kb-desc { font-size: 13px; color: #888; white-space: nowrap; overflow: hidden; text-overflow: ellipsis; }

.doc-list { display: flex; flex-direction: column; gap: 8px; }

.doc-item {
  display: flex;
  align-items: center;
  justify-content: space-between;
  background: #fff;
  border-radius: 10px;
  padding: 14px 16px;
  border: 1px solid #eee;
  cursor: pointer;
  transition: box-shadow .15s;
}
.doc-item:hover { box-shadow: 0 2px 10px rgba(0,0,0,.08); }

.doc-info { display: flex; align-items: center; gap: 12px; flex: 1; min-width: 0; }
.doc-icon { font-size: 20px; color: #5b73de; flex-shrink: 0; }
.doc-meta { min-width: 0; }
.doc-title { font-size: 15px; font-weight: 500; color: #1a1a2e; white-space: nowrap; overflow: hidden; text-overflow: ellipsis; }
.doc-sub { display: flex; align-items: center; gap: 8px; margin-top: 4px; font-size: 12px; color: #888; }
.status-tag { font-size: 11px; }
.doc-time { color: #bbb; }

.doc-actions { display: flex; align-items: center; gap: 4px; flex-shrink: 0; }
</style>
