<template>
  <div class="sub-manage">
    <!-- Header -->
    <div class="page-header">
      <div class="header-bg"></div>
      <div class="header-content">
        <div class="header-left">
          <div class="header-icon">⚙️</div>
          <div>
            <h2 class="page-title">订阅管理</h2>
            <p class="page-desc">选择感兴趣的主题，每天早上 8:00 自动推送最新资讯</p>
          </div>
        </div>
        <div class="header-stat">
          <span class="stat-num">{{ subs.length }}</span>
          <span class="stat-label">已订阅</span>
        </div>
      </div>
    </div>

    <!-- Topic Suggestions -->
    <div class="section">
      <h3 class="section-title">推荐主题</h3>
      <div class="topic-grid">
        <button
          v-for="t in suggestedTopics" :key="t"
          class="topic-chip"
          :class="{ added: subscribedTopics.has(t) }"
          @click="quickToggle(t)"
        >
          <span class="chip-label">{{ t }}</span>
          <span class="chip-check" v-if="subscribedTopics.has(t)">
            <svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="3" stroke-linecap="round" stroke-linejoin="round"><polyline points="20 6 9 17 4 12"/></svg>
          </span>
          <span class="chip-plus" v-else>+</span>
        </button>
      </div>
    </div>

    <!-- Custom Topic -->
    <div class="section">
      <h3 class="section-title">自定义主题</h3>
      <div class="add-row">
        <input v-model="customTopic" class="add-input" placeholder="输入想订阅的主题，如：量子计算进展..."
               @keydown.enter="addCustom" />
        <button class="add-btn" @click="addCustom" :disabled="!customTopic.trim()">
          <span>订阅</span>
        </button>
      </div>
    </div>

    <!-- Current Subscriptions -->
    <div class="section">
      <h3 class="section-title">当前订阅</h3>
      <div v-if="subs.length === 0" class="no-subs">
        <div class="no-subs-icon">📭</div>
        <p>尚未订阅任何主题，从上方选择或自定义</p>
      </div>
      <TransitionGroup name="list" tag="div" class="sub-list">
        <div v-for="sub in subs" :key="sub.id" class="sub-item" :class="{ off: !sub.enabled }">
          <div class="sub-left">
            <span class="sub-dot" :style="{ background: sub.enabled ? topicColor(sub.topic) : 'var(--text-secondary)' }"></span>
            <div class="sub-info">
              <span class="sub-name">{{ sub.topic }}</span>
              <span class="sub-schedule">
                <svg width="12" height="12" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><circle cx="12" cy="12" r="10"/><polyline points="12 6 12 12 16 14"/></svg>
                每天 8:00
              </span>
            </div>
          </div>
          <div class="sub-actions">
            <button class="act-btn" @click="toggleSub(sub)">
              {{ sub.enabled ? '暂停' : '启用' }}
            </button>
            <button class="act-btn danger" @click="removeSub(sub.id)">
              <svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><polyline points="3 6 5 6 21 6"/><path d="M19 6v14a2 2 0 0 1-2 2H7a2 2 0 0 1-2-2V6m3 0V4a2 2 0 0 1 2-2h4a2 2 0 0 1 2 2v2"/></svg>
            </button>
          </div>
        </div>
      </TransitionGroup>
    </div>

    <button v-if="subs.length > 0" class="push-btn" @click="pushNow">
      <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.5" stroke-linecap="round" stroke-linejoin="round"><polygon points="13 2 3 14 12 14 11 22 21 10 12 10 13 2"/></svg>
      <span>立即推送一次</span>
    </button>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import http from '../services/http.js'
import { topicColorValue } from '../utils/topicColor.js'

const subs = ref([])
const customTopic = ref('')

const suggestedTopics = [
  'AI 新闻', '科技前沿', '游戏资讯', '娱乐八卦',
  '财经要闻', '体育赛事', '学术进展', '创业动态',
  '网络安全', '气候变化', '新能源汽车', '影视推荐'
]

const subscribedTopics = computed(() => new Set(subs.value.filter(s => s.enabled).map(s => s.topic)))

function topicColor(topic) {
  return topicColorValue(topic)
}

async function loadSubs() {
  try {
    const { data } = await http.get('/api/subscriptions')
    subs.value = data
  } catch (e) { console.warn(e) }
}

async function addTopic(topic) {
  await http.post('/api/subscribe', { topic })
  await loadSubs()
}

async function quickToggle(topic) {
  const existing = subs.value.find(s => s.topic === topic)
  if (existing) {
    await http.delete(`/api/subscribe/${existing.id}`)
  } else {
    await addTopic(topic)
  }
  await loadSubs()
}

async function addCustom() {
  if (!customTopic.value.trim()) return
  await addTopic(customTopic.value.trim())
  customTopic.value = ''
}

async function toggleSub(sub) {
  await http.put(`/api/subscribe/${sub.id}/toggle`, { enabled: !sub.enabled })
  await loadSubs()
}

async function removeSub(id) {
  await http.delete(`/api/subscribe/${id}`)
  await loadSubs()
}

async function pushNow() {
  await http.post('/api/push/now')
}

onMounted(loadSubs)
</script>

<style scoped>
.sub-manage {
  flex: 1; overflow-y: auto; padding: 28px 24px 48px;
  max-width: 720px; margin: 0 auto; width: 100%;
}

/* ===== Header ===== */
.page-header {
  position: relative; border-radius: 18px; overflow: hidden;
  margin-bottom: 28px; padding: 28px 28px 24px;
}
.header-bg {
  position: absolute; inset: 0;
  background: linear-gradient(135deg, rgba(99,102,241,0.08) 0%, rgba(16,185,129,0.06) 50%, rgba(245,158,11,0.05) 100%);
  border: 1px solid var(--border-color);
  border-radius: 18px;
}
.header-content { position: relative; display: flex; justify-content: space-between; align-items: center; }
.header-left { display: flex; align-items: center; gap: 16px; }
.header-icon { font-size: 36px; }
.page-title { font-size: 22px; font-weight: 800; color: var(--text-primary); margin: 0 0 4px; }
.page-desc { font-size: 13px; color: var(--text-secondary); margin: 0; }
.header-stat {
  display: flex; flex-direction: column; align-items: center;
  padding: 10px 18px; border-radius: 14px;
  background: var(--bg-primary); border: 1px solid var(--border-color);
  box-shadow: var(--shadow-sm);
}
.stat-num { font-size: 28px; font-weight: 800; color: var(--accent); line-height: 1; }
.stat-label { font-size: 12px; color: var(--text-secondary); font-weight: 500; margin-top: 2px; }

/* ===== Sections ===== */
.section { margin-bottom: 28px; }
.section-title {
  font-size: 14px; font-weight: 700; color: var(--text-primary);
  margin: 0 0 14px; display: flex; align-items: center; gap: 8px;
}
.section-title::after {
  content: ''; flex: 1; height: 1px; background: var(--border-color);
}

/* ===== Topic Grid ===== */
.topic-grid { display: flex; flex-wrap: wrap; gap: 8px; }
.topic-chip {
  display: inline-flex; align-items: center; gap: 6px;
  padding: 8px 16px; border: 1px solid var(--border-color); border-radius: 24px;
  background: var(--bg-primary); color: var(--text-primary);
  font-size: 13px; font-family: var(--font-sans); cursor: pointer;
  transition: all 0.2s;
}
.topic-chip:hover { border-color: var(--accent); background: rgba(99,102,241,0.03); }
.topic-chip.added {
  border-color: var(--accent); background: rgba(99,102,241,0.06); color: var(--accent);
}
.chip-label { font-weight: 500; }
.chip-plus { font-size: 15px; font-weight: 300; color: var(--text-secondary); }
.chip-check { display: flex; color: var(--accent); }

/* ===== Custom Input ===== */
.add-row { display: flex; gap: 10px; }
.add-input {
  flex: 1; padding: 12px 16px; border: 1px solid var(--border-color);
  border-radius: 12px; font-size: 14px; font-family: var(--font-sans);
  background: var(--bg-primary); color: var(--text-primary); outline: none;
  transition: border-color 0.2s, box-shadow 0.2s;
}
.add-input:focus { border-color: var(--accent); box-shadow: 0 0 0 3px rgba(99,102,241,0.08); }
.add-btn {
  display: inline-flex; align-items: center; gap: 6px;
  padding: 12px 24px; background: var(--accent); color: #fff; border: none;
  border-radius: 12px; font-size: 14px; font-weight: 600; cursor: pointer;
  font-family: var(--font-sans); transition: all 0.2s;
  box-shadow: 0 2px 8px rgba(99,102,241,0.2);
}
.add-btn:hover { transform: translateY(-1px); box-shadow: 0 4px 12px rgba(99,102,241,0.3); }
.add-btn:disabled { opacity: 0.4; cursor: not-allowed; transform: none; box-shadow: none; }

/* ===== Sub List ===== */
.no-subs {
  text-align: center; padding: 32px 20px; color: var(--text-secondary);
}
.no-subs-icon { font-size: 32px; margin-bottom: 8px; }
.no-subs p { font-size: 13px; margin: 0; }

.sub-list { display: flex; flex-direction: column; gap: 4px; }
.sub-item {
  display: flex; align-items: center; justify-content: space-between;
  padding: 14px 16px; border-radius: 12px;
  transition: background 0.2s, opacity 0.2s;
}
.sub-item:hover { background: var(--bg-secondary); }
.sub-item.off { opacity: 0.45; }
.sub-left { display: flex; align-items: center; gap: 12px; }
.sub-dot { width: 10px; height: 10px; border-radius: 50%; flex-shrink: 0; }
.sub-info { display: flex; flex-direction: column; gap: 2px; }
.sub-name { font-size: 14px; color: var(--text-primary); font-weight: 600; }
.sub-schedule {
  display: inline-flex; align-items: center; gap: 4px;
  font-size: 11px; color: var(--text-secondary);
}
.sub-actions { display: flex; gap: 6px; }
.act-btn {
  display: inline-flex; align-items: center; gap: 4px;
  background: none; border: 1px solid var(--border-color); border-radius: 8px;
  padding: 6px 14px; font-size: 12px; cursor: pointer; color: var(--text-secondary);
  font-family: var(--font-sans); transition: all 0.2s;
}
.act-btn:hover { border-color: var(--accent); color: var(--accent); background: rgba(99,102,241,0.03); }
.act-btn.danger { padding: 6px 10px; }
.act-btn.danger:hover { border-color: #ef4444; color: #ef4444; background: rgba(239,68,68,0.03); }

/* ===== Push Button ===== */
.push-btn {
  display: flex; align-items: center; justify-content: center; gap: 8px;
  width: 100%; padding: 14px; border: 1px dashed var(--accent); border-radius: 14px;
  background: rgba(99,102,241,0.02); color: var(--accent);
  font-size: 14px; font-weight: 600; cursor: pointer;
  font-family: var(--font-sans); transition: all 0.2s;
}
.push-btn:hover { background: rgba(99,102,241,0.06); border-style: solid; }

/* ===== List Transition ===== */
.list-enter-active { transition: all 0.3s ease; }
.list-leave-active { transition: all 0.2s ease; }
.list-enter-from { opacity: 0; transform: translateX(-12px); }
.list-leave-to { opacity: 0; transform: translateX(12px); }

@media (max-width: 700px) {
  .sub-manage { padding: 16px 12px 32px; }
  .page-header { padding: 18px 16px 16px; margin-bottom: 20px; }
  .header-content { flex-wrap: wrap; gap: 12px; align-items: flex-start; }
  .header-left { gap: 10px; }
  .page-title { font-size: 19px; }
  .header-stat { flex-direction: row; align-items: baseline; gap: 6px; padding: 8px 12px; }
  .stat-num { font-size: 22px; }
  .add-row { flex-wrap: wrap; gap: 8px; }
  .add-input { flex: 1 1 100%; min-height: 44px; }
  .add-btn { flex: 1 1 100%; justify-content: center; min-height: 44px; }
  .sub-item { flex-wrap: wrap; gap: 10px; padding: 12px; }
  .sub-actions { width: 100%; justify-content: flex-end; }
  .act-btn { padding: 8px 12px; min-height: 40px; }
  .push-btn { padding: 14px 12px; }
  .topic-chip { padding: 10px 14px; }
}
</style>
