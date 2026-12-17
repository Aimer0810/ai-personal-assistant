<template>
  <div class="chat-page">
    <aside class="session-bar" :class="{ collapsed: barCollapsed }">
      <div class="bar-header">
        <button class="collapse-btn" @click="barCollapsed = !barCollapsed">
          <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.5" stroke-linecap="round" stroke-linejoin="round"><polyline v-if="!barCollapsed" points="11 17 6 12 11 7"/><polyline v-else points="13 7 18 12 13 17"/></svg>
        </button>
        <button v-if="!barCollapsed" class="new-btn" @click="store.createSession()">
          <svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><line x1="12" y1="5" x2="12" y2="19"/><line x1="5" y1="12" x2="19" y2="12"/></svg>
          <span>新建对话</span>
        </button>
      </div>

      <template v-if="!barCollapsed">
        <div class="session-list">
          <div class="section-label">历史会话</div>
          <TransitionGroup name="sess">
            <div v-for="sess in store.sessions" :key="sess.id"
                 class="session-item" :class="{ active: sess.id === store.currentSessionId, editing: editingId === sess.id }"
                 @click="store.switchSession(sess.id)">
              <span class="dot"></span>
              <input v-if="editingId === sess.id" v-model="editTitle" class="rename-input"
                     @keydown.enter="saveRename(sess)" @keydown.escape="editingId = null" @click.stop ref="renameRef" />
              <span v-else class="title">{{ sess.title }}</span>
              <button class="act-btn" @click.stop="startRename(sess)" :title="editingId === sess.id ? '保存' : '重命名'">
                <svg v-if="editingId === sess.id" width="12" height="12" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.5" stroke-linecap="round" stroke-linejoin="round"><polyline points="20 6 9 17 4 12"/></svg>
                <svg v-else width="12" height="12" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.5" stroke-linecap="round" stroke-linejoin="round"><path d="M17 3a2.85 2.83 0 1 1 4 4L7.5 20.5 2 22l1.5-5.5Z"/></svg>
              </button>
              <button class="act-btn del" @click.stop="confirmDelete(sess.id)">
                <svg width="12" height="12" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.5" stroke-linecap="round" stroke-linejoin="round"><line x1="18" y1="6" x2="6" y2="18"/><line x1="6" y1="6" x2="18" y2="18"/></svg>
              </button>
            </div>
          </TransitionGroup>
          <div v-if="!store.sessions.length" class="empty">暂无会话</div>
        </div>

        <div class="bar-footer">
          <button class="theme-btn" @click="toggleTheme">
            <svg v-if="theme === 'dark'" width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.5" stroke-linecap="round" stroke-linejoin="round"><circle cx="12" cy="12" r="5"/><line x1="12" y1="1" x2="12" y2="3"/><line x1="12" y1="21" x2="12" y2="23"/><line x1="4.22" y1="4.22" x2="5.64" y2="5.64"/><line x1="18.36" y1="18.36" x2="19.78" y2="19.78"/><line x1="1" y1="12" x2="3" y2="12"/><line x1="21" y1="12" x2="23" y2="12"/><line x1="4.22" y1="19.78" x2="5.64" y2="18.36"/><line x1="18.36" y1="5.64" x2="19.78" y2="4.22"/></svg>
            <svg v-else width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.5" stroke-linecap="round" stroke-linejoin="round"><path d="M21 12.79A9 9 0 1 1 11.21 3 7 7 0 0 0 21 12.79z"/></svg>
            <span>{{ theme === 'dark' ? '亮色模式' : '暗色模式' }}</span>
          </button>
          <button class="clear-btn" @click="store.clearCurrentHistory()">
            <svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.5" stroke-linecap="round" stroke-linejoin="round"><polyline points="3 6 5 6 21 6"/><path d="M19 6v14a2 2 0 0 1-2 2H7a2 2 0 0 1-2-2V6m3 0V4a2 2 0 0 1 2-2h4a2 2 0 0 1 2 2v2"/></svg>
            <span>清除当前会话</span>
          </button>
        </div>
      </template>
    </aside>

    <div class="chat-main">
      <ChatWindow />
      <MessageInput />
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted, nextTick } from 'vue'
import ChatWindow from './ChatWindow.vue'
import MessageInput from './MessageInput.vue'
import { useChatStore } from '../stores/chatStore.js'

const store = useChatStore()
const barCollapsed = ref(false)
const editingId = ref(null)
const editTitle = ref('')
const renameRef = ref(null)
const theme = ref('light')

function startRename(sess) { editingId.value = sess.id; editTitle.value = sess.title; nextTick(() => renameRef.value?.focus?.()) }
function saveRename(sess) { if (editTitle.value.trim()) store.renameCurrentSession(sess.id, editTitle.value.trim()); editingId.value = null }
function confirmDelete(id) { if (confirm('确定要删除这个会话吗？')) store.removeSession(id) }
function toggleTheme() { theme.value = theme.value === 'dark' ? 'light' : 'dark'; document.documentElement.setAttribute('data-theme', theme.value) }
onMounted(() => { const saved = document.documentElement.getAttribute('data-theme'); if (saved) theme.value = saved })
</script>

<style scoped>
.chat-page { display: flex; flex: 1; min-height: 0; overflow: hidden; }
.session-bar {
  width: 240px; flex-shrink: 0;
  background: var(--bg-sidebar); border-right: 1px solid var(--border-color);
  display: flex; flex-direction: column; transition: width 0.2s ease;
  backdrop-filter: var(--backdrop-blur);
}
.session-bar.collapsed { width: 48px; }
.bar-header { display: flex; align-items: center; gap: 6px; padding: 12px 8px; border-bottom: 1px solid var(--border-color); }
.collapse-btn {
  width: 32px; height: 32px; border-radius: 8px; border: none;
  background: transparent; color: var(--text-secondary);
  cursor: pointer; display: flex; align-items: center; justify-content: center;
  transition: all var(--transition); flex-shrink: 0;
}
.collapse-btn:hover { background: var(--bg-secondary); color: var(--text-primary); }
.new-btn {
  flex: 1; display: flex; align-items: center; gap: 6px;
  padding: 8px 12px; border-radius: 8px; border: none;
  background: var(--accent); color: #fff;
  font-size: 13px; font-weight: 600; cursor: pointer;
  font-family: var(--font-sans); transition: all var(--transition);
}
.new-btn:hover { background: var(--accent-hover); }
.session-list { flex: 1; overflow-y: auto; padding: 8px; }
.section-label { font-size: 11px; color: var(--text-tertiary); padding: 8px 8px 4px; font-weight: 600; text-transform: uppercase; letter-spacing: 0.5px; }
.session-item {
  display: flex; align-items: center; gap: 6px;
  padding: 8px 10px; border-radius: 8px; cursor: pointer;
  font-size: 13px; color: var(--text-primary); margin-bottom: 2px;
  transition: background var(--transition);
}
.session-item:hover { background: var(--bg-secondary); }
.session-item.active { background: var(--accent-soft); }
.dot { width: 6px; height: 6px; border-radius: 50%; background: var(--text-tertiary); flex-shrink: 0; }
.session-item.active .dot { background: var(--accent); }
.title { flex: 1; white-space: nowrap; overflow: hidden; text-overflow: ellipsis; }
.act-btn {
  display: none; background: none; border: none; color: var(--text-tertiary);
  cursor: pointer; padding: 4px; border-radius: 4px; flex-shrink: 0;
  transition: color var(--transition);
}
.act-btn:hover { color: var(--accent); }
.act-btn.del:hover { color: var(--danger); }
.session-item:hover .act-btn { display: flex; }
.rename-input {
  flex: 1; border: 1px solid var(--accent); border-radius: 6px;
  padding: 2px 6px; font-size: 12px; background: var(--bg-primary);
  color: var(--text-primary); outline: none;
}
.empty { font-size: 12px; color: var(--text-tertiary); padding: 12px 8px; text-align: center; }
.bar-footer {
  border-top: 1px solid var(--border-color); padding: 10px;
  display: flex; flex-direction: column; gap: 4px;
}
.theme-btn, .clear-btn {
  display: flex; align-items: center; gap: 8px;
  padding: 8px 10px; border-radius: 8px; border: none;
  background: transparent; color: var(--text-secondary);
  font-size: 12px; cursor: pointer; font-family: var(--font-sans);
  transition: all var(--transition);
}
.theme-btn:hover { background: var(--bg-secondary); color: var(--text-primary); }
.clear-btn:hover { background: var(--danger-soft); color: var(--danger); }
.chat-main { flex: 1; display: flex; flex-direction: column; min-width: 0; }
.sess-enter-active { transition: all 0.3s ease; }
.sess-leave-active { transition: all 0.2s ease; }
.sess-enter-from, .sess-leave-to { opacity: 0; transform: translateX(-8px); }
</style>
