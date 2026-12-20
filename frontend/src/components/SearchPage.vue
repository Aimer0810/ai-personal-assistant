<template>
  <div class="page">
    <div class="page-header">
      <div class="header-bg"></div>
      <div class="header-content">
        <div class="header-icon">
          <svg width="24" height="24" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.5" stroke-linecap="round" stroke-linejoin="round"><circle cx="11" cy="11" r="8"/><line x1="21" y1="21" x2="16.65" y2="16.65"/></svg>
        </div>
        <div>
          <h2>联网搜索</h2>
          <p class="hint">输入关键词，获取互联网实时结果</p>
        </div>
      </div>
    </div>

    <div class="input-row">
      <input v-model="query" placeholder="搜索关键词，例如：Vue 3 组合式 API" @keyup.enter="doSearch" />
      <button class="search-btn" @click="doSearch" :disabled="loading">
        <span v-if="loading" class="spinner"></span>
        <svg v-else width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><circle cx="11" cy="11" r="8"/><line x1="21" y1="21" x2="16.65" y2="16.65"/></svg>
        <span>{{ loading ? '搜索中' : '搜索' }}</span>
      </button>
    </div>

    <div v-if="error" class="error">{{ error }}</div>

    <!-- 搜索结果卡片列表 -->
    <div v-if="results.length > 0" class="results-list">
      <div class="results-header">
        <span class="results-count">找到 {{ results.length }} 条结果</span>
      </div>
      <a
        v-for="(item, idx) in results"
        :key="idx"
        class="result-card"
        :href="item.url || undefined"
        :target="item.url ? '_blank' : undefined"
        :rel="item.url ? 'noopener' : undefined"
      >
        <div class="result-url" v-if="item.url">{{ formatUrl(item.url) }}</div>
        <h3 class="result-title">{{ item.title }}</h3>
        <p class="result-snippet">{{ item.snippet }}</p>
      </a>
    </div>

    <!-- 原始文本（解析失败时的 fallback） -->
    <div v-else-if="rawText && !loading" class="result-card-raw">
      <pre class="result-text">{{ rawText }}</pre>
    </div>

    <div v-else-if="searched && !loading" class="empty-state">
      <svg width="40" height="40" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1" stroke-linecap="round" stroke-linejoin="round"><circle cx="11" cy="11" r="8"/><line x1="21" y1="21" x2="16.65" y2="16.65"/><line x1="8" y1="11" x2="14" y2="11"/></svg>
      <p>没有找到相关结果</p>
    </div>
  </div>
</template>

<script setup>
import { ref } from 'vue'
import http from '../services/http.js'

const query = ref('')
const loading = ref(false)
const error = ref('')
const rawText = ref('')
const results = ref([])
const searched = ref(false)

function parseResults(text) {
  if (!text) return []
  const items = []
  // 匹配 "数字. 【标题】" 或 "数字. 标题" 的模式
  const parts = text.split(/\n(?=\d+\.\s)/).filter(Boolean)

  for (const part of parts) {
    const item = { title: '', snippet: '', url: '' }

    // 提取标题：【xxx】或第一个换行前的内容
    const titleMatch = part.match(/^\d+\.\s*(?:【(.+?)】|(.+?))\s*\n/s)
    if (titleMatch) {
      item.title = (titleMatch[1] || titleMatch[2] || '').trim()
    }

    // 提取 URL：来源: xxx
    const urlMatch = part.match(/来源:\s*(https?:\/\/\S+)/)
    if (urlMatch) {
      item.url = urlMatch[1]
    }

    // 提取摘要：标题和来源之间的内容
    let snippet = part
    // 去掉序号和标题
    snippet = snippet.replace(/^\d+\.\s*(?:【.+?】|.+?)\s*\n/s, '')
    // 去掉来源行
    snippet = snippet.replace(/\n?来源:\s*https?:\/\/\S+/g, '')
    // 清理多余空白
    snippet = snippet.replace(/\n+/g, ' ').trim()
    // 截断过长内容
    if (snippet.length > 250) snippet = snippet.substring(0, 250) + '...'
    item.snippet = snippet

    if (item.title) {
      items.push(item)
    }
  }
  return items.slice(0, 5)
}

function formatUrl(url) {
  try {
    const u = new URL(url)
    return u.hostname
  } catch {
    return url
  }
}

async function doSearch() {
  if (!query.value.trim()) return
  loading.value = true; error.value = ''; searched.value = true; results.value = []; rawText.value = ''
  try {
    const { data } = await http.post('/api/tools/web_search/invoke', {
      query: query.value, count: 8
    })
    if (data.success === false) { error.value = data.content || '搜索失败'; return }
    const text = data.content || ''
    rawText.value = text
    results.value = parseResults(text)
  } catch (e) {
    error.value = e?.response?.data?.error || e.message
  } finally { loading.value = false }
}
</script>

<style scoped>
.page { flex: 1; overflow-y: auto; padding: 28px 36px; max-width: 800px; margin: 0 auto; width: 100%; }
.page-header {
  position: relative; border-radius: 18px; overflow: hidden;
  margin-bottom: 24px; padding: 24px 24px 20px;
}
.header-bg {
  position: absolute; inset: 0;
  background: linear-gradient(135deg, rgba(245,158,11,0.06) 0%, rgba(249,115,22,0.04) 100%);
  border: 1px solid var(--border-color); border-radius: 18px;
}
.header-content { position: relative; display: flex; align-items: center; gap: 14px; }
.header-icon {
  width: 44px; height: 44px; border-radius: 12px;
  background: rgba(245,158,11,0.1); color: #f59e0b;
  display: flex; align-items: center; justify-content: center;
}
.page-header h2 { font-size: 20px; font-weight: 700; letter-spacing: -0.3px; margin-bottom: 2px; }
.hint { color: var(--text-secondary); font-size: 13px; margin: 0; }

.input-row { display: flex; gap: 10px; margin-bottom: 16px; }
.input-row input {
  flex: 1; padding: 12px 16px; border-radius: var(--radius-sm);
  background: var(--bg-card); border: 1px solid var(--border-color);
  color: var(--text-primary); font-size: 14px; outline: none;
  font-family: var(--font-sans); transition: border-color var(--transition);
}
.input-row input:focus { border-color: var(--accent); }
.search-btn {
  display: inline-flex; align-items: center; gap: 8px;
  padding: 12px 22px; border-radius: var(--radius-sm); border: none;
  background: var(--accent); color: #fff;
  font-size: 13px; font-weight: 600; cursor: pointer;
  font-family: var(--font-sans); transition: all var(--transition);
}
.search-btn:hover { background: var(--accent-hover); }
.search-btn:disabled { opacity: 0.6; cursor: not-allowed; }
.spinner {
  width: 14px; height: 14px; border: 2px solid rgba(255,255,255,0.3);
  border-top-color: #fff; border-radius: 50%;
  animation: spin 0.6s linear infinite;
}

.error {
  margin-bottom: 12px; padding: 10px 14px; border-radius: var(--radius-sm);
  background: var(--danger-soft); color: var(--danger); font-size: 13px;
}

/* Results List */
.results-list { display: flex; flex-direction: column; gap: 4px; }
.results-header { margin-bottom: 8px; }
.results-count { font-size: 12px; color: var(--text-tertiary); }

.result-card {
  display: block; padding: 16px 18px; border-radius: var(--radius);
  background: var(--bg-card); border: 1px solid var(--border-color);
  text-decoration: none; color: inherit;
  transition: all var(--transition);
}
.result-card:hover {
  border-color: var(--border-hover); box-shadow: var(--shadow-sm);
  transform: translateY(-1px);
}
.result-url {
  font-size: 12px; color: var(--success); margin-bottom: 4px;
  display: flex; align-items: center; gap: 6px;
}
.result-url::before {
  content: ''; width: 14px; height: 14px;
  background: var(--success-soft); border-radius: 4px;
  flex-shrink: 0;
}
.result-title {
  font-size: 15px; font-weight: 600; color: var(--text-primary);
  margin: 0 0 6px; line-height: 1.4;
  display: -webkit-box; -webkit-line-clamp: 2;
  -webkit-box-orient: vertical; overflow: hidden;
}
.result-card:hover .result-title { color: var(--accent); }
.result-snippet {
  font-size: 13px; color: var(--text-secondary); margin: 0;
  line-height: 1.65;
  display: -webkit-box; -webkit-line-clamp: 3;
  -webkit-box-orient: vertical; overflow: hidden;
}

/* Raw fallback */
.result-card-raw {
  padding: 18px 20px; border-radius: var(--radius);
  background: var(--bg-card); border: 1px solid var(--border-color);
}
.result-text {
  margin: 0; font-size: 13px; line-height: 1.7;
  white-space: pre-wrap; word-wrap: break-word;
  font-family: var(--font-sans); color: var(--text-primary);
}

.empty-state {
  display: flex; flex-direction: column; align-items: center; gap: 12px;
  padding: 48px 20px; color: var(--text-tertiary);
}
.empty-state p { font-size: 14px; }

@keyframes spin { to { transform: rotate(360deg); } }

@media (max-width: 700px) {
  .page { padding: 16px 12px 24px; }
  .page-header { padding: 16px 14px; margin-bottom: 16px; }
  .page-header h2 { font-size: 18px; }
  .header-icon { width: 38px; height: 38px; }
  .input-row { gap: 8px; }
  .input-row input { min-width: 0; }
  .search-btn { padding: 12px 14px; min-height: 44px; }
  .result-card { padding: 14px; }
  .result-card-raw { padding: 14px; }
  .empty-state { padding: 36px 12px; }
}
</style>
