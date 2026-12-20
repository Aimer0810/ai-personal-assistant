<template>
  <div class="kb">
    <div class="page-header">
      <div class="header-bg"></div>
      <div class="header-content">
        <div class="header-icon">
          <svg width="24" height="24" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.5" stroke-linecap="round" stroke-linejoin="round"><path d="M4 19.5A2.5 2.5 0 0 1 6.5 17H20"/><path d="M6.5 2H20v20H6.5A2.5 2.5 0 0 1 4 19.5v-15A2.5 2.5 0 0 1 6.5 2z"/></svg>
        </div>
        <div>
          <h2>知识库</h2>
          <p class="hint">上传文档，AI 在对话中可自动检索引用</p>
        </div>
      </div>
    </div>

    <div class="upload-zone"
         :class="{ dragging: isDragging, uploading: isUploading }"
         @dragenter.prevent="isDragging = true"
         @dragover.prevent="isDragging = true"
         @dragleave.prevent="isDragging = false"
         @drop.prevent="onDrop">
      <input ref="fileInput" type="file" accept=".pdf,.md,.markdown,.txt" style="display:none" @change="onFileChange" />
      <div class="upload-content">
        <svg width="32" height="32" viewBox="0 0 24 24" fill="none" :stroke="isDragging ? 'var(--accent)' : 'currentColor'" stroke-width="1.5" stroke-linecap="round" stroke-linejoin="round"><path d="M21 15v4a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2v-4"/><polyline points="17 8 12 3 7 8"/><line x1="12" y1="3" x2="12" y2="15"/></svg>
        <p v-if="isUploading" class="upload-text">正在上传并索引...</p>
        <template v-else>
          <p class="upload-text"><strong>拖拽文件到此</strong> 或 <a href="#" @click.prevent="$refs.fileInput.click()">点击选择</a></p>
          <p class="upload-hint">支持 .pdf / .md / .txt · 单文件最大 20MB</p>
        </template>
      </div>
    </div>

    <div v-if="uploadError" class="error-msg">{{ uploadError }}</div>

    <div class="search-zone">
      <h3>知识库检索测试</h3>
      <div class="search-input-row">
        <input v-model="searchQuery" placeholder="输入问题或关键词，测试 RAG 检索效果" @keyup.enter="doSearch" />
        <button @click="doSearch" :disabled="isSearching">
          {{ isSearching ? '检索中...' : '检索' }}
        </button>
      </div>
      <div v-if="searchResults.length > 0" class="search-results">
        <div v-for="(r, i) in searchResults" :key="i" class="hit-card">
          <div class="hit-head">
            <span class="hit-file">{{ r.filename }}</span>
            <span class="hit-score">匹配度 {{ r.score }}</span>
          </div>
          <div class="hit-content">{{ r.content }}</div>
        </div>
      </div>
      <div v-else-if="searchedOnce && !isSearching" class="empty-search">没有找到相关内容</div>
    </div>

    <div class="doc-list">
      <div class="doc-list-header">
        <h3>已上传文档</h3>
        <span class="doc-count">{{ docs.length }}</span>
      </div>
      <div v-if="docs.length === 0" class="empty">
        <p>还没有上传任何文档</p>
      </div>
      <div v-else class="doc-items">
        <div v-for="d in docs" :key="d.id" class="doc-item">
          <div class="doc-icon" :class="'type-' + d.fileType">{{ d.fileType.toUpperCase() }}</div>
          <div class="doc-main">
            <div class="doc-name">{{ d.filename }}</div>
            <div class="doc-meta">
              <span :class="'status-' + d.status">
                <template v-if="d.status === 'ready'">已就绪 · {{ d.chunkCount }} 片段</template>
                <template v-else-if="d.status === 'processing'">索引中...</template>
                <template v-else>失败: {{ d.errorMessage }}</template>
              </span>
              <span>{{ formatSize(d.fileSize) }}</span>
            </div>
          </div>
          <button class="delete-btn" @click="removeDoc(d.id)" title="删除">
            <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.5" stroke-linecap="round" stroke-linejoin="round"><polyline points="3 6 5 6 21 6"/><path d="M19 6v14a2 2 0 0 1-2 2H7a2 2 0 0 1-2-2V6m3 0V4a2 2 0 0 1 2-2h4a2 2 0 0 1 2 2v2"/></svg>
          </button>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted, onBeforeUnmount } from 'vue'
import http from '../services/http.js'

const fileInput = ref(null)
const docs = ref([])
const isDragging = ref(false)
const isUploading = ref(false)
const uploadError = ref('')
const searchQuery = ref('')
const searchResults = ref([])
const isSearching = ref(false)
const searchedOnce = ref(false)
let pollTimer = null

async function loadDocs() {
  try {
    const { data } = await http.get('/api/kb/documents')
    docs.value = data
    if (docs.value.some(d => d.status === 'processing')) startPolling()
    else stopPolling()
  } catch (e) { console.warn(e) }
}
function startPolling() { if (!pollTimer) pollTimer = setInterval(loadDocs, 2000) }
function stopPolling() { if (pollTimer) { clearInterval(pollTimer); pollTimer = null } }
function onFileChange(e) { const file = e.target.files[0]; if (file) doUpload(file); e.target.value = '' }
function onDrop(e) { isDragging.value = false; const file = e.dataTransfer.files[0]; if (file) doUpload(file) }

async function doUpload(file) {
  uploadError.value = ''; isUploading.value = true
  try {
    const fd = new FormData(); fd.append('file', file)
    await http.post('/api/kb/upload', fd, { headers: { 'Content-Type': 'multipart/form-data' } })
    await loadDocs()
  } catch (e) { uploadError.value = e?.response?.data?.error || e.message || '上传失败' }
  finally { isUploading.value = false }
}
async function removeDoc(id) {
  if (!confirm('确定删除该文档？')) return
  try { await http.delete(`/api/kb/documents/${id}`); await loadDocs() }
  catch (e) { uploadError.value = e?.response?.data?.error || '删除失败' }
}
async function doSearch() {
  if (!searchQuery.value.trim()) return
  isSearching.value = true; searchedOnce.value = true
  try {
    const { data } = await http.get('/api/kb/search', { params: { q: searchQuery.value, k: 5 } })
    searchResults.value = data
  } catch (e) { searchResults.value = []; uploadError.value = e?.response?.data?.error || '检索失败' }
  finally { isSearching.value = false }
}
function formatSize(b) { if (b < 1024) return b + ' B'; if (b < 1024*1024) return (b/1024).toFixed(1) + ' KB'; return (b/1024/1024).toFixed(2) + ' MB' }

onMounted(loadDocs)
onBeforeUnmount(stopPolling)
</script>

<style scoped>
.kb { flex: 1; overflow-y: auto; padding: 28px 36px; max-width: 800px; margin: 0 auto; width: 100%; }
.page-header {
  position: relative; border-radius: 18px; overflow: hidden;
  margin-bottom: 24px; padding: 24px 24px 20px;
}
.header-bg {
  position: absolute; inset: 0;
  background: linear-gradient(135deg, rgba(6,182,212,0.06) 0%, rgba(14,165,233,0.04) 100%);
  border: 1px solid var(--border-color); border-radius: 18px;
}
.header-content { position: relative; display: flex; align-items: center; gap: 14px; }
.header-icon {
  width: 44px; height: 44px; border-radius: 12px;
  background: rgba(6,182,212,0.1); color: #06b6d4;
  display: flex; align-items: center; justify-content: center;
}
.page-header h2 { font-size: 20px; font-weight: 700; letter-spacing: -0.3px; margin-bottom: 2px; }
.hint { color: var(--text-secondary); font-size: 13px; margin: 0; }

.upload-zone {
  border: 2px dashed var(--border-color); border-radius: var(--radius);
  padding: 36px; text-align: center; cursor: pointer;
  transition: all var(--transition); background: var(--bg-card);
}
.upload-zone.dragging { border-color: var(--accent); background: var(--accent-soft); }
.upload-zone.uploading { opacity: 0.6; pointer-events: none; }
.upload-content { display: flex; flex-direction: column; align-items: center; gap: 10px; color: var(--text-secondary); }
.upload-text { font-size: 14px; margin: 0; }
.upload-text a { color: var(--accent); font-weight: 500; }
.upload-hint { font-size: 12px; color: var(--text-tertiary); margin: 0; }

.error-msg { margin-top: 12px; padding: 10px 14px; border-radius: var(--radius-sm); background: var(--danger-soft); color: var(--danger); font-size: 13px; }

.search-zone { margin-top: 28px; }
.search-zone h3 { font-size: 14px; font-weight: 600; margin: 0 0 10px; color: var(--text-primary); }
.search-input-row { display: flex; gap: 8px; }
.search-input-row input {
  flex: 1; padding: 10px 14px; border-radius: var(--radius-sm);
  background: var(--bg-card); border: 1px solid var(--border-color);
  color: var(--text-primary); font-size: 13px; outline: none;
  transition: border-color var(--transition);
}
.search-input-row input:focus { border-color: var(--accent); }
.search-input-row button {
  padding: 10px 18px; border-radius: var(--radius-sm); border: none;
  background: var(--accent); color: #fff; cursor: pointer;
  font-size: 13px; font-weight: 600; font-family: var(--font-sans);
  transition: all var(--transition);
}
.search-input-row button:hover { background: var(--accent-hover); }
.search-input-row button:disabled { opacity: 0.5; }

.search-results { margin-top: 14px; display: flex; flex-direction: column; gap: 8px; }
.hit-card { padding: 14px; border-radius: var(--radius-sm); background: var(--bg-card); border: 1px solid var(--border-color); }
.hit-head { display: flex; justify-content: space-between; font-size: 12px; margin-bottom: 6px; }
.hit-file { color: var(--accent); font-weight: 600; }
.hit-score { color: var(--text-tertiary); }
.hit-content { font-size: 13px; line-height: 1.6; white-space: pre-wrap; color: var(--text-secondary); }
.empty-search { padding: 20px; color: var(--text-tertiary); text-align: center; font-size: 13px; }

.doc-list { margin-top: 32px; }
.doc-list-header { display: flex; align-items: center; gap: 10px; margin-bottom: 12px; }
.doc-list-header h3 { font-size: 14px; font-weight: 600; color: var(--text-primary); }
.doc-count { font-size: 11px; background: var(--accent-soft); color: var(--accent); padding: 2px 8px; border-radius: 10px; font-weight: 600; }
.empty { padding: 24px; text-align: center; color: var(--text-tertiary); font-size: 13px; }
.doc-items { display: flex; flex-direction: column; gap: 6px; }
.doc-item {
  display: flex; align-items: center; gap: 12px;
  padding: 12px 14px; border-radius: var(--radius-sm);
  background: var(--bg-card); border: 1px solid var(--border-color);
  transition: border-color var(--transition);
}
.doc-item:hover { border-color: var(--border-hover); }
.doc-icon {
  width: 36px; height: 36px; border-radius: 8px;
  display: flex; align-items: center; justify-content: center;
  font-size: 10px; font-weight: 700; flex-shrink: 0;
  background: var(--accent-soft); color: var(--accent);
}
.type-pdf { background: rgba(239,68,68,0.1); color: #ef4444; }
.type-md, .type-markdown { background: rgba(16,185,129,0.1); color: #10b981; }
.doc-main { flex: 1; min-width: 0; }
.doc-name { font-size: 13px; font-weight: 600; white-space: nowrap; overflow: hidden; text-overflow: ellipsis; color: var(--text-primary); }
.doc-meta { display: flex; gap: 12px; margin-top: 3px; font-size: 11px; color: var(--text-tertiary); }
.status-ready { color: var(--success); }
.status-processing { color: var(--warning); }
.status-failed { color: var(--danger); }
.delete-btn {
  width: 32px; height: 32px; border-radius: 8px; border: none;
  background: transparent; color: var(--text-tertiary); cursor: pointer;
  display: flex; align-items: center; justify-content: center;
  transition: all var(--transition);
}
.delete-btn:hover { background: var(--danger-soft); color: var(--danger); }

@media (max-width: 700px) {
  .kb { padding: 16px 12px 24px; }
  .page-header { padding: 16px 14px; margin-bottom: 16px; }
  .page-header h2 { font-size: 18px; }
  .header-icon { width: 38px; height: 38px; }
  .upload-zone { padding: 26px 14px; }
  .search-zone { margin-top: 20px; }
  .search-input-row button { padding: 10px 14px; }
  .search-input-row input { min-width: 0; }
  .doc-list { margin-top: 22px; }
  .doc-item { padding: 10px 12px; gap: 10px; }
  .delete-btn { width: 40px; height: 40px; }
  .doc-meta { flex-wrap: wrap; gap: 4px 12px; }
  .hit-head { gap: 8px; }
  .hit-card { padding: 12px; }
}
</style>
