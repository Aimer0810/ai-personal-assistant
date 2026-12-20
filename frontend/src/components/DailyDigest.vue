<template>
  <div class="daily-digest">
    <!-- Header -->
    <div class="digest-header">
      <div class="header-bg"></div>
      <div class="header-content">
        <div class="header-left">
          <div class="header-icon">📰</div>
          <div>
            <h2 class="digest-title">每日资讯</h2>
            <p class="digest-sub">为你订阅的 {{ topicCount }} 个主题自动推送最新资讯</p>
          </div>
        </div>
        <div class="header-date">
          <span class="date-day">{{ dayNum }}</span>
          <span class="date-month">{{ monthStr }}</span>
        </div>
      </div>
    </div>

    <!-- Cards -->
    <div v-if="hasSummaries" class="cards">
      <div
        v-for="(info, topic, idx) in summaries"
        :key="topic"
        class="card"
        :style="{ animationDelay: idx * 60 + 'ms' }"
      >
        <div class="card-main" @click="toggleDetail(topic)">
          <div class="card-left">
            <span class="card-dot" :style="{ background: topicColorFn(topic) }"></span>
            <div class="card-info">
              <div class="card-top-row">
                <span class="card-tag" :style="{ background: topicBg(topic), color: topicColorFn(topic) }">{{ topic }}</span>
                <span class="card-time">{{ info.time }}</span>
              </div>
              <p class="card-text">{{ info.summary }}</p>
              <div v-if="hasArticles(info)" class="card-meta">
                <span class="article-count">{{ parseArticles(info.articles).length }} 篇资讯</span>
              </div>
            </div>
          </div>
          <div class="card-toggle" :class="{ open: expandedTopics.has(topic) }">
            <svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.5" stroke-linecap="round" stroke-linejoin="round"><polyline points="6 9 12 15 18 9"/></svg>
          </div>
        </div>

        <Transition name="expand">
          <div v-if="expandedTopics.has(topic) && hasArticles(info)" class="articles-panel">
            <div class="articles-list">
              <a
                v-for="(article, aidx) in parseArticles(info.articles)"
                :key="aidx"
                class="article-item"
                :href="article.url || undefined"
                :target="article.url ? '_blank' : undefined"
                :rel="article.url ? 'noopener' : undefined"
              >
                <div class="article-idx">{{ aidx + 1 }}</div>
                <div class="article-body">
                  <div class="article-title-row">
                    <span class="article-title">{{ article.title }}</span>
                    <svg v-if="article.url" class="ext-icon" width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M18 13v6a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2V8a2 2 0 0 1 2-2h6"/><polyline points="15 3 21 3 21 9"/><line x1="10" y1="14" x2="21" y2="3"/></svg>
                  </div>
                  <p v-if="article.snippet" class="article-snippet">{{ article.snippet }}</p>
                </div>
              </a>
            </div>
          </div>
        </Transition>
      </div>
    </div>

    <!-- Empty State -->
    <div v-else class="empty">
      <div class="empty-visual">
        <div class="empty-circle"></div>
        <div class="empty-icon">☕</div>
      </div>
      <h3>暂无今日资讯</h3>
      <p>还没有订阅任何主题，或者今天的推送尚未生成</p>
      <button class="go-sub-btn" @click="$emit('go-subscribe')">
        <span>去订阅主题</span>
        <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.5" stroke-linecap="round" stroke-linejoin="round"><line x1="5" y1="12" x2="19" y2="12"/><polyline points="12 5 19 12 12 19"/></svg>
      </button>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import http from '../services/http.js'
import { topicColor } from '../utils/topicColor.js'

defineEmits(['go-subscribe'])

const summaries = ref({})
const expandedTopics = ref(new Set())

const monthNames = ['1月','2月','3月','4月','5月','6月','7月','8月','9月','10月','11月','12月']
const d = new Date()
const dayNum = d.getDate()
const monthStr = monthNames[d.getMonth()]

const topicCount = computed(() => Object.keys(summaries.value).length)
const hasSummaries = computed(() => Object.keys(summaries.value).length > 0)

function topicBg(topic) { return topicColor(topic).bg }
function topicColorFn(topic) { return topicColor(topic).color }

function hasArticles(info) {
  if (!info.articles) return false
  try {
    const arr = typeof info.articles === 'string' ? JSON.parse(info.articles) : info.articles
    return Array.isArray(arr) && arr.length > 0
  } catch { return false }
}

function parseArticles(raw) {
  if (!raw) return []
  try { return typeof raw === 'string' ? JSON.parse(raw) : raw }
  catch { return [] }
}

function toggleDetail(topic) {
  const s = new Set(expandedTopics.value)
  s.has(topic) ? s.delete(topic) : s.add(topic)
  expandedTopics.value = s
}

onMounted(async () => {
  try {
    const { data } = await http.get('/api/summaries')
    summaries.value = data
  } catch (e) { console.warn(e) }
})
</script>

<style scoped>
.daily-digest {
  flex: 1; overflow-y: auto; padding: 28px 24px 48px;
  max-width: 720px; margin: 0 auto; width: 100%;
}

/* ===== Header ===== */
.digest-header {
  position: relative; border-radius: 18px; overflow: hidden;
  margin-bottom: 28px; padding: 28px 28px 24px;
}
.header-bg {
  position: absolute; inset: 0;
  background: linear-gradient(135deg, rgba(99,102,241,0.08) 0%, rgba(168,85,247,0.06) 50%, rgba(236,72,153,0.05) 100%);
  border: 1px solid var(--border-color);
  border-radius: 18px;
}
.header-content { position: relative; display: flex; justify-content: space-between; align-items: center; }
.header-left { display: flex; align-items: center; gap: 16px; }
.header-icon { font-size: 36px; }
.digest-title { font-size: 22px; font-weight: 800; color: var(--text-primary); margin: 0 0 4px; }
.digest-sub { font-size: 13px; color: var(--text-secondary); margin: 0; }
.header-date {
  display: flex; flex-direction: column; align-items: center;
  padding: 10px 18px; border-radius: 14px;
  background: var(--bg-primary); border: 1px solid var(--border-color);
  box-shadow: var(--shadow-sm);
}
.date-day { font-size: 28px; font-weight: 800; color: var(--accent); line-height: 1; }
.date-month { font-size: 12px; color: var(--text-secondary); font-weight: 500; margin-top: 2px; }

/* ===== Cards ===== */
.cards { display: flex; flex-direction: column; gap: 12px; }
.card {
  border: 1px solid var(--border-color); border-radius: 16px;
  background: var(--bg-primary); overflow: hidden;
  transition: border-color 0.25s, box-shadow 0.25s;
  animation: fadeUp 0.4s ease-out both;
}
.card:hover { border-color: rgba(99,102,241,0.2); box-shadow: 0 4px 20px rgba(0,0,0,0.04); }
[data-theme="dark"] .card:hover { box-shadow: 0 4px 20px rgba(0,0,0,0.2); }

.card-main {
  display: flex; align-items: flex-start; justify-content: space-between;
  padding: 20px 22px; cursor: pointer; gap: 16px;
}
.card-left { display: flex; gap: 14px; flex: 1; min-width: 0; }
.card-dot {
  flex-shrink: 0; width: 10px; height: 10px; border-radius: 50%;
  margin-top: 7px;
}
.card-info { flex: 1; min-width: 0; }
.card-top-row { display: flex; align-items: center; gap: 10px; margin-bottom: 8px; }
.card-tag {
  font-size: 12px; font-weight: 700; padding: 3px 10px; border-radius: 6px;
  white-space: nowrap;
}
.card-time { font-size: 11px; color: var(--text-secondary); white-space: nowrap; }
.card-text {
  font-size: 14px; color: var(--text-primary); line-height: 1.75; margin: 0;
  display: -webkit-box; -webkit-line-clamp: 2;
  -webkit-box-orient: vertical; overflow: hidden;
}
.card-meta { margin-top: 8px; }
.article-count {
  font-size: 11px; color: var(--text-secondary);
  background: var(--bg-secondary); padding: 2px 8px; border-radius: 4px;
}
.card-toggle {
  flex-shrink: 0; width: 32px; height: 32px;
  display: flex; align-items: center; justify-content: center;
  border-radius: 8px; color: var(--text-secondary);
  transition: all 0.3s; margin-top: 4px;
}
.card-toggle:hover { background: var(--bg-secondary); color: var(--accent); }
.card-toggle.open { transform: rotate(180deg); color: var(--accent); }

/* ===== Articles Panel ===== */
.articles-panel {
  border-top: 1px solid var(--border-color);
  padding: 6px 22px 20px;
}
.articles-list { display: flex; flex-direction: column; gap: 4px; }
.article-item {
  display: flex; gap: 12px; padding: 12px 14px;
  border-radius: 12px; text-decoration: none; color: inherit;
  transition: background 0.2s;
}
.article-item:hover { background: var(--bg-secondary); }
.article-idx {
  flex-shrink: 0; width: 26px; height: 26px;
  display: flex; align-items: center; justify-content: center;
  border-radius: 8px; background: var(--bg-secondary);
  color: var(--text-secondary); font-size: 12px; font-weight: 700;
  margin-top: 1px;
}
.article-item:hover .article-idx { background: rgba(99,102,241,0.1); color: var(--accent); }
.article-body { flex: 1; min-width: 0; }
.article-title-row { display: flex; align-items: flex-start; gap: 6px; }
.article-title {
  font-size: 14px; font-weight: 600; color: var(--text-primary);
  line-height: 1.5;
}
.article-item:hover .article-title { color: var(--accent); }
.ext-icon {
  flex-shrink: 0; margin-top: 3px; color: var(--text-secondary); opacity: 0;
  transition: opacity 0.2s;
}
.article-item:hover .ext-icon { opacity: 1; }
.article-snippet {
  margin: 4px 0 0; font-size: 12.5px; color: var(--text-secondary);
  line-height: 1.65; display: -webkit-box; -webkit-line-clamp: 2;
  -webkit-box-orient: vertical; overflow: hidden;
}

/* ===== Expand Transition ===== */
.expand-enter-active { transition: all 0.35s cubic-bezier(0.4, 0, 0.2, 1); overflow: hidden; }
.expand-leave-active { transition: all 0.25s cubic-bezier(0.4, 0, 0.2, 1); overflow: hidden; }
.expand-enter-from, .expand-leave-to { opacity: 0; max-height: 0; }
.expand-enter-to, .expand-leave-from { opacity: 1; max-height: 800px; }

/* ===== Empty State ===== */
.empty {
  text-align: center; padding: 80px 20px; color: var(--text-secondary);
  animation: fadeUp 0.5s ease-out both;
}
.empty-visual { position: relative; width: 80px; height: 80px; margin: 0 auto 20px; }
.empty-circle {
  position: absolute; inset: 0; border-radius: 50%;
  background: linear-gradient(135deg, rgba(99,102,241,0.08), rgba(168,85,247,0.06));
  animation: pulse 3s ease-in-out infinite;
}
.empty-icon { position: relative; font-size: 40px; line-height: 80px; }
.empty h3 { font-size: 18px; color: var(--text-primary); margin: 0 0 8px; font-weight: 700; }
.empty p { font-size: 13px; margin: 0 0 24px; line-height: 1.6; }
.go-sub-btn {
  display: inline-flex; align-items: center; gap: 8px;
  padding: 11px 28px; background: var(--accent); color: #fff; border: none;
  border-radius: 12px; font-size: 14px; font-weight: 600; cursor: pointer;
  font-family: var(--font-sans); transition: all 0.2s;
  box-shadow: 0 2px 8px rgba(99,102,241,0.25);
}
.go-sub-btn:hover { transform: translateY(-1px); box-shadow: 0 4px 16px rgba(99,102,241,0.35); }

@keyframes fadeUp {
  from { opacity: 0; transform: translateY(14px); }
  to   { opacity: 1; transform: translateY(0); }
}
@keyframes pulse {
  0%, 100% { transform: scale(1); opacity: 1; }
  50% { transform: scale(1.08); opacity: 0.7; }
}

@media (max-width: 700px) {
  .daily-digest { padding: 16px 12px 32px; }
  .digest-header { padding: 18px 16px 16px; margin-bottom: 18px; }
  .header-content { flex-wrap: wrap; gap: 12px; }
  .header-left { gap: 10px; }
  .digest-title { font-size: 19px; }
  .header-date { padding: 8px 12px; }
  .date-day { font-size: 22px; }
  .card-main { padding: 14px; gap: 10px; }
  .card-left { gap: 10px; }
  .card-top-row { flex-wrap: wrap; gap: 6px 10px; }
  .articles-panel { padding: 4px 12px 14px; }
  .article-item { padding: 10px 8px; gap: 10px; }
  .empty { padding: 48px 16px; }
}
</style>
