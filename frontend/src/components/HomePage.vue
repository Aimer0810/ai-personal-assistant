<template>
  <div class="home">
    <section class="hero-panel">
      <div class="hero-copy">
        <span class="eyebrow">AI Command Center</span>
        <h1>欢迎回来{{ greeting }}</h1>
        <p class="subtitle">把对话、联网搜索、知识库、天气、地图和每日资讯收束到一个主动式个人助手里。</p>
      </div>

      <div class="quick-card" aria-label="快速提问">
        <div class="quick-input-wrap">
          <svg class="quick-icon" width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.7" stroke-linecap="round" stroke-linejoin="round"><path d="M12 3v3"/><path d="M12 18v3"/><path d="m18.36 5.64-2.12 2.12"/><path d="m7.76 16.24-2.12 2.12"/><path d="M21 12h-3"/><path d="M6 12H3"/><path d="m18.36 18.36-2.12-2.12"/><path d="m7.76 7.76-2.12-2.12"/><circle cx="12" cy="12" r="3"/></svg>
          <input
            v-model="quickQuery"
            placeholder="问点什么，例如：总结今天的 AI 新闻、查询北京天气、检索我的知识库"
            @keyup.enter="goChat"
          />
          <button class="quick-btn" type="button" aria-label="发送问题" @click="goChat">
            <svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.1" stroke-linecap="round" stroke-linejoin="round"><line x1="5" y1="12" x2="19" y2="12"/><polyline points="12 5 19 12 12 19"/></svg>
          </button>
        </div>
        <p class="quick-hint">按 Enter 发送，助手会根据问题自动选择合适的工具。</p>
      </div>
    </section>

    <section class="status-grid" aria-label="能力状态">
      <article v-for="item in stats" :key="item.label" class="status-card">
        <span class="status-kicker">{{ item.kicker }}</span>
        <strong>{{ item.value }}</strong>
        <span>{{ item.label }}</span>
      </article>
    </section>

    <section class="section-head">
      <div>
        <span class="eyebrow">Tool Matrix</span>
        <h2>核心能力</h2>
      </div>
      <p>独立使用工具，或在对话中交给 AI 自动编排。</p>
    </section>

    <section class="cards-grid">
      <button
        v-for="(c, index) in cards"
        :key="c.id"
        :class="['feat-card', c.featured ? 'featured' : '', `stagger-${(index % 5) + 1}`]"
        type="button"
        @click="$emit('navigate', c.id)"
      >
        <span class="card-glow"></span>
        <span class="card-icon" v-html="c.icon"></span>
        <span class="card-body">
          <span class="card-kicker">{{ c.kicker }}</span>
          <span class="card-title">{{ c.title }}</span>
          <span class="card-desc">{{ c.desc }}</span>
        </span>
        <svg class="card-arrow" width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round"><line x1="5" y1="12" x2="19" y2="12"/><polyline points="12 5 19 12 12 19"/></svg>
      </button>
    </section>

    <section class="tips">
      <div class="tip-icon">
        <svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.7" stroke-linecap="round" stroke-linejoin="round"><path d="M12 2v4"/><path d="M12 18v4"/><path d="M4.93 4.93l2.83 2.83"/><path d="M16.24 16.24l2.83 2.83"/><path d="M2 12h4"/><path d="M18 12h4"/><path d="M4.93 19.07l2.83-2.83"/><path d="M16.24 7.76l2.83-2.83"/></svg>
      </div>
      <div>
        <h3>主动式助手工作流</h3>
        <ul>
          <li>每个工具都可以独立使用，也能在对话中由 AI 自动调用。</li>
          <li>知识库支持上传 PDF、Markdown 和文本，回答时可自动检索引用。</li>
          <li>订阅每日资讯后，系统会按你的话题偏好生成个性化简报。</li>
        </ul>
      </div>
    </section>
  </div>
</template>

<script setup>
import { ref, computed } from 'vue'
import { getStoredUser } from '../services/auth.js'

const emit = defineEmits(['navigate', 'send-quick'])

const quickQuery = ref('')
const user = getStoredUser()
const greeting = computed(() => {
  const name = user?.nickname || user?.username
  return name ? `，${name}` : ''
})

function goChat() {
  const q = quickQuery.value.trim()
  emit('send-quick', q)
  quickQuery.value = ''
}

const stats = [
  { kicker: 'Model', value: 'LLM', label: '多工具推理' },
  { kicker: 'Search', value: 'Live', label: '联网信息检索' },
  { kicker: 'Memory', value: 'RAG', label: '个人知识库' },
  { kicker: 'Briefing', value: 'Daily', label: '主动资讯订阅' }
]

const cards = [
  { id: 'chat', featured: true, kicker: 'Conversation', icon: '<svg width="22" height="22" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.7" stroke-linecap="round" stroke-linejoin="round"><path d="M21 15a2 2 0 0 1-2 2H7l-4 4V5a2 2 0 0 1 2-2h14a2 2 0 0 1 2 2z"/></svg>', title: '智能对话', desc: '与多工具 AI 自由对话，自动联网、计算、查天气和检索知识库。' },
  { id: 'kb', kicker: 'Knowledge', icon: '<svg width="22" height="22" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.7" stroke-linecap="round" stroke-linejoin="round"><path d="M4 19.5A2.5 2.5 0 0 1 6.5 17H20"/><path d="M6.5 2H20v20H6.5A2.5 2.5 0 0 1 4 19.5v-15A2.5 2.5 0 0 1 6.5 2z"/></svg>', title: '个人知识库', desc: '上传文档构建私有 RAG 检索，回答时自动引用可靠内容。' },
  { id: 'search', kicker: 'Web', icon: '<svg width="22" height="22" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.7" stroke-linecap="round" stroke-linejoin="round"><circle cx="11" cy="11" r="8"/><line x1="21" y1="21" x2="16.65" y2="16.65"/></svg>', title: '联网搜索', desc: '获取互联网最新信息，让回答不止停留在模型记忆里。' },
  { id: 'calculator', kicker: 'Compute', icon: '<svg width="22" height="22" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.7" stroke-linecap="round" stroke-linejoin="round"><rect x="4" y="2" width="16" height="20" rx="2"/><line x1="8" y1="6" x2="16" y2="6"/><line x1="8" y1="11" x2="8" y2="11.01"/><line x1="12" y1="11" x2="12" y2="11.01"/><line x1="16" y1="11" x2="16" y2="11.01"/><line x1="8" y1="16" x2="8" y2="16.01"/><line x1="12" y1="16" x2="12" y2="16.01"/><line x1="16" y1="16" x2="16" y2="16.01"/></svg>', title: '计算器', desc: '支持四则运算、乘方、三角函数、对数等数学表达式。' },
  { id: 'weather', kicker: 'Weather', icon: '<svg width="22" height="22" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.7" stroke-linecap="round" stroke-linejoin="round"><path d="M17.5 19H9a7 7 0 1 1 6.71-9h1.79a4.5 4.5 0 1 1 0 9Z"/></svg>', title: '天气查询', desc: '查询实时天气、小时预报和未来趋势，覆盖常用城市。' },
  { id: 'map', kicker: 'Location', icon: '<svg width="22" height="22" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.7" stroke-linecap="round" stroke-linejoin="round"><polygon points="1 6 1 22 8 18 16 22 23 18 23 2 16 6 8 2 1 6"/><line x1="8" y1="2" x2="8" y2="18"/><line x1="16" y1="6" x2="16" y2="22"/></svg>', title: '地图服务', desc: '进行地点查询、路线辅助和位置相关信息整理。' },
  { id: 'digest', featured: true, kicker: 'Briefing', icon: '<svg width="22" height="22" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.7" stroke-linecap="round" stroke-linejoin="round"><path d="M4 22h16a2 2 0 0 0 2-2V4a2 2 0 0 0-2-2H8a2 2 0 0 0-2 2v16a2 2 0 0 1-2 2Zm0 0a2 2 0 0 1-2-2v-9c0-1.1.9-2 2-2h2"/><path d="M18 14h-8"/><path d="M15 18h-5"/><path d="M10 6h8v4h-8V6Z"/></svg>', title: '每日资讯', desc: '基于订阅话题自动生成专属新闻简报，帮你持续追踪重点。' },
  { id: 'subscribe', kicker: 'Automation', icon: '<svg width="22" height="22" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.7" stroke-linecap="round" stroke-linejoin="round"><path d="M12.22 2h-.44a2 2 0 0 0-2 2v.18a2 2 0 0 1-1 1.73l-.43.25a2 2 0 0 1-2 0l-.15-.08a2 2 0 0 0-2.73.73l-.22.38a2 2 0 0 0 .73 2.73l.15.1a2 2 0 0 1 1 1.72v.51a2 2 0 0 1-1 1.74l-.15.09a2 2 0 0 0-.73 2.73l.22.38a2 2 0 0 0 2.73.73l.15-.08a2 2 0 0 1 2 0l.43.25a2 2 0 0 1 1 1.73V20a2 2 0 0 0 2 2h.44a2 2 0 0 0 2-2v-.18a2 2 0 0 1 1-1.73l.43-.25a2 2 0 0 1 2 0l.15.08a2 2 0 0 0 2.73-.73l.22-.39a2 2 0 0 0-.73-2.73l-.15-.08a2 2 0 0 1-1-1.74v-.5a2 2 0 0 1 1-1.74l.15-.09a2 2 0 0 0 .73-2.73l-.22-.38a2 2 0 0 0-2.73-.73l-.15.08a2 2 0 0 1-2 0l-.43-.25a2 2 0 0 1-1-1.73V4a2 2 0 0 0-2-2z"/><circle cx="12" cy="12" r="3"/></svg>', title: '订阅管理', desc: '配置关注主题、推送偏好和自动简报生成规则。' }
]
</script>

<style scoped>
.home {
  flex: 1;
  width: 100%;
  max-width: 1180px;
  margin: 0 auto;
  padding: 34px 42px 42px;
  overflow-y: auto;
}

.hero-panel {
  position: relative;
  display: grid;
  grid-template-columns: minmax(0, 1fr);
  gap: 24px;
  padding: 34px;
  border: 1px solid var(--border-color);
  border-radius: 28px;
  background:
    linear-gradient(135deg, rgba(34, 211, 238, 0.14), transparent 36%),
    linear-gradient(145deg, rgba(15, 23, 42, 0.88), rgba(2, 6, 23, 0.64));
  box-shadow: var(--shadow-xl), inset 0 1px 0 rgba(255, 255, 255, 0.08);
  backdrop-filter: var(--backdrop-blur);
  overflow: hidden;
  animation: fadeSlideUp 0.42s ease-out both;
}

.hero-panel::after {
  content: "";
  position: absolute;
  right: -120px;
  top: -120px;
  width: 280px;
  height: 280px;
  border-radius: 50%;
  background: radial-gradient(circle, rgba(52, 211, 153, 0.22), transparent 64%);
  pointer-events: none;
}

.hero-copy,
.quick-card {
  position: relative;
  z-index: 1;
}

.eyebrow {
  display: inline-flex;
  align-items: center;
  width: fit-content;
  margin-bottom: 10px;
  color: var(--accent);
  font-size: 12px;
  font-weight: 800;
  letter-spacing: 0.12em;
  text-transform: uppercase;
}

.hero-copy h1 {
  margin-bottom: 10px;
  color: var(--text-primary);
  font-size: clamp(30px, 4.5vw, 54px);
  line-height: 1.04;
  font-weight: 900;
  letter-spacing: 0;
}

.subtitle {
  max-width: 720px;
  color: var(--text-secondary);
  font-size: 16px;
  line-height: 1.8;
}

.quick-card {
  padding: 8px;
  border: 1px solid rgba(34, 211, 238, 0.22);
  border-radius: 20px;
  background: rgba(2, 6, 23, 0.42);
  box-shadow: inset 0 1px 0 rgba(255, 255, 255, 0.06);
}

.quick-input-wrap {
  display: flex;
  align-items: center;
  gap: 12px;
  min-height: 58px;
  padding: 6px 6px 6px 16px;
}

.quick-icon {
  color: var(--accent);
  flex-shrink: 0;
}

.quick-input-wrap input {
  flex: 1;
  min-width: 0;
  border: none;
  outline: none;
  background: transparent;
  color: var(--text-primary);
  font-size: 15px;
}

.quick-input-wrap input::placeholder {
  color: var(--text-muted);
}

.quick-btn {
  width: 46px;
  height: 46px;
  border-radius: 15px;
  border: 1px solid rgba(255, 255, 255, 0.08);
  background: linear-gradient(135deg, var(--accent), var(--accent-2));
  color: #02111c;
  display: flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
  transition: filter var(--transition), box-shadow var(--transition);
  box-shadow: 0 16px 34px rgba(34, 211, 238, 0.2);
}

.quick-btn:hover {
  filter: brightness(1.08);
  box-shadow: 0 18px 44px rgba(34, 211, 238, 0.28);
}

.quick-hint {
  margin: 0;
  padding: 0 18px 12px;
  color: var(--text-tertiary);
  font-size: 12px;
}

.status-grid {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 12px;
  margin: 18px 0 30px;
}

.status-card {
  display: flex;
  flex-direction: column;
  gap: 5px;
  padding: 16px;
  border: 1px solid var(--border-color);
  border-radius: 18px;
  background: var(--bg-card);
  backdrop-filter: var(--backdrop-blur);
  animation: fadeSlideUp 0.42s ease-out both;
}

.status-kicker,
.card-kicker {
  color: var(--text-muted);
  font-size: 11px;
  font-weight: 800;
  letter-spacing: 0.1em;
  text-transform: uppercase;
}

.status-card strong {
  color: var(--text-primary);
  font-size: 22px;
  font-family: var(--font-mono);
}

.status-card span:last-child {
  color: var(--text-secondary);
  font-size: 13px;
}

.section-head {
  display: flex;
  align-items: end;
  justify-content: space-between;
  gap: 18px;
  margin-bottom: 14px;
}

.section-head h2 {
  color: var(--text-primary);
  font-size: 22px;
  font-weight: 850;
}

.section-head p {
  max-width: 360px;
  color: var(--text-tertiary);
  font-size: 13px;
  line-height: 1.7;
  text-align: right;
}

.cards-grid {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 12px;
  margin-bottom: 24px;
}

.feat-card {
  position: relative;
  min-height: 188px;
  display: flex;
  flex-direction: column;
  align-items: flex-start;
  gap: 16px;
  padding: 18px;
  border: 1px solid var(--border-color);
  border-radius: 22px;
  background: var(--bg-card);
  color: var(--text-primary);
  text-align: left;
  overflow: hidden;
  transition: background var(--transition), border-color var(--transition), box-shadow var(--transition), transform var(--transition);
  animation: fadeSlideUp 0.42s ease-out both;
}

.feat-card.featured {
  grid-column: span 2;
  background:
    linear-gradient(135deg, rgba(34, 211, 238, 0.18), transparent 38%),
    var(--bg-card-strong);
}

.feat-card:hover {
  transform: translateY(-2px);
  border-color: var(--border-hover);
  background: var(--bg-card-hover);
  box-shadow: var(--shadow-md);
}

.card-glow {
  position: absolute;
  inset: auto -40px -72px auto;
  width: 160px;
  height: 160px;
  border-radius: 50%;
  background: radial-gradient(circle, rgba(34, 211, 238, 0.16), transparent 66%);
  pointer-events: none;
}

.card-icon {
  width: 44px;
  height: 44px;
  border-radius: 15px;
  display: flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
  background: rgba(34, 211, 238, 0.12);
  color: var(--accent);
  border: 1px solid rgba(34, 211, 238, 0.18);
}

.card-body {
  display: flex;
  flex-direction: column;
  gap: 8px;
  min-width: 0;
}

.card-title {
  color: var(--text-primary);
  font-size: 17px;
  font-weight: 800;
}

.card-desc {
  color: var(--text-secondary);
  font-size: 13px;
  line-height: 1.7;
}

.card-arrow {
  position: absolute;
  right: 18px;
  top: 18px;
  color: var(--text-muted);
  transition: color var(--transition), transform var(--transition);
}

.feat-card:hover .card-arrow {
  color: var(--accent);
  transform: translateX(3px);
}

.tips {
  display: flex;
  gap: 14px;
  padding: 18px 20px;
  border: 1px solid rgba(52, 211, 153, 0.2);
  border-radius: 20px;
  background: linear-gradient(135deg, rgba(52, 211, 153, 0.1), rgba(15, 23, 42, 0.62));
  backdrop-filter: var(--backdrop-blur);
  animation: fadeSlideUp 0.42s ease-out 0.16s both;
}

.tip-icon {
  width: 38px;
  height: 38px;
  border-radius: 14px;
  display: flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
  color: var(--success);
  background: var(--success-soft);
}

.tips h3 {
  margin-bottom: 8px;
  color: var(--text-primary);
  font-size: 15px;
}

.tips ul {
  margin: 0;
  padding-left: 18px;
  color: var(--text-secondary);
  font-size: 13px;
  line-height: 1.9;
}

@media (max-width: 1080px) {
  .home {
    padding: 26px 26px 34px;
  }

  .status-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }

  .cards-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
}

@media (max-width: 700px) {
  .home {
    padding: 18px 16px 26px;
  }

  .hero-panel {
    padding: 22px;
    border-radius: 22px;
  }

  .quick-input-wrap {
    align-items: stretch;
  }

  .quick-input-wrap input {
    font-size: 14px;
  }

  .status-grid,
  .cards-grid {
    grid-template-columns: 1fr;
  }

  .feat-card.featured {
    grid-column: span 1;
  }

  .section-head {
    align-items: flex-start;
    flex-direction: column;
  }

  .section-head p {
    text-align: left;
  }
}

@media (max-width: 480px) {
  .home {
    padding: 12px 10px 20px;
  }

  .hero-panel {
    padding: 18px 16px;
    border-radius: 20px;
  }

  .hero-copy h1 {
    font-size: 26px;
  }

  .status-grid,
  .cards-grid {
    gap: 10px;
  }

  .status-card {
    padding: 14px;
  }

  .section-head h2 {
    font-size: 19px;
  }

  .feat-card {
    min-height: 160px;
    padding: 16px;
  }
}
</style>
