<template>
  <div class="page">
    <div class="page-header">
      <div class="header-bg"></div>
      <div class="header-content">
        <div class="header-icon">
          <svg width="24" height="24" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.5" stroke-linecap="round" stroke-linejoin="round"><path d="M17.5 19H9a7 7 0 1 1 6.71-9h1.79a4.5 4.5 0 1 1 0 9Z"/></svg>
        </div>
        <div>
          <h2>天气查询</h2>
          <p class="hint">自动定位当前城市，实时天气、24 小时预报、未来 3 天预报</p>
        </div>
      </div>
    </div>

    <div class="input-row">
      <input v-model="city" placeholder="输入城市名，例如：北京、上海、成都" @keyup.enter="doQuery" />
      <button class="locate-btn" @click="autoLocateWeather" title="自动定位">
        <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.5"><circle cx="12" cy="12" r="3"/><path d="M12 2v4m0 12v4M2 12h4m12 0h4"/></svg>
      </button>
      <button class="query-btn" @click="doQuery" :disabled="loading">
        <span v-if="loading" class="spinner"></span>
        <svg v-else width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M17.5 19H9a7 7 0 1 1 6.71-9h1.79a4.5 4.5 0 1 1 0 9Z"/></svg>
        <span>{{ loading ? '查询中' : '查询天气' }}</span>
      </button>
    </div>

    <div v-if="error" class="error">{{ error }}</div>

    <div v-if="resultText" class="result-card">
      <pre class="result-text">{{ resultText }}</pre>
    </div>

    <div v-if="!resultText && !loading" class="quick-cities">
      <p class="quick-title">快速查询</p>
      <div class="city-chips">
        <button v-for="c in quickCities" :key="c" class="chip" @click="city = c; doQuery()">{{ c }}</button>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import http from '../services/http.js'

const city = ref('')
const loading = ref(false)
const error = ref('')
const resultText = ref('')

const quickCities = ['北京', '上海', '广州', '深圳', '成都', '武汉', '杭州', '南京']

async function doQuery() {
  const c = city.value.trim()
  if (!c) return
  loading.value = true; error.value = ''; resultText.value = ''
  try {
    const { data } = await http.post('/api/tools/get_weather/invoke', { city: c })
    if (!data.success) { error.value = data.content || '查询失败'; return }
    resultText.value = data.content || ''
  } catch (e) {
    error.value = e?.response?.data?.error || e.message
  } finally { loading.value = false }
}

function autoLocateWeather() {
  if (!window.AMap) return
  const geo = new window.AMap.Geolocation({ enableHighAccuracy: true, timeout: 8000 })
  geo.getCurrentPosition((status, result) => {
    if (status === 'complete' && result.position) {
      const ac = result.addressComponent || {}
      let c = ac.city || ac.province || ''
      if (!c) {
        // 反向地理编码获取城市
        const geocoder = new window.AMap.Geocoder()
        geocoder.getAddress([result.position.lng, result.position.lat], (gs, gr) => {
          if (gs === 'complete' && gr.regeocode) {
            const rc = gr.regeocode.addressComponent || {}
            c = rc.city || rc.province || ''
            if (c) { city.value = c; doQuery() }
          }
        })
      } else {
        city.value = c
        doQuery()
      }
    } else {
      // GPS 失败，用 IP 定位
      const ipGeo = new window.AMap.CitySearch()
      ipGeo.getLocalCity((s, r) => {
        if (s === 'complete' && r.city) {
          city.value = r.city || r.province
          doQuery()
        }
      })
    }
  })
}

onMounted(() => { autoLocateWeather() })
</script>

<style scoped>
.page { flex: 1; overflow-y: auto; padding: 28px 36px; max-width: 800px; margin: 0 auto; width: 100%; }
.page-header {
  position: relative; border-radius: 18px; overflow: hidden;
  margin-bottom: 24px; padding: 24px 24px 20px;
}
.header-bg {
  position: absolute; inset: 0;
  background: linear-gradient(135deg, rgba(59,130,246,0.06) 0%, rgba(99,102,241,0.04) 100%);
  border: 1px solid var(--border-color); border-radius: 18px;
}
.header-content { position: relative; display: flex; align-items: center; gap: 14px; }
.header-icon {
  width: 44px; height: 44px; border-radius: 12px;
  background: rgba(59,130,246,0.1); color: #3b82f6;
  display: flex; align-items: center; justify-content: center;
}
.page-header h2 { font-size: 20px; font-weight: 700; letter-spacing: -0.3px; margin-bottom: 2px; }
.hint { color: var(--text-secondary); font-size: 13px; margin: 0; }

.input-row { display: flex; gap: 10px; margin-bottom: 16px; }
.input-row input {
  flex: 1; padding: 12px 16px; border-radius: var(--radius-sm);
  background: var(--bg-card); border: 1px solid var(--border-color);
  color: var(--text-primary); font-size: 14px; outline: none;
  font-family: var(--font-sans); transition: border-color var(--transition);
}
.input-row input:focus { border-color: var(--accent); }
.locate-btn {
  width: 44px; height: 44px; border: none; border-radius: var(--radius-sm);
  background: var(--bg-card); border: 1px solid var(--border-color);
  color: var(--text-secondary); display: flex; align-items: center;
  justify-content: center; cursor: pointer; transition: all var(--transition);
  flex-shrink: 0;
}
.locate-btn:hover { color: var(--accent); border-color: var(--accent); background: var(--accent-soft); }
.query-btn {
  display: inline-flex; align-items: center; gap: 8px;
  padding: 12px 22px; border-radius: var(--radius-sm); border: none;
  background: var(--accent); color: #fff;
  font-size: 13px; font-weight: 600; cursor: pointer;
  font-family: var(--font-sans); transition: all var(--transition);
}
.query-btn:hover { background: var(--accent-hover); }
.query-btn:disabled { opacity: 0.6; cursor: not-allowed; }
.spinner {
  width: 14px; height: 14px; border: 2px solid rgba(255,255,255,0.3);
  border-top-color: #fff; border-radius: 50%;
  animation: spin 0.6s linear infinite;
}

.error {
  margin-bottom: 12px; padding: 10px 14px; border-radius: var(--radius-sm);
  background: var(--danger-soft); color: var(--danger); font-size: 13px;
}
.result-card {
  padding: 18px 20px; border-radius: var(--radius);
  background: var(--bg-card); border: 1px solid var(--border-color);
}
.result-text {
  margin: 0; font-size: 14px; line-height: 1.8;
  white-space: pre-wrap; word-wrap: break-word;
  font-family: var(--font-sans); color: var(--text-primary);
}

.quick-cities { margin-top: 24px; }
.quick-title { font-size: 13px; color: var(--text-tertiary); margin: 0 0 10px; }
.city-chips { display: flex; flex-wrap: wrap; gap: 8px; }
.chip {
  padding: 8px 16px; border-radius: 20px; border: 1px solid var(--border-color);
  background: var(--bg-card); color: var(--text-primary);
  font-size: 13px; cursor: pointer; transition: all var(--transition);
  font-family: var(--font-sans);
}
.chip:hover { border-color: var(--accent); color: var(--accent); background: var(--accent-soft); }

@keyframes spin { to { transform: rotate(360deg); } }

@media (max-width: 700px) {
  .page { padding: 16px 12px 24px; }
  .page-header { padding: 16px 14px; margin-bottom: 16px; }
  .page-header h2 { font-size: 18px; }
  .header-icon { width: 38px; height: 38px; }
  .input-row { flex-wrap: wrap; gap: 8px; }
  .input-row input { flex: 1 1 0; min-width: 0; }
  .locate-btn { width: 44px; height: 44px; }
  .query-btn { flex: 1 0 100%; justify-content: center; min-height: 44px; }
  .result-card { padding: 14px; }
  .chip { padding: 10px 16px; }
}
</style>
