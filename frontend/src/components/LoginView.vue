<template>
  <div class="login-wrap">
    <div class="login-card">
      <div class="brand">
        <div class="brand-mark">AI</div>
        <h1>AI Assistant</h1>
        <p class="brand-sub">主动式智能体 · 你的私人知识管家</p>
      </div>

      <div class="tabs">
        <button :class="['tab', { active: mode === 'login' }]" @click="mode = 'login'">登录</button>
        <button :class="['tab', { active: mode === 'register' }]" @click="mode = 'register'">注册</button>
      </div>

      <form @submit.prevent="submit" class="form">
        <label>
          <span>用户名</span>
          <input v-model="username" type="text" autocomplete="username" placeholder="3 位以上" required />
        </label>
        <label v-if="mode === 'register'">
          <span>昵称（可选）</span>
          <input v-model="nickname" type="text" placeholder="留空则同用户名" />
        </label>
        <label>
          <span>密码</span>
          <input v-model="password" type="password" autocomplete="current-password" placeholder="6 位以上" required />
        </label>

        <div v-if="error" class="error">{{ error }}</div>

        <button class="submit" type="submit" :disabled="loading">
          <span v-if="loading" class="spinner"></span>
          {{ loading ? '处理中...' : (mode === 'login' ? '登录' : '注册并登录') }}
        </button>
      </form>

      <div class="hint">
        {{ mode === 'login' ? '没有账号？' : '已有账号？' }}
        <a href="#" @click.prevent="mode = mode === 'login' ? 'register' : 'login'">
          {{ mode === 'login' ? '立即注册' : '去登录' }}
        </a>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref } from 'vue'
import { login, register } from '../services/auth.js'

const emit = defineEmits(['logged-in'])
const mode = ref('login')
const username = ref('')
const password = ref('')
const nickname = ref('')
const loading = ref(false)
const error = ref('')

async function submit() {
  error.value = ''; loading.value = true
  try {
    const user = mode.value === 'login'
      ? await login(username.value.trim(), password.value)
      : await register(username.value.trim(), password.value, nickname.value.trim())
    emit('logged-in', user)
  } catch (e) {
    error.value = e?.response?.data?.error || e?.message || '操作失败'
  } finally { loading.value = false }
}
</script>

<style scoped>
.login-wrap {
  position: fixed; inset: 0;
  display: flex; align-items: center; justify-content: center;
  background: var(--bg-primary); z-index: 1000;
}
.login-card {
  width: 100%; max-width: 380px;
  background: var(--bg-card);
  border: 1px solid var(--border-color);
  border-radius: 18px;
  padding: 36px 32px;
  box-shadow: var(--shadow-xl);
  animation: scaleIn 0.3s ease-out both;
}
.brand { text-align: center; margin-bottom: 28px; }
.brand-mark {
  width: 48px; height: 48px; border-radius: 12px; margin: 0 auto 14px;
  background: var(--accent); color: #fff;
  display: flex; align-items: center; justify-content: center;
  font-size: 18px; font-weight: 800; letter-spacing: -0.5px;
}
.brand h1 { font-size: 22px; font-weight: 700; color: var(--text-primary); margin-bottom: 4px; letter-spacing: -0.3px; }
.brand-sub { color: var(--text-secondary); font-size: 13px; margin: 0; }

.tabs { display: flex; gap: 4px; margin-bottom: 24px; background: var(--bg-secondary); padding: 4px; border-radius: var(--radius-sm); }
.tab {
  flex: 1; padding: 9px; border: none; background: transparent;
  color: var(--text-secondary); cursor: pointer; border-radius: 8px;
  font-size: 13px; font-weight: 500; font-family: var(--font-sans);
  transition: all var(--transition);
}
.tab.active { background: var(--bg-card); color: var(--text-primary); font-weight: 600; box-shadow: var(--shadow-xs); }

.form { display: flex; flex-direction: column; gap: 14px; }
label { display: flex; flex-direction: column; gap: 6px; }
label span { font-size: 12px; color: var(--text-secondary); font-weight: 500; }
input {
  padding: 11px 14px; border-radius: var(--radius-sm);
  background: var(--bg-secondary); border: 1px solid var(--border-color);
  color: var(--text-primary); font-size: 14px; outline: none;
  font-family: var(--font-sans); transition: border-color var(--transition);
}
input:focus { border-color: var(--accent); }
input::placeholder { color: var(--text-tertiary); }

.error {
  color: var(--danger); font-size: 13px; padding: 10px 12px;
  background: var(--danger-soft); border-radius: var(--radius-sm);
}

.submit {
  display: flex; align-items: center; justify-content: center; gap: 8px;
  margin-top: 8px; padding: 12px;
  border: none; border-radius: var(--radius-sm);
  background: var(--accent); color: #fff; font-size: 14px; font-weight: 600;
  cursor: pointer; font-family: var(--font-sans);
  transition: all var(--transition);
}
.submit:hover { background: var(--accent-hover); }
.submit:disabled { opacity: 0.6; cursor: not-allowed; }
.spinner {
  width: 16px; height: 16px; border: 2px solid rgba(255,255,255,0.3);
  border-top-color: #fff; border-radius: 50%;
  animation: spin 0.6s linear infinite;
}

.hint { margin-top: 18px; text-align: center; font-size: 13px; color: var(--text-secondary); }
.hint a { color: var(--accent); text-decoration: none; font-weight: 500; }

@keyframes scaleIn { from { opacity: 0; transform: scale(0.95); } to { opacity: 1; transform: scale(1); } }
@keyframes spin { to { transform: rotate(360deg); } }

.login-wrap {
  padding: calc(16px + env(safe-area-inset-top)) 16px calc(16px + env(safe-area-inset-bottom));
  overflow-y: auto;
}

@media (max-width: 480px) {
  .login-card { padding: 26px 18px; border-radius: 16px; }
  .brand { margin-bottom: 20px; }
  .tabs { margin-bottom: 18px; }
  .tab { padding: 11px; }
  input { padding: 13px 14px; }
  .submit { padding: 14px; min-height: 46px; }
}

@media (max-height: 620px) {
  .login-wrap { align-items: flex-start; }
}
</style>
