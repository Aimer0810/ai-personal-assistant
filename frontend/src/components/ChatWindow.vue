<template>
  <div class="chat-window" ref="windowRef">
    <div v-if="store.messages.length === 0" class="landing">
      <div class="landing-header">
        <div class="landing-logo">
          <svg width="32" height="32" viewBox="0 0 24 24" fill="none" stroke="var(--accent)" stroke-width="1.5" stroke-linecap="round" stroke-linejoin="round"><path d="M21 15a2 2 0 0 1-2 2H7l-4 4V5a2 2 0 0 1 2-2h14a2 2 0 0 1 2 2z"/></svg>
        </div>
        <h1 class="landing-title">AI 个人助手</h1>
        <p class="landing-subtitle">基于大语言模型，具备联网搜索、实时天气、数学计算等能力</p>
      </div>

      <div class="feature-grid">
        <button v-for="(card, i) in featureCards" :key="i"
                :class="['feature-card', 'stagger-' + (i + 1)]"
                @click="store.sendMessage(card.example)">
          <div class="card-icon" v-html="card.icon"></div>
          <div class="card-body">
            <h3 class="card-title">{{ card.title }}</h3>
            <p class="card-desc">{{ card.desc }}</p>
          </div>
          <span class="card-hint">{{ card.hint }}</span>
        </button>
      </div>

      <p class="landing-footer">点击上方卡片快速体验，或直接在下方输入</p>
    </div>

    <div class="messages-list" v-else>
      <MessageBubble v-for="msg in store.messages" :key="msg.id" :message="msg" :is-streaming="store.isStreaming" />
    </div>

    <Transition name="scroll-fade">
      <button v-if="showScrollBtn" class="scroll-btn" @click="scrollToBottom">
        <svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><polyline points="6 9 12 15 18 9"/></svg>
        <span>最新</span>
      </button>
    </Transition>
  </div>
</template>

<script setup>
import { ref, watch, nextTick, onMounted } from 'vue'
import { useChatStore } from '../stores/chatStore.js'
import MessageBubble from './MessageBubble.vue'

const store = useChatStore()
const windowRef = ref(null)
const showScrollBtn = ref(false)

const featureCards = [
  { icon: '<svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.5" stroke-linecap="round" stroke-linejoin="round"><path d="M17.5 19H9a7 7 0 1 1 6.71-9h1.79a4.5 4.5 0 1 1 0 9Z"/></svg>', title: '天气查询', desc: '查询全国各城市实时天气', example: '今天北京天气怎么样？', hint: '试试：北京天气' },
  { icon: '<svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.5" stroke-linecap="round" stroke-linejoin="round"><circle cx="11" cy="11" r="8"/><line x1="21" y1="21" x2="16.65" y2="16.65"/></svg>', title: '网络搜索', desc: '实时检索互联网最新资讯', example: '搜索最新的 AI 新闻', hint: '试试：搜索 AI 新闻' },
  { icon: '<svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.5" stroke-linecap="round" stroke-linejoin="round"><rect x="4" y="2" width="16" height="20" rx="2"/><line x1="8" y1="6" x2="16" y2="6"/><line x1="8" y1="10" x2="8" y2="10.01"/><line x1="12" y1="10" x2="12" y2="10.01"/><line x1="16" y1="10" x2="16" y2="10.01"/></svg>', title: '数学计算', desc: '支持复杂表达式计算', example: '帮我计算 123 × 456 + 789', hint: '试试：2^10' },
  { icon: '<svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.5" stroke-linecap="round" stroke-linejoin="round"><path d="M4 22h16a2 2 0 0 0 2-2V4a2 2 0 0 0-2-2H8a2 2 0 0 0-2 2v16a2 2 0 0 1-2 2Zm0 0a2 2 0 0 1-2-2v-9c0-1.1.9-2 2-2h2"/><path d="M18 14h-8"/><path d="M15 18h-5"/><path d="M10 6h8v4h-8V6Z"/></svg>', title: '实时资讯', desc: '覆盖多领域新闻热点', example: '最近有什么游戏资讯？', hint: '试试：游戏资讯' },
]

function scrollToBottom() {
  const el = windowRef.value
  if (el) { el.scrollTo({ top: el.scrollHeight, behavior: 'smooth' }); showScrollBtn.value = false }
}

watch(() => store.messages.length, () => nextTick(scrollToBottom))
watch(() => { const msgs = store.messages; return msgs.length > 0 ? msgs[msgs.length - 1].content : '' }, () => nextTick(scrollToBottom))

onMounted(() => {
  const el = windowRef.value
  if (el) el.addEventListener('scroll', () => { const dist = el.scrollHeight - el.scrollTop - el.clientHeight; showScrollBtn.value = dist > 300 })
})
</script>

<style scoped>
.chat-window {
  flex: 1; overflow-y: auto; padding: 24px 20px;
  display: flex; flex-direction: column; position: relative; z-index: 1;
}

/* Landing */
.landing {
  flex: 1; display: flex; flex-direction: column; align-items: center;
  padding: 48px 20px 32px; max-width: 680px; margin: 0 auto; width: 100%;
  animation: scaleIn 0.4s ease-out both;
}
.landing-header { text-align: center; margin-bottom: 36px; }
.landing-logo { margin-bottom: 12px; }
.landing-title { font-size: 28px; font-weight: 800; color: var(--text-primary); letter-spacing: -0.5px; margin-bottom: 8px; }
.landing-subtitle { font-size: 14px; color: var(--text-secondary); line-height: 1.6; }

.feature-grid { display: grid; grid-template-columns: 1fr 1fr; gap: 10px; width: 100%; margin-bottom: 28px; }
@media (max-width: 560px) { .feature-grid { grid-template-columns: 1fr; } }
.feature-card {
  display: flex; flex-direction: column; gap: 10px;
  padding: 18px; border-radius: var(--radius); border: 1px solid var(--border-color);
  background: var(--bg-card); text-align: left; cursor: pointer;
  transition: all 0.2s; position: relative; overflow: hidden;
  animation: fadeSlideUp 0.4s ease-out both;
}
.feature-card:hover { transform: translateY(-2px); box-shadow: var(--shadow-md); border-color: var(--border-hover); }
.card-icon { width: 36px; height: 36px; border-radius: 10px; background: var(--accent-soft); color: var(--accent); display: flex; align-items: center; justify-content: center; }
.card-body { flex: 1; }
.card-title { font-size: 14px; font-weight: 600; color: var(--text-primary); margin-bottom: 3px; }
.card-desc { font-size: 12px; color: var(--text-secondary); line-height: 1.5; }
.card-hint { font-size: 11px; color: var(--text-tertiary); opacity: 0; transition: opacity 0.2s; }
.feature-card:hover .card-hint { opacity: 1; }
.landing-footer { font-size: 13px; color: var(--text-tertiary); }

/* Messages */
.messages-list { display: flex; flex-direction: column; gap: 20px; max-width: 800px; width: 100%; margin: 0 auto; }

.scroll-btn {
  position: sticky; bottom: 16px; left: 50%; transform: translateX(-50%);
  display: inline-flex; align-items: center; gap: 4px;
  padding: 8px 14px; border: 1px solid var(--border-color);
  border-radius: 20px; background: var(--bg-card); box-shadow: var(--shadow-md);
  font-size: 12px; cursor: pointer; color: var(--text-secondary); z-index: 10;
  transition: all var(--transition); font-family: var(--font-sans);
}
.scroll-btn:hover { background: var(--bg-secondary); }

.scroll-fade-enter-active, .scroll-fade-leave-active { transition: opacity 0.2s; }
.scroll-fade-enter-from, .scroll-fade-leave-to { opacity: 0; }

@media (max-width: 700px) {
  .chat-window { padding: 14px 12px; }
  .landing { padding: 24px 4px 20px; }
  .landing-header { margin-bottom: 22px; }
  .landing-title { font-size: 22px; }
  .landing-subtitle { font-size: 13px; }
  .feature-grid { grid-template-columns: 1fr; gap: 8px; margin-bottom: 20px; }
  .card-hint { opacity: 1; }
  .messages-list { gap: 14px; }
}
</style>
