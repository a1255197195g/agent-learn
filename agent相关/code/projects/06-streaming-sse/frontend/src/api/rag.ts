// RAG知识库功能 API 客户端

export interface KnowledgeBase {
  id: number
  name: string
  description: string
  creatorId: number
  roleCode: string
  createTime: string
  updateTime: string
}

export interface Document {
  id: number
  knowledgeBaseId: number
  title: string
  contentMarkdown: string
  isPublic: number
  chunkSize: number
  chunkOverlap: number
  currentVersion: number
  embeddingStatus: string
  creatorId: number
  createTime: string
  updateTime: string
}

const BASE = '/api/rag'

async function request<T>(url: string, init?: RequestInit): Promise<T> {
  const res = await fetch(url, { credentials: 'include', ...init })
  const json = await res.json()
  if (json.code !== 200) throw new Error(json.message || '请求失败')
  return json.data
}

function postJson(body: unknown) {
  return { method: 'POST', headers: { 'Content-Type': 'application/json' }, body: JSON.stringify(body) }
}

function putJson(body: unknown) {
  return { method: 'PUT', headers: { 'Content-Type': 'application/json' }, body: JSON.stringify(body) }
}

// 知识库
export const kbApi = {
  list: (): Promise<KnowledgeBase[]> => request(`${BASE}/knowledge-bases`),
  get: (id: number): Promise<KnowledgeBase> => request(`${BASE}/knowledge-bases/${id}`),
  create: (name: string, description?: string): Promise<KnowledgeBase> =>
    request(`${BASE}/knowledge-bases`, postJson({ name, description })),
  addMember: (kbId: number, userId: number, roleCode: string): Promise<void> =>
    request(`${BASE}/knowledge-bases/${kbId}/members`, postJson({ userId, roleCode })),
  removeMember: (kbId: number, userId: number): Promise<void> =>
    request(`${BASE}/knowledge-bases/${kbId}/members/${userId}`, { method: 'DELETE' }),
}

// 文档
export const docApi = {
  list: (kbId: number): Promise<Document[]> => request(`${BASE}/documents?knowledgeBaseId=${kbId}`),
  get: (id: number): Promise<Document> => request(`${BASE}/documents/${id}`),
  create: (payload: {
    knowledgeBaseId: number; title: string; contentMarkdown?: string
    isPublic?: number; chunkSize?: number; chunkOverlap?: number
  }): Promise<Document> => request(`${BASE}/documents`, postJson(payload)),
  save: (id: number, payload: {
    title: string; contentMarkdown: string
    isPublic?: number; chunkSize?: number; chunkOverlap?: number
  }): Promise<Document> => request(`${BASE}/documents/${id}`, putJson(payload)),
  delete: (id: number): Promise<void> => request(`${BASE}/documents/${id}`, { method: 'DELETE' }),
  ingest: (id: number): Promise<void> => request(`${BASE}/documents/${id}/ingest`, { method: 'POST' }),
}

// 图片上传
export async function uploadImage(file: File, knowledgeBaseId: number): Promise<string> {
  const form = new FormData()
  form.append('file', file)
  form.append('knowledgeBaseId', String(knowledgeBaseId))
  const res = await fetch(`${BASE}/images/upload`, { method: 'POST', credentials: 'include', body: form })
  const json = await res.json()
  if (json.code !== 200) throw new Error(json.message || '图片上传失败')
  return json.data.url
}
