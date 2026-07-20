<template>
  <div class="editor-layout">
    <div class="editor-header">
      <el-button link :icon="ArrowLeft" @click="emit('back')">返回</el-button>
      <el-input
        v-model="form.title"
        class="title-input"
        placeholder="文档标题"
        size="large"
        :bordered="false"
      />
      <div class="header-actions">
        <el-tag :type="getStatusType(doc?.embeddingStatus)" size="small" class="embed-status">
          {{ statusLabel(doc?.embeddingStatus) }}
        </el-tag>
        <el-popover placement="bottom-end" :width="320" trigger="click">
          <template #reference>
            <el-button :icon="Setting" size="small">设置</el-button>
          </template>
          <div class="settings-popover">
            <div class="setting-row">
              <span>公开文档</span>
              <el-switch v-model="form.isPublic" :active-value="1" :inactive-value="0" />
            </div>
            <div class="setting-row">
              <span>分段大小（字符）</span>
              <el-input-number v-model="form.chunkSize" :min="100" :max="2000" :step="50" size="small" />
            </div>
            <div class="setting-row">
              <span>重叠大小（字符）</span>
              <el-input-number v-model="form.chunkOverlap" :min="0" :max="500" :step="10" size="small" />
            </div>
          </div>
        </el-popover>
        <el-checkbox v-model="autoIngest" size="small">立即导入向量</el-checkbox>
        <el-button type="primary" :icon="Check" :loading="saving" @click="handleSave">保存</el-button>
      </div>
    </div>

    <div class="editor-body">
      <MdEditor
        v-model="form.content"
        :theme="'light'"
        :sanitize="(html: string) => html"
        :on-upload-img="handleUploadImg"
        :toolbars="toolbars"
        class="md-editor-full"
      />
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { ArrowLeft, Setting, Check } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import { MdEditor, type ToolbarNames } from 'md-editor-v3'
import 'md-editor-v3/lib/style.css'
import { docApi, uploadImage, type Document } from '../api/rag'

const props = defineProps<{
  docId?: number
  kbId: number
  initialTitle?: string
}>()

const emit = defineEmits<{
  (e: 'back'): void
  (e: 'saved', doc: Document): void
}>()

const doc = ref<Document | null>(null)
const saving = ref(false)
const autoIngest = ref(false)

const form = ref({
  title: props.initialTitle ?? '未命名文档',
  content: '',
  isPublic: 0,
  chunkSize: 500,
  chunkOverlap: 50,
})

const toolbars: ToolbarNames[] = [
  'bold', 'underline', 'italic', '-',
  'strikeThrough', 'title', 'sub', 'sup', 'quote', 'unorderedList', 'orderedList', 'task', '-',
  'codeRow', 'code', 'link', 'image', 'table', 'mermaid', 'katex', '-',
  'revoke', 'next', '=',
  'preview', 'fullscreen',
]

onMounted(async () => {
  if (props.docId) {
    try {
      const d = await docApi.get(props.docId)
      doc.value = d
      form.value.title = d.title
      form.value.content = d.contentMarkdown
      form.value.isPublic = d.isPublic
      form.value.chunkSize = d.chunkSize
      form.value.chunkOverlap = d.chunkOverlap
    } catch (e: any) {
      ElMessage.error('加载文档失败: ' + e.message)
    }
  }
})

async function handleSave() {
  if (!form.value.title.trim()) { ElMessage.warning('请填写文档标题'); return }
  saving.value = true
  try {
    let saved: Document
    if (props.docId) {
      saved = await docApi.save(props.docId, {
        title: form.value.title,
        contentMarkdown: form.value.content,
        isPublic: form.value.isPublic,
        chunkSize: form.value.chunkSize,
        chunkOverlap: form.value.chunkOverlap,
      })
    } else {
      saved = await docApi.create({
        knowledgeBaseId: props.kbId,
        title: form.value.title,
        contentMarkdown: form.value.content,
        isPublic: form.value.isPublic,
        chunkSize: form.value.chunkSize,
        chunkOverlap: form.value.chunkOverlap,
      })
    }
    doc.value = saved
    if (autoIngest.value) {
      await docApi.ingest(saved.id).catch(() => {})
      saved.embeddingStatus = 'PROCESSING'
      doc.value = { ...saved }
      ElMessage.success('保存成功，向量化已提交')
    } else {
      ElMessage.success('保存成功')
    }
    emit('saved', saved)
  } catch (e: any) {
    ElMessage.error('保存失败: ' + e.message)
  } finally {
    saving.value = false
  }
}

async function handleUploadImg(files: File[], callback: (urls: string[]) => void) {
  const urls = await Promise.all(
    files.map(f => uploadImage(f, props.kbId).catch(e => {
      ElMessage.error('图片上传失败: ' + e.message)
      return ''
    }))
  )
  callback(urls.filter(Boolean))
}

function getStatusType(status?: string) {
  return ({ SUCCESS: 'success', FAILED: 'danger', PROCESSING: 'warning', PENDING: 'info' } as any)[status ?? ''] ?? 'info'
}

function statusLabel(status?: string) {
  return ({ SUCCESS: '已向量化', FAILED: '向量化失败', PROCESSING: '向量化中', PENDING: '待向量化' } as any)[status ?? ''] ?? '待向量化'
}
</script>

<style scoped>
.editor-layout {
  display: flex;
  flex-direction: column;
  height: 100%;
  background: #fff;
}

.editor-header {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 10px 16px;
  border-bottom: 1px solid #eee;
  flex-shrink: 0;
}

.title-input { flex: 1; }
:deep(.title-input .el-input__wrapper) { box-shadow: none; font-size: 18px; font-weight: 600; }
:deep(.title-input .el-input__wrapper:hover) { box-shadow: 0 0 0 1px #ddd inset; }

.header-actions { display: flex; align-items: center; gap: 8px; }
.embed-status { cursor: default; }

.settings-popover { display: flex; flex-direction: column; gap: 14px; padding: 4px 0; }
.setting-row { display: flex; align-items: center; justify-content: space-between; gap: 16px; font-size: 13px; }

.editor-body { flex: 1; overflow: hidden; }
.md-editor-full { height: 100% !important; }
</style>
