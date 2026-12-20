<template>
  <div class="input-container">
    <div class="message-input">
      <textarea
        ref="inputRef"
        v-model="text"
        class="input-textarea"
        :placeholder="placeholder"
        rows="1"
        :disabled="store.isStreaming"
        @keydown.enter.exact.prevent="send"
        @input="autoResize"
      ></textarea>
      <button
        v-if="!store.isStreaming"
        class="send-btn"
        :class="{ active: text.trim() }"
        :disabled="!text.trim()"
        @click="send"
      >
        <svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><line x1="12" y1="19" x2="12" y2="5"/><polyline points="5 12 12 5 19 12"/></svg>
      </button>
      <button v-else class="stop-btn" @click="store.stopStreaming()">
        <svg width="16" height="16" viewBox="0 0 24 24" fill="currentColor"><rect x="4" y="4" width="16" height="16" rx="2"/></svg>
      </button>
    </div>
  </div>
</template>

<script setup>
import { ref, nextTick, watch } from 'vue'
import { useChatStore } from '../stores/chatStore.js'

const store = useChatStore()
const text = ref('')
const inputRef = ref(null)
const placeholder = window.matchMedia('(max-width: 700px)').matches
  ? '输入消息...'
  : '输入消息... (Enter 发送 · Shift+Enter 换行)'

function send() {
  if (!text.value.trim()) return
  store.sendMessage(text.value)
  text.value = ''
  nextTick(() => { if (inputRef.value) inputRef.value.style.height = 'auto' })
}

watch(() => store.pendingMessage, (msg) => {
  if (msg) { store.pendingMessage = ''; store.sendMessage(msg) }
})

function autoResize() {
  const el = inputRef.value
  if (!el) return
  el.style.height = 'auto'
  el.style.height = Math.min(el.scrollHeight, 150) + 'px'
}
</script>

<style scoped>
.input-container { padding: 0 20px 20px; position: relative; z-index: 1; }
.message-input {
  display: flex; align-items: flex-end; gap: 10px;
  padding: 8px 8px 8px 16px;
  background: var(--bg-card); border: 1px solid var(--border-color);
  border-radius: 16px; box-shadow: var(--shadow-lg);
  transition: border-color var(--transition), box-shadow var(--transition);
}
.message-input:focus-within {
  border-color: var(--accent);
  box-shadow: var(--shadow-lg), 0 0 0 3px var(--accent-glow);
}
.input-textarea {
  flex: 1; border: none; padding: 8px 0; font-size: 14px; font-family: var(--font-sans);
  resize: none; outline: none; background: transparent; color: var(--text-primary);
  max-height: 150px; line-height: 1.5;
}
.input-textarea::placeholder { color: var(--text-tertiary); }
.send-btn, .stop-btn {
  width: 40px; height: 40px; border: none; border-radius: 10px;
  display: flex; align-items: center; justify-content: center;
  cursor: pointer; transition: all var(--transition); flex-shrink: 0;
}
.send-btn { background: var(--bg-secondary); color: var(--text-tertiary); opacity: 0.6; }
.send-btn.active { background: var(--accent); color: #fff; opacity: 1; }
.send-btn.active:hover { background: var(--accent-hover); transform: scale(1.05); }
.stop-btn { background: var(--danger); color: #fff; }
.stop-btn:hover { transform: scale(1.05); }

@media (max-width: 700px) {
  .input-container { padding: 0 10px 10px; }
  .message-input { padding: 6px 6px 6px 12px; gap: 8px; border-radius: 14px; }
  .input-textarea { padding: 8px 0; min-height: 36px; }
  .send-btn, .stop-btn { width: 44px; height: 44px; }
}
</style>
