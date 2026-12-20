<template>
  <nav class="nav-rail" aria-label="主导航">
    <div class="brand">
      <div class="brand-mark">灵</div>
      <div>
        <span class="brand-text">灵枢 AI</span>
        <span class="brand-subtitle">Proactive Assistant</span>
      </div>
    </div>

    <div class="nav-section">
      <button
        v-for="item in items"
        :key="item.id"
        :class="['nav-item', { active: modelValue === item.id }]"
        type="button"
        @click="$emit('update:modelValue', item.id)"
      >
        <span class="active-line"></span>
        <span class="nav-icon" v-html="item.icon"></span>
        <span class="nav-label">{{ item.label }}</span>
      </button>
    </div>

    <div class="nav-bottom">
      <div class="user-row">
        <div class="user-avatar">{{ avatarText }}</div>
        <div class="user-meta">
          <span class="user-name">{{ user?.nickname || user?.username || '访客' }}</span>
          <span class="user-status">在线协同中</span>
        </div>
      </div>
      <button class="logout-btn" type="button" @click="$emit('logout')">
        <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.7" stroke-linecap="round" stroke-linejoin="round"><path d="M9 21H5a2 2 0 0 1-2-2V5a2 2 0 0 1 2-2h4"/><polyline points="16 17 21 12 16 7"/><line x1="21" y1="12" x2="9" y2="12"/></svg>
        <span>退出登录</span>
      </button>
    </div>
  </nav>
</template>

<script setup>
import { computed } from 'vue'

const props = defineProps({
  modelValue: { type: String, required: true },
  user: { type: Object, default: null }
})
defineEmits(['update:modelValue', 'logout'])

const avatarText = computed(() => {
  const name = props.user?.nickname || props.user?.username || '?'
  return String(name).trim().slice(0, 1).toUpperCase()
})

const items = [
  { id: 'home', icon: '<svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.7" stroke-linecap="round" stroke-linejoin="round"><path d="m3 9 9-7 9 7v11a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2z"/><polyline points="9 22 9 12 15 12 15 22"/></svg>', label: '首页' },
  { id: 'chat', icon: '<svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.7" stroke-linecap="round" stroke-linejoin="round"><path d="M21 15a2 2 0 0 1-2 2H7l-4 4V5a2 2 0 0 1 2-2h14a2 2 0 0 1 2 2z"/></svg>', label: '对话' },
  { id: 'kb', icon: '<svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.7" stroke-linecap="round" stroke-linejoin="round"><path d="M4 19.5A2.5 2.5 0 0 1 6.5 17H20"/><path d="M6.5 2H20v20H6.5A2.5 2.5 0 0 1 4 19.5v-15A2.5 2.5 0 0 1 6.5 2z"/></svg>', label: '知识库' },
  { id: 'search', icon: '<svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.7" stroke-linecap="round" stroke-linejoin="round"><circle cx="11" cy="11" r="8"/><line x1="21" y1="21" x2="16.65" y2="16.65"/></svg>', label: '搜索' },
  { id: 'calculator', icon: '<svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.7" stroke-linecap="round" stroke-linejoin="round"><rect x="4" y="2" width="16" height="20" rx="2"/><line x1="8" y1="6" x2="16" y2="6"/><line x1="8" y1="10" x2="8" y2="10.01"/><line x1="12" y1="10" x2="12" y2="10.01"/><line x1="16" y1="10" x2="16" y2="10.01"/><line x1="8" y1="14" x2="8" y2="14.01"/><line x1="12" y1="14" x2="12" y2="14.01"/><line x1="16" y1="14" x2="16" y2="14.01"/></svg>', label: '计算器' },
  { id: 'weather', icon: '<svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.7" stroke-linecap="round" stroke-linejoin="round"><path d="M17.5 19H9a7 7 0 1 1 6.71-9h1.79a4.5 4.5 0 1 1 0 9Z"/></svg>', label: '天气' },
  { id: 'map', icon: '<svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.7" stroke-linecap="round" stroke-linejoin="round"><polygon points="1 6 1 22 8 18 16 22 23 18 23 2 16 6 8 2 1 6"/><line x1="8" y1="2" x2="8" y2="18"/><line x1="16" y1="6" x2="16" y2="22"/></svg>', label: '地图' },
  { id: 'digest', icon: '<svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.7" stroke-linecap="round" stroke-linejoin="round"><path d="M4 22h16a2 2 0 0 0 2-2V4a2 2 0 0 0-2-2H8a2 2 0 0 0-2 2v16a2 2 0 0 1-2 2Zm0 0a2 2 0 0 1-2-2v-9c0-1.1.9-2 2-2h2"/><path d="M18 14h-8"/><path d="M15 18h-5"/><path d="M10 6h8v4h-8V6Z"/></svg>', label: '资讯' },
  { id: 'subscribe', icon: '<svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.7" stroke-linecap="round" stroke-linejoin="round"><path d="M12.22 2h-.44a2 2 0 0 0-2 2v.18a2 2 0 0 1-1 1.73l-.43.25a2 2 0 0 1-2 0l-.15-.08a2 2 0 0 0-2.73.73l-.22.38a2 2 0 0 0 .73 2.73l.15.1a2 2 0 0 1 1 1.72v.51a2 2 0 0 1-1 1.74l-.15.09a2 2 0 0 0-.73 2.73l.22.38a2 2 0 0 0 2.73.73l.15-.08a2 2 0 0 1 2 0l.43.25a2 2 0 0 1 1 1.73V20a2 2 0 0 0 2 2h.44a2 2 0 0 0 2-2v-.18a2 2 0 0 1 1-1.73l.43-.25a2 2 0 0 1 2 0l.15.08a2 2 0 0 0 2.73-.73l.22-.39a2 2 0 0 0-.73-2.73l-.15-.08a2 2 0 0 1-1-1.74v-.5a2 2 0 0 1 1-1.74l.15-.09a2 2 0 0 0 .73-2.73l-.22-.38a2 2 0 0 0-2.73-.73l-.15.08a2 2 0 0 1-2 0l-.43-.25a2 2 0 0 1-1-1.73V4a2 2 0 0 0-2-2z"/><circle cx="12" cy="12" r="3"/></svg>', label: '订阅' }
]
</script>

<style scoped>
.nav-rail {
  width: 248px;
  flex-shrink: 0;
  display: flex;
  flex-direction: column;
  position: relative;
  z-index: 10;
  margin: 14px 0 14px 14px;
  border: 1px solid var(--border-color);
  border-radius: 22px;
  background: linear-gradient(180deg, rgba(15, 23, 42, 0.86), rgba(2, 6, 23, 0.72));
  box-shadow: var(--shadow-lg), inset 0 1px 0 rgba(255, 255, 255, 0.08);
  backdrop-filter: var(--backdrop-blur);
  overflow: hidden;
}

.nav-rail::before {
  content: "";
  position: absolute;
  inset: 0;
  background: linear-gradient(140deg, rgba(34, 211, 238, 0.12), transparent 28%, rgba(52, 211, 153, 0.08));
  pointer-events: none;
}

.brand,
.nav-section,
.nav-bottom {
  position: relative;
  z-index: 1;
}

.brand {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 20px 18px 18px;
  border-bottom: 1px solid var(--border-color);
}

.brand-mark {
  width: 42px;
  height: 42px;
  border-radius: 14px;
  background: linear-gradient(135deg, var(--accent), var(--accent-2));
  color: #02111c;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 18px;
  font-weight: 900;
  box-shadow: 0 14px 32px rgba(34, 211, 238, 0.24);
}

.brand-text,
.brand-subtitle {
  display: block;
}

.brand-text {
  font-size: 16px;
  font-weight: 800;
  color: var(--text-primary);
}

.brand-subtitle {
  margin-top: 3px;
  font-size: 11px;
  letter-spacing: 0.08em;
  text-transform: uppercase;
  color: var(--text-tertiary);
}

.nav-section {
  flex: 1;
  padding: 14px 10px;
  display: flex;
  flex-direction: column;
  gap: 6px;
  overflow-y: auto;
}

.nav-item {
  position: relative;
  display: flex;
  align-items: center;
  gap: 11px;
  width: 100%;
  min-height: 42px;
  padding: 10px 12px 10px 14px;
  border-radius: 14px;
  border: 1px solid transparent;
  background: transparent;
  color: var(--text-secondary);
  font-size: 14px;
  font-weight: 600;
  text-align: left;
  transition: color var(--transition), background var(--transition), border-color var(--transition), box-shadow var(--transition);
}

.nav-item:hover {
  background: rgba(15, 23, 42, 0.62);
  border-color: rgba(148, 163, 184, 0.2);
  color: var(--text-primary);
}

.nav-item.active {
  background: linear-gradient(135deg, rgba(34, 211, 238, 0.18), rgba(52, 211, 153, 0.1));
  border-color: rgba(34, 211, 238, 0.38);
  color: var(--text-primary);
  box-shadow: inset 0 1px 0 rgba(255, 255, 255, 0.08), 0 12px 28px rgba(34, 211, 238, 0.1);
}

.active-line {
  position: absolute;
  left: 6px;
  width: 3px;
  height: 18px;
  border-radius: 999px;
  background: linear-gradient(180deg, var(--accent), var(--accent-2));
  opacity: 0;
  transition: opacity var(--transition);
}

.nav-item.active .active-line {
  opacity: 1;
}

.nav-icon {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 22px;
  color: currentColor;
}

.nav-label {
  flex: 1;
  white-space: nowrap;
}

.nav-bottom {
  padding: 12px;
  border-top: 1px solid var(--border-color);
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.user-row {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 10px;
  border: 1px solid rgba(148, 163, 184, 0.14);
  border-radius: 16px;
  background: rgba(15, 23, 42, 0.48);
}

.user-avatar {
  width: 34px;
  height: 34px;
  border-radius: 12px;
  background: rgba(34, 211, 238, 0.14);
  color: var(--accent);
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 14px;
  font-weight: 800;
  border: 1px solid rgba(34, 211, 238, 0.24);
}

.user-meta {
  min-width: 0;
  display: flex;
  flex-direction: column;
  gap: 2px;
}

.user-name {
  font-size: 13px;
  color: var(--text-primary);
  font-weight: 700;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.user-status {
  font-size: 11px;
  color: var(--success);
}

.logout-btn {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 8px;
  min-height: 38px;
  padding: 9px 10px;
  border-radius: 13px;
  border: 1px solid transparent;
  background: transparent;
  color: var(--text-tertiary);
  font-size: 13px;
  font-weight: 600;
  transition: color var(--transition), background var(--transition), border-color var(--transition);
}

.logout-btn:hover {
  background: var(--danger-soft);
  border-color: rgba(251, 113, 133, 0.22);
  color: var(--danger);
}

@media (max-width: 820px) {
  .nav-rail {
    width: 74px;
    margin: 10px 0 10px 10px;
    border-radius: 18px;
  }

  .brand {
    justify-content: center;
    padding: 14px 10px;
  }

  .brand > div:not(.brand-mark),
  .nav-label,
  .user-meta,
  .logout-btn span {
    display: none;
  }

  .brand-mark {
    width: 40px;
    height: 40px;
  }

  .nav-item {
    justify-content: center;
    padding: 10px;
  }

  .active-line {
    left: 4px;
  }

  .user-row {
    justify-content: center;
    padding: 8px;
  }
}

@media (max-width: 700px) {
  .nav-rail {
    width: 60px;
    margin: 8px 0 8px 8px;
    border-radius: 16px;
  }

  .brand {
    padding: 10px 6px;
  }

  .brand-mark {
    width: 36px;
    height: 36px;
    border-radius: 12px;
    font-size: 16px;
  }

  .nav-section {
    padding: 8px 6px;
    gap: 4px;
  }

  .nav-item {
    min-height: 44px;
    padding: 8px;
  }

  .active-line {
    left: 2px;
  }

  .nav-bottom {
    padding: 8px 6px;
    gap: 6px;
  }

  .user-row {
    padding: 6px;
    border-radius: 12px;
  }

  .user-avatar {
    width: 32px;
    height: 32px;
  }

  .logout-btn {
    min-height: 44px;
    padding: 8px;
  }
}
</style>
