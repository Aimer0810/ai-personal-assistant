<template>
  <div class="page">
    <div class="page-header">
      <div class="header-bg"></div>
      <div class="header-content">
        <div class="header-icon">
          <svg width="24" height="24" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.5" stroke-linecap="round" stroke-linejoin="round"><rect x="4" y="2" width="16" height="20" rx="2"/><line x1="8" y1="6" x2="16" y2="6"/><line x1="8" y1="10" x2="8" y2="10.01"/><line x1="12" y1="10" x2="12" y2="10.01"/><line x1="16" y1="10" x2="16" y2="10.01"/><line x1="8" y1="14" x2="8" y2="14.01"/><line x1="12" y1="14" x2="12" y2="14.01"/><line x1="16" y1="14" x2="16" y2="14.01"/><line x1="8" y1="18" x2="8" y2="18.01"/><line x1="12" y1="18" x2="12" y2="18.01"/><line x1="16" y1="18" x2="16" y2="18.01"/></svg>
        </div>
        <div>
          <h2>计算器</h2>
          <p class="hint">加减乘除、乘方、括号、sqrt / abs / sin / cos / log</p>
        </div>
      </div>
    </div>

    <div class="calc-shell">
      <div class="display">
        <div class="display-expr">{{ expr || '0' }}</div>
        <div v-if="resultText" class="display-result">= {{ resultText }}</div>
      </div>

      <div class="btn-grid">
        <button class="btn span2 btn-clear" @click="clear">C</button>
        <button class="btn btn-op" @click="append('(')">(</button>
        <button class="btn btn-op" @click="append(')')">)</button>
        <button v-for="b in buttons" :key="b.label" :class="['btn', b.cls]" @click="handleBtn(b)">{{ b.label }}</button>
        <button class="btn span2 btn-eq" @click="calculate">=</button>
      </div>

      <div class="expr-row">
        <input v-model="expr" placeholder="或直接输入表达式…" @keyup.enter="calculate" />
        <button class="go-btn" @click="calculate">计算</button>
      </div>

      <div v-if="error" class="error">{{ error }}</div>

      <div v-if="history.length" class="hist">
        <div class="hist-title">历史记录</div>
        <div v-for="(h, i) in history" :key="i" class="hist-item" @click="expr = h.expr">
          <span class="hist-expr">{{ h.expr }}</span>
          <span class="hist-result">= {{ h.result }}</span>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref } from 'vue'
import http from '../services/http.js'

const expr = ref('')
const resultText = ref('')
const error = ref('')
const history = ref([])

const buttons = [
  { label: '7', cls: '' }, { label: '8', cls: '' }, { label: '9', cls: '' }, { label: '÷', cls: 'btn-op', val: '/' },
  { label: '4', cls: '' }, { label: '5', cls: '' }, { label: '6', cls: '' }, { label: '×', cls: 'btn-op', val: '*' },
  { label: '1', cls: '' }, { label: '2', cls: '' }, { label: '3', cls: '' }, { label: '-', cls: 'btn-op' },
  { label: '0', cls: '' }, { label: '.', cls: '' }, { label: '^', cls: 'btn-op' }, { label: '+', cls: 'btn-op' },
  { label: 'sqrt(', cls: 'btn-fn' }, { label: 'log(', cls: 'btn-fn' }, { label: 'sin(', cls: 'btn-fn' }, { label: 'cos(', cls: 'btn-fn' },
]

function handleBtn(b) { append(b.val || b.label) }
function append(ch) { expr.value += ch; resultText.value = ''; error.value = '' }
function clear() { expr.value = ''; resultText.value = ''; error.value = '' }

async function calculate() {
  const e = expr.value.trim()
  if (!e) return
  error.value = ''
  try {
    const { data } = await http.post('/api/tools/calculator/invoke', { expression: e })
    if (!data.success) { error.value = data.content || '计算失败'; return }
    const parts = data.content.split(' = ')
    resultText.value = parts[parts.length - 1]
    history.value.unshift({ expr: e, result: resultText.value })
    if (history.value.length > 20) history.value.pop()
  } catch (err) { error.value = err?.response?.data?.error || err.message }
}
</script>

<style scoped>
.page { flex: 1; overflow-y: auto; padding: 28px 36px; max-width: 480px; margin: 0 auto; width: 100%; }
.page-header {
  position: relative; border-radius: 18px; overflow: hidden;
  margin-bottom: 24px; padding: 24px 24px 20px;
}
.header-bg {
  position: absolute; inset: 0;
  background: linear-gradient(135deg, rgba(16,185,129,0.06) 0%, rgba(34,197,94,0.04) 100%);
  border: 1px solid var(--border-color); border-radius: 18px;
}
.header-content { position: relative; display: flex; align-items: center; gap: 14px; }
.header-icon {
  width: 44px; height: 44px; border-radius: 12px;
  background: rgba(16,185,129,0.1); color: #10b981;
  display: flex; align-items: center; justify-content: center;
}
.page-header h2 { font-size: 20px; font-weight: 700; letter-spacing: -0.3px; margin-bottom: 2px; }
.hint { color: var(--text-secondary); font-size: 13px; margin: 0; }

.calc-shell { display: flex; flex-direction: column; gap: 12px; }
.display {
  background: var(--bg-card); border: 1px solid var(--border-color);
  border-radius: var(--radius); padding: 18px 20px; min-height: 80px;
  display: flex; flex-direction: column; justify-content: flex-end; align-items: flex-end; gap: 6px;
}
.display-expr { font-size: 24px; font-weight: 300; word-break: break-all; text-align: right; color: var(--text-primary); }
.display-result { font-size: 32px; font-weight: 700; color: var(--accent); }

.btn-grid { display: grid; grid-template-columns: repeat(4, 1fr); gap: 6px; }
.btn {
  padding: 14px; border-radius: var(--radius-sm); border: 1px solid var(--border-color);
  background: var(--bg-card); color: var(--text-primary);
  font-size: 15px; cursor: pointer; transition: all var(--transition);
  font-family: var(--font-sans);
}
.btn:hover { background: var(--bg-secondary); border-color: var(--border-hover); }
.btn:active { transform: scale(0.97); }
.span2 { grid-column: span 2; }
.btn-clear { background: var(--danger-soft); color: var(--danger); border-color: transparent; }
.btn-clear:hover { background: rgba(239,68,68,0.15); }
.btn-op { background: var(--accent-soft); color: var(--accent); border-color: transparent; font-size: 16px; }
.btn-fn { background: rgba(6,182,212,0.08); color: #06b6d4; border-color: transparent; font-size: 12px; }
.btn-eq { background: var(--accent); color: #fff; border-color: transparent; font-size: 16px; font-weight: 700; }
.btn-eq:hover { background: var(--accent-hover); }

.expr-row { display: flex; gap: 8px; }
.expr-row input {
  flex: 1; padding: 10px 14px; border-radius: var(--radius-sm);
  background: var(--bg-card); border: 1px solid var(--border-color);
  color: var(--text-primary); font-size: 14px; font-family: var(--font-mono); outline: none;
  transition: border-color var(--transition);
}
.expr-row input:focus { border-color: var(--accent); }
.go-btn {
  padding: 10px 16px; border-radius: var(--radius-sm); border: none;
  background: var(--accent-soft); color: var(--accent);
  font-size: 13px; font-weight: 600; cursor: pointer;
  font-family: var(--font-sans); transition: all var(--transition);
}
.go-btn:hover { background: rgba(99,102,241,0.15); }

.error { padding: 10px 14px; border-radius: var(--radius-sm); background: var(--danger-soft); color: var(--danger); font-size: 13px; }
.hist { border-top: 1px solid var(--border-color); padding-top: 12px; }
.hist-title { font-size: 11px; color: var(--text-tertiary); margin-bottom: 8px; font-weight: 600; text-transform: uppercase; letter-spacing: 0.5px; }
.hist-item { display: flex; justify-content: space-between; align-items: center; padding: 8px 10px; border-radius: 8px; cursor: pointer; font-size: 13px; transition: background var(--transition); }
.hist-item:hover { background: var(--bg-secondary); }
.hist-expr { color: var(--text-secondary); font-family: var(--font-mono); }
.hist-result { color: var(--accent); font-weight: 600; }

@media (max-width: 700px) {
  .page { padding: 16px 12px 24px; }
  .page-header { padding: 16px 14px; margin-bottom: 16px; }
  .page-header h2 { font-size: 18px; }
  .header-icon { width: 38px; height: 38px; }
  .display { min-height: 72px; padding: 14px 16px; }
  .display-expr { font-size: 20px; }
  .display-result { font-size: 26px; }
  .btn { padding: 12px 0; min-height: 44px; }
  .btn-grid { gap: 5px; }
  .expr-row input, .go-btn { min-height: 44px; }
  .expr-row input { min-width: 0; }
  .go-btn { flex-shrink: 0; white-space: nowrap; padding: 10px 14px; }
  .hist-item { padding: 10px; }
}
</style>
