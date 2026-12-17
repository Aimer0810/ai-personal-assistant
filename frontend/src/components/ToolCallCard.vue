<template>
  <div class="tool-card" :class="{ expanded, done: tool.status === 'done', error: tool.status === 'error' }" @click="expanded = !expanded">
    <div class="tool-card-header">
      <span class="tool-status-icon">
        <span v-if="tool.status === 'pending'" class="spinner"></span>
        <svg v-else-if="tool.status === 'done'" width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="#10b981" stroke-width="2.5" stroke-linecap="round" stroke-linejoin="round"><polyline points="20 6 9 17 4 12"/></svg>
        <svg v-else width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="#ef4444" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><circle cx="12" cy="12" r="10"/><line x1="15" y1="9" x2="9" y2="15"/><line x1="9" y1="9" x2="15" y2="15"/></svg>
      </span>
      <span class="tool-name">{{ tool.name }}</span>
      <span class="tool-status-text" :class="tool.status">{{ statusText }}</span>
      <svg class="tool-arrow" :class="{ open: expanded }" width="12" height="12" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><polyline points="6 9 12 15 18 9"/></svg>
    </div>
    <Transition name="expand">
      <div v-if="expanded" class="tool-card-body">
        <div class="tool-section">
          <div class="tool-label">参数</div>
          <pre class="tool-code">{{ formatJson(tool.params) }}</pre>
        </div>
        <div v-if="tool.result" class="tool-section">
          <div class="tool-label">结果</div>
          <div class="tool-result">{{ tool.result }}</div>
        </div>
      </div>
    </Transition>
  </div>
</template>

<script setup>
import { ref, computed, watch } from 'vue'

const props = defineProps({ tool: { type: Object, required: true } })
const expanded = ref(props.tool.status === 'pending')
watch(() => props.tool.status, (s) => { if (s === 'pending') expanded.value = true })

const statusText = computed(() => {
  switch (props.tool.status) {
    case 'pending': return '执行中...'
    case 'done': return '已完成'
    case 'error': return '出错'
    default: return ''
  }
})

function formatJson(str) { try { return JSON.stringify(JSON.parse(str), null, 2) } catch { return str } }
</script>

<style scoped>
.tool-card {
  border: 1px solid var(--border-color); border-radius: 10px;
  margin: 6px 0; overflow: hidden; background: var(--bg-secondary);
  cursor: pointer; font-size: 13px; transition: all var(--transition);
}
.tool-card:hover { border-color: var(--border-hover); }
.tool-card.done { border-color: rgba(16,185,129,0.3); }
.tool-card.error { border-color: rgba(239,68,68,0.3); }
.tool-card-header { display: flex; align-items: center; gap: 8px; padding: 10px 14px; }
.tool-status-icon { display: flex; align-items: center; }
.spinner {
  width: 14px; height: 14px; border: 2px solid var(--border-color);
  border-top-color: var(--accent); border-radius: 50%;
  animation: spin 0.8s linear infinite;
}
.tool-name { font-weight: 600; flex: 1; color: var(--text-primary); }
.tool-status-text { font-size: 11px; }
.tool-status-text.pending { color: var(--warning); }
.tool-status-text.done { color: var(--success); }
.tool-status-text.error { color: var(--danger); }
.tool-arrow { color: var(--text-tertiary); transition: transform 0.2s; }
.tool-arrow.open { transform: rotate(180deg); }
.tool-card-body { padding: 4px 14px 14px; border-top: 1px solid var(--border-color); }
.tool-section { margin-top: 10px; }
.tool-label { font-size: 11px; color: var(--text-tertiary); margin-bottom: 6px; font-weight: 600; text-transform: uppercase; letter-spacing: 0.3px; }
.tool-code {
  background: var(--bg-primary); padding: 8px 10px; border-radius: 8px;
  font-size: 12px; white-space: pre-wrap; word-break: break-all;
  overflow-x: auto; border: 1px solid var(--border-color);
  font-family: var(--font-mono); color: var(--text-primary);
}
.tool-result { font-size: 13px; color: var(--text-primary); line-height: 1.6; }
.expand-enter-active { transition: all 0.2s ease; }
.expand-leave-active { transition: all 0.15s ease; }
.expand-enter-from, .expand-leave-to { opacity: 0; max-height: 0; }
@keyframes spin { to { transform: rotate(360deg); } }
</style>
