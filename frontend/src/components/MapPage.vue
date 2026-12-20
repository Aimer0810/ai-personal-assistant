<template>
  <div class="map-page">
    <!-- Top Bar -->
    <div class="top-bar">
      <div class="search-wrap">
        <svg class="search-icon" width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.5"><circle cx="11" cy="11" r="8"/><line x1="21" y1="21" x2="16.65" y2="16.65"/></svg>
        <input v-model="searchText" placeholder="搜索地点..." @keyup.enter="doSearch" />
        <button class="btn-search" @click="doSearch">搜索</button>
        <button class="btn-locate" @click="locate" title="定位到当前位置">
          <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.5"><circle cx="12" cy="12" r="3"/><path d="M12 2v4m0 12v4M2 12h4m12 0h4"/></svg>
        </button>
      </div>
      <div class="city-tag" :class="{ locating: !cityReady }" @click="showCityPicker = !showCityPicker">
        <svg width="12" height="12" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.5"><path d="M21 10c0 7-9 13-9 13s-9-6-9-13a9 9 0 0 1 18 0z"/><circle cx="12" cy="10" r="3"/></svg>
        <span>{{ cityReady ? currentCity : '定位中...' }}</span>
        <svg width="10" height="10" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><polyline points="6 9 12 15 18 9"/></svg>
      </div>
      <div v-if="showCityPicker" class="city-picker">
        <input v-model="citySearch" placeholder="搜索城市..." class="city-search-input" @input="filterCities" />
        <div class="city-list">
          <div v-for="c in filteredCities" :key="c" class="city-item" @click="selectCity(c)">{{ c }}</div>
        </div>
      </div>
    </div>

    <!-- Map Container -->
    <div ref="mapRef" class="map-container"></div>

    <!-- Route Panel -->
    <div class="route-panel" :class="{ open: showRoute }">
      <button class="panel-toggle" @click="showRoute = !showRoute">
        <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.5"><path d="M18 6L6 18"/><path d="M8 6h10v10"/></svg>
        <span>路线</span>
      </button>
      <div v-if="showRoute" class="panel-body">
        <div class="route-inputs">
          <div class="route-input-wrap">
            <div class="route-input-row">
              <span class="route-dot start"></span>
              <input v-model="routeStart" placeholder="输入起点地名" @input="onRouteInput('start')" @focus="onRouteInput('start')" />
            </div>
            <div v-if="startSuggestions.length" class="suggest-list">
              <div v-for="(s, i) in startSuggestions" :key="i" class="suggest-item" @click="selectSuggestion('start', s)">
                <span class="suggest-name">{{ s.name }}</span>
                <span class="suggest-addr">{{ s.address || s.district }}</span>
              </div>
            </div>
          </div>
          <div class="route-input-wrap">
            <div class="route-input-row">
              <span class="route-dot end"></span>
              <input v-model="routeEnd" placeholder="输入终点地名" @input="onRouteInput('end')" @focus="onRouteInput('end')" />
            </div>
            <div v-if="endSuggestions.length" class="suggest-list">
              <div v-for="(s, i) in endSuggestions" :key="i" class="suggest-item" @click="selectSuggestion('end', s)">
                <span class="suggest-name">{{ s.name }}</span>
                <span class="suggest-addr">{{ s.address || s.district }}</span>
              </div>
            </div>
          </div>
        </div>
        <div class="route-modes">
          <button v-for="m in routeModes" :key="m.id" :class="['mode-btn', { active: routeMode === m.id }]" @click="routeMode = m.id">
            <span v-html="m.icon"></span>
            <span>{{ m.label }}</span>
          </button>
        </div>
        <button class="btn-plan" @click="planRoute">规划路线</button>
        <div v-if="routeResult" class="route-result">
          <div class="route-info">
            <span class="route-dist">{{ routeResult.distance }}</span>
            <span class="route-time">{{ routeResult.duration }}</span>
          </div>
        </div>
      </div>
    </div>

    <!-- Nearby Panel -->
    <div class="nearby-bar">
      <span class="nearby-label">周边:</span>
      <button v-for="p in poiTypes" :key="p.type" class="nearby-btn" @click="searchNearby(p.type, p.name)">
        <span v-html="p.icon"></span>
        <span>{{ p.name }}</span>
      </button>
    </div>

    <!-- Error -->
    <div v-if="error" class="map-error">{{ error }}</div>
  </div>
</template>

<script setup>
import { ref, onMounted, onBeforeUnmount, nextTick } from 'vue'

const mapRef = ref(null)
const searchText = ref('')
const error = ref('')
const cityReady = ref(false)
const showCityPicker = ref(false)
const citySearch = ref('')

const hotCities = ['北京','上海','广州','深圳','杭州','成都','武汉','南京','重庆','西安','长沙','岳阳','苏州','天津','郑州','合肥','青岛','厦门','昆明','南宁','贵阳','南昌','福州','济南','太原','石家庄','哈尔滨','长春','沈阳','大连','无锡','宁波','温州','珠海','佛山','东莞','中山','惠州','泉州','漳州','赣州','株洲','湘潭','衡阳','邵阳','常德','张家界','益阳','郴州','永州','怀化','娄底']
const filteredCities = ref([...hotCities])

function filterCities() {
  const q = citySearch.value.trim()
  if (!q) { filteredCities.value = [...hotCities]; return }
  filteredCities.value = hotCities.filter(c => c.includes(q))
}

function selectCity(city) {
  currentCity = city
  cityReady.value = true
  showCityPicker.value = false
  citySearch.value = ''
  // 用 Geocoder 定位到该城市并移动地图
  if (window.AMap && map) {
    const geocoder = new window.AMap.Geocoder()
    geocoder.getLocation(city, (status, result) => {
      if (status === 'complete' && result.geocodes?.length) {
        const loc = result.geocodes[0].location
        map.setCenter([loc.lng, loc.lat])
        map.setZoom(12)
      }
    })
  }
}
let map = null
let markers = []
let routeLine = null
let placeSearch = null
let currentCity = '全国'

// Route
const showRoute = ref(false)
const routeStart = ref('')
const routeEnd = ref('')
const routeMode = ref('driving')
const routeResult = ref(null)
const startSuggestions = ref([])
const endSuggestions = ref([])
let startLocation = null
let endLocation = null
let autoComplete = null
let suggestTimer = null
const routeModes = [
  { id: 'driving', label: '驾车', icon: '<svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.5"><rect x="1" y="3" width="15" height="13" rx="2"/><circle cx="6" cy="18" r="2"/><circle cx="18" cy="18" r="2"/><path d="M16 3h3l3 5v7h-2"/></svg>' },
  { id: 'transit', label: '公交', icon: '<svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.5"><rect x="3" y="3" width="18" height="15" rx="2"/><circle cx="7.5" cy="20" r="1.5"/><circle cx="16.5" cy="20" r="1.5"/><path d="M3 10h18M7 14h2m6 0h2"/></svg>' },
  { id: 'walking', label: '步行', icon: '<svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.5"><circle cx="12" cy="5" r="2"/><path d="m10 22 2-7 3 3v6m-5-9-3-3"/></svg>' },
]

// Nearby POI
const poiTypes = [
  { type: '餐饮', name: '餐厅', icon: '<svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.5"><path d="M3 2v7c0 1.1.9 2 2 2h4a2 2 0 0 0 2-2V2M7 2v20M21 15V2v0a5 5 0 0 0-5 5v6c0 1.1.9 2 2 2h3Zm0 0v7"/></svg>' },
  { type: '加油站', name: '加油站', icon: '<svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.5"><path d="M3 22V5a2 2 0 0 1 2-2h8a2 2 0 0 1 2 2v17"/><path d="M15 11h2a2 2 0 0 1 2 2v4a1 1 0 0 0 2 0V9l-3-3"/><path d="M3 22h12M7 8h4"/></svg>' },
  { type: '酒店', name: '酒店', icon: '<svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.5"><path d="M18 2H6a2 2 0 0 0-2 2v16a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2V4a2 2 0 0 0-2-2Z"/><path d="M9 22v-4h6v4M8 6h.01M16 6h.01M12 6h.01M12 10h.01M8 10h.01M16 10h.01M12 14h.01M8 14h.01M16 14h.01"/></svg>' },
  { type: '医院', name: '医院', icon: '<svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.5"><path d="M12 6v4m-2-2h4M3 22V8a2 2 0 0 1 2-2h14a2 2 0 0 1 2 2v14"/><path d="M3 22h18"/></svg>' },
]

function clearMarkers() {
  markers.forEach(m => m.setMap(null))
  markers = []
}

function onRouteInput(which) {
  const text = which === 'start' ? routeStart.value : routeEnd.value
  if (!text || text.length < 2) {
    if (which === 'start') startSuggestions.value = []
    else endSuggestions.value = []
    return
  }
  clearTimeout(suggestTimer)
  suggestTimer = setTimeout(() => {
    if (!window.AMap) return
    // 每次都重新创建，确保用最新的 currentCity
    const ac = new window.AMap.AutoComplete({ city: currentCity, citylimit: currentCity !== '全国' })
    ac.search(text, (status, result) => {
      if (status === 'complete' && result.tips) {
        const tips = result.tips.filter(t => t.location)
        // 当前城市的排前面
        tips.sort((a, b) => {
          const aLocal = a.district?.startsWith(currentCity) ? 0 : 1
          const bLocal = b.district?.startsWith(currentCity) ? 0 : 1
          return aLocal - bLocal
        })
        if (which === 'start') startSuggestions.value = tips.slice(0, 6)
        else endSuggestions.value = tips.slice(0, 6)
      } else {
        if (which === 'start') startSuggestions.value = []
        else endSuggestions.value = []
      }
    })
  }, 300)
}

function selectSuggestion(which, tip) {
  const name = tip.name + (tip.address ? ` (${tip.address})` : '')
  if (which === 'start') {
    routeStart.value = tip.name
    startLocation = tip.location
    startSuggestions.value = []
  } else {
    routeEnd.value = tip.name
    endLocation = tip.location
    endSuggestions.value = []
  }
}

// 点击外部关闭下拉
function closeSuggestions(e) {
  if (!e.target.closest('.route-input-wrap')) {
    startSuggestions.value = []
    endSuggestions.value = []
  }
  if (!e.target.closest('.city-tag') && !e.target.closest('.city-picker')) {
    showCityPicker.value = false
  }
}

function addMarker(position, title, info) {
  if (!window.AMap || !map) return
  const marker = new window.AMap.Marker({ position, title })
  marker.on('click', () => {
    const iw = new window.AMap.InfoWindow({
      content: `<div style="padding:6px 10px;font-size:13px;"><b>${title}</b>${info ? '<br/>' + info : ''}</div>`,
      offset: new window.AMap.Pixel(0, -30)
    })
    iw.open(map, position)
  })
  map.add(marker)
  markers.push(marker)
}

function doSearch() {
  const q = searchText.value.trim()
  if (!q || !window.AMap) return
  error.value = ''
  clearMarkers()
  if (routeLine) { map.remove(routeLine); routeLine = null }

  // 每次搜索都用当前城市，确保结果就近
  placeSearch = new window.AMap.PlaceSearch({
    pageSize: 10, pageIndex: 1,
    city: currentCity,
    citylimit: currentCity !== '全国'
  })
  placeSearch.search(q, (status, result) => {
    if (status === 'complete' && result.poiList) {
      const pois = result.poiList.pois
      if (pois.length === 0) { error.value = '未找到结果'; return }
      const bounds = []
      pois.forEach(poi => {
        const pos = poi.location
        if (!pos) return
        addMarker([pos.lng, pos.lat], poi.name, poi.address || '')
        bounds.push([pos.lng, pos.lat])
      })
      if (bounds.length > 0) {
        map.setFitView(markers, false, [60, 60, 60, 60])
      }
    } else {
      error.value = '搜索失败，请检查网络'
    }
  })
}

function locate() {
  if (!window.AMap || !map) return
  cityReady.value = false
  const geo = new window.AMap.Geolocation({ enableHighAccuracy: true, timeout: 10000 })
  geo.getCurrentPosition((status, result) => {
    if (status === 'complete' && result.position) {
      const pos = result.position
      map.setCenter([pos.lng, pos.lat])
      map.setZoom(15)
      clearMarkers()
      addMarker([pos.lng, pos.lat], '我的位置', result.formattedAddress || '')
      // 从 addressComponent 提取城市名
      const ac = result.addressComponent || {}
      let city = ac.city || ac.province || ''
      if (!city) {
        // city 为空时，用 Geocoder 反向地理编码获取城市
        const geocoder = new window.AMap.Geocoder()
        geocoder.getAddress([pos.lng, pos.lat], (gs, gr) => {
          if (gs === 'complete' && gr.regeocode) {
            const rc = gr.regeocode.addressComponent || {}
            currentCity = rc.city || rc.province || '全国'
          } else {
            currentCity = '全国'
          }
          cityReady.value = true
        })
      } else {
        currentCity = city
        cityReady.value = true
      }
    } else {
      // GPS 失败，用 IP 获取城市
      const ipGeo = new window.AMap.CitySearch()
      ipGeo.getLocalCity((s, r) => {
        if (s === 'complete' && r.city) {
          currentCity = r.city || r.province
          cityReady.value = true
          const geocoder = new window.AMap.Geocoder()
          geocoder.getLocation(currentCity, (gs, gr) => {
            if (gs === 'complete' && gr.geocodes?.length) {
              const loc = gr.geocodes[0].location
              map.setCenter([loc.lng, loc.lat])
              map.setZoom(13)
            }
          })
        } else {
          currentCity = '全国'
          cityReady.value = true
        }
      })
    }
  })
}

function planRoute() {
  const start = routeStart.value.trim()
  const end = routeEnd.value.trim()
  if (!end) { error.value = '请输入终点'; return }
  error.value = ''
  routeResult.value = null
  if (routeLine) { map.remove(routeLine); routeLine = null }

  const doPlan = (startPos, endPos) => {
    if (routeMode.value === 'driving') {
      const driving = new window.AMap.Driving({ map, policy: window.AMap.DrivingPolicy.LEAST_TIME })
      driving.search(startPos, endPos, (status, result) => {
        if (status === 'complete' && result.routes?.length) {
          const r = result.routes[0]
          routeResult.value = { distance: (r.distance / 1000).toFixed(1) + ' km', duration: Math.round(r.time / 60) + ' 分钟' }
        } else { error.value = '路线规划失败' }
      })
    } else if (routeMode.value === 'walking') {
      const walking = new window.AMap.Walking({ map })
      walking.search(startPos, endPos, (status, result) => {
        if (status === 'complete' && result.routes?.length) {
          const r = result.routes[0]
          routeResult.value = { distance: (r.distance / 1000).toFixed(1) + ' km', duration: Math.round(r.time / 60) + ' 分钟' }
        } else { error.value = '路线规划失败' }
      })
    } else {
      const transfer = new window.AMap.Transfer({ map, city: currentCity, policy: window.Amap.TransferPolicy.LEAST_TIME })
      transfer.search(startPos, endPos, (status, result) => {
        if (status === 'complete' && result.plans?.length) {
          const r = result.plans[0]
          routeResult.value = { distance: (r.distance / 1000).toFixed(1) + ' km', duration: Math.round(r.time / 60) + ' 分钟' }
        } else { error.value = '公交路线规划失败' }
      })
    }
  }

  // 优先用自动补全选中的精确坐标，否则用地理编码
  const doWithLocations = () => {
    const startPos = startLocation || null
    const endPos = endLocation || null

    if (startPos && endPos) {
      doPlan(startPos, endPos)
    } else if (endPos && !start) {
      // 无起点，用地图中心
      const center = map.getCenter()
      doPlan([center.lng, center.lat], endPos)
    } else {
      // 需要地理编码
      const geocoder = new window.AMap.Geocoder({ city: currentCity })
      if (!startPos && start) {
        geocoder.getLocation(start, (s1, r1) => {
          const sp = (s1 === 'complete' && r1.geocodes?.length) ? r1.geocodes[0].location : null
          if (!endPos) {
            geocoder.getLocation(end, (s2, r2) => {
              const ep = (s2 === 'complete' && r2.geocodes?.length) ? r2.geocodes[0].location : null
              if (!ep) { error.value = '无法定位终点'; return }
              doPlan(sp || map.getCenter(), ep)
            })
          } else {
            doPlan(sp || map.getCenter(), endPos)
          }
        })
      } else if (!endPos) {
        geocoder.getLocation(end, (s2, r2) => {
          const ep = (s2 === 'complete' && r2.geocodes?.length) ? r2.geocodes[0].location : null
          if (!ep) { error.value = '无法定位终点'; return }
          const center = map.getCenter()
          doPlan([center.lng, center.lat], ep)
        })
      }
    }
  }

  doWithLocations()
  // 用完清空，下次重新选
  startLocation = null
  endLocation = null
}

function searchNearby(type, name) {
  if (!window.AMap || !map) return
  error.value = ''
  clearMarkers()
  if (routeLine) { map.remove(routeLine); routeLine = null }

  const center = map.getCenter()
  const ps = new window.AMap.PlaceSearch({ pageSize: 10, pageIndex: 1, type, extensions: 'all' })
  ps.searchNearBy('', [center.lng, center.lat], 2000, (status, result) => {
    if (status === 'complete' && result.poiList) {
      const pois = result.poiList.pois
      if (pois.length === 0) { error.value = `附近没有找到${name}`; return }
      pois.forEach(poi => {
        const pos = poi.location
        if (!pos) return
        const dist = poi.distance ? `(${poi.distance}m)` : ''
        addMarker([pos.lng, pos.lat], poi.name, `${poi.address || ''} ${dist}`)
      })
      map.setFitView(markers, false, [60, 60, 60, 60])
    } else {
      error.value = '周边搜索失败'
    }
  })
}

onMounted(() => {
  nextTick(() => {
    if (!window.AMap || !mapRef.value) {
      error.value = '高德地图 API 未加载，请检查 index.html 中的 API Key'
      return
    }
    map = new window.AMap.Map(mapRef.value, {
      zoom: 12,
      viewMode: '2D',
      resizeEnable: true,
    })
    // Auto locate on load
    locate()
    // Close suggestions on outside click
    document.addEventListener('click', closeSuggestions)
  })
})

onBeforeUnmount(() => {
  document.removeEventListener('click', closeSuggestions)
  if (map) { map.destroy(); map = null }
})
</script>

<style scoped>
.map-page { position: relative; flex: 1; display: flex; flex-direction: column; overflow: hidden; }
.map-container { flex: 1; width: 100%; }

/* Top Bar */
.top-bar {
  position: absolute; top: 12px; left: 50%; transform: translateX(-50%);
  z-index: 100; width: min(520px, calc(100% - 24px));
}
.search-wrap {
  display: flex; align-items: center; gap: 8px;
  padding: 6px 8px 6px 14px;
  background: var(--bg-card); border: 1px solid var(--border-color);
  border-radius: 12px; box-shadow: var(--shadow-lg);
  backdrop-filter: var(--backdrop-blur);
}
.search-icon { color: var(--text-tertiary); flex-shrink: 0; }
.search-wrap input {
  flex: 1; border: none; outline: none; background: transparent;
  color: var(--text-primary); font-size: 14px; font-family: var(--font-sans);
  padding: 8px 0;
}
.search-wrap input::placeholder { color: var(--text-tertiary); }
.btn-search {
  padding: 8px 16px; border: none; border-radius: 8px;
  background: var(--accent); color: #fff; font-size: 13px;
  font-weight: 600; cursor: pointer; font-family: var(--font-sans);
  transition: background var(--transition);
}
.btn-search:hover { background: var(--accent-hover); }
.btn-locate {
  width: 36px; height: 36px; border: none; border-radius: 8px;
  background: var(--bg-secondary); color: var(--text-secondary);
  display: flex; align-items: center; justify-content: center;
  cursor: pointer; transition: all var(--transition);
}
.btn-locate:hover { color: var(--accent); background: var(--accent-soft); }
.city-tag {
  display: inline-flex; align-items: center; gap: 4px;
  margin-top: 6px; padding: 4px 10px; border-radius: 6px;
  background: var(--accent-soft); color: var(--accent);
  font-size: 11px; font-weight: 600;
}
.city-tag { cursor: pointer; }
.city-tag.locating { opacity: 0.6; }
.city-picker {
  position: absolute; top: 100%; left: 0; margin-top: 4px; z-index: 200;
  width: 200px; background: var(--bg-card); border: 1px solid var(--border-color);
  border-radius: 10px; box-shadow: var(--shadow-lg); overflow: hidden;
}
.city-search-input {
  width: 100%; padding: 8px 12px; border: none; border-bottom: 1px solid var(--border-color);
  font-size: 12px; background: transparent; color: var(--text-primary);
  outline: none; font-family: var(--font-sans);
}
.city-search-input::placeholder { color: var(--text-tertiary); }
.city-list { max-height: 200px; overflow-y: auto; }
.city-item {
  padding: 7px 12px; font-size: 13px; color: var(--text-primary);
  cursor: pointer; transition: background var(--transition);
}
.city-item:hover { background: var(--accent-soft); color: var(--accent); }

/* Route Panel */
.route-panel {
  position: absolute; top: 70px; left: 12px; z-index: 100;
  width: 300px;
}
.panel-toggle {
  display: flex; align-items: center; gap: 6px;
  padding: 8px 14px; border: none; border-radius: 10px;
  background: var(--bg-card); color: var(--text-primary);
  font-size: 13px; font-weight: 600; cursor: pointer;
  box-shadow: var(--shadow-md); font-family: var(--font-sans);
  transition: all var(--transition);
}
.panel-toggle:hover { background: var(--bg-secondary); }
.panel-body {
  margin-top: 6px; padding: 14px; border-radius: 12px;
  background: var(--bg-card); border: 1px solid var(--border-color);
  box-shadow: var(--shadow-lg);
}
.route-inputs { display: flex; flex-direction: column; gap: 8px; margin-bottom: 12px; }
.route-input-wrap { position: relative; }
.route-input-row { display: flex; align-items: center; gap: 8px; }
.route-dot { width: 10px; height: 10px; border-radius: 50%; flex-shrink: 0; }
.route-dot.start { background: var(--success); }
.route-dot.end { background: var(--danger); }
.route-input-row input {
  flex: 1; padding: 8px 10px; border: 1px solid var(--border-color);
  border-radius: 8px; font-size: 13px; background: var(--bg-secondary);
  color: var(--text-primary); outline: none; font-family: var(--font-sans);
}
.route-input-row input:focus { border-color: var(--accent); }
.suggest-list {
  position: absolute; top: 100%; left: 18px; right: 0; z-index: 200;
  background: var(--bg-card); border: 1px solid var(--border-color);
  border-radius: 8px; box-shadow: var(--shadow-lg);
  max-height: 180px; overflow-y: auto; margin-top: 2px;
}
.suggest-item {
  display: flex; flex-direction: column; gap: 2px;
  padding: 8px 12px; cursor: pointer; transition: background var(--transition);
}
.suggest-item:hover { background: var(--accent-soft); }
.suggest-name { font-size: 13px; font-weight: 500; color: var(--text-primary); }
.suggest-addr { font-size: 11px; color: var(--text-tertiary); white-space: nowrap; overflow: hidden; text-overflow: ellipsis; }
.route-input-row input:focus { border-color: var(--accent); }
.route-modes { display: flex; gap: 4px; margin-bottom: 12px; }
.mode-btn {
  flex: 1; display: flex; align-items: center; justify-content: center; gap: 4px;
  padding: 7px; border: 1px solid var(--border-color); border-radius: 8px;
  background: var(--bg-secondary); color: var(--text-secondary);
  font-size: 12px; cursor: pointer; font-family: var(--font-sans);
  transition: all var(--transition);
}
.mode-btn:hover { border-color: var(--accent); color: var(--accent); }
.mode-btn.active { background: var(--accent-soft); border-color: var(--accent); color: var(--accent); font-weight: 600; }
.btn-plan {
  width: 100%; padding: 9px; border: none; border-radius: 8px;
  background: var(--accent); color: #fff; font-size: 13px;
  font-weight: 600; cursor: pointer; font-family: var(--font-sans);
  transition: background var(--transition);
}
.btn-plan:hover { background: var(--accent-hover); }
.route-result { margin-top: 10px; padding: 10px; border-radius: 8px; background: var(--bg-secondary); }
.route-info { display: flex; gap: 16px; font-size: 14px; }
.route-dist { font-weight: 700; color: var(--accent); }
.route-time { color: var(--text-secondary); }

/* Nearby Bar */
.nearby-bar {
  position: absolute; bottom: 16px; left: 50%; transform: translateX(-50%);
  z-index: 100; display: flex; align-items: center; gap: 6px;
  padding: 6px 12px; border-radius: 12px;
  background: var(--bg-card); border: 1px solid var(--border-color);
  box-shadow: var(--shadow-lg); backdrop-filter: var(--backdrop-blur);
}
.nearby-label { font-size: 12px; color: var(--text-tertiary); margin-right: 2px; }
.nearby-btn {
  display: flex; align-items: center; gap: 4px;
  padding: 6px 12px; border: 1px solid var(--border-color); border-radius: 8px;
  background: var(--bg-secondary); color: var(--text-secondary);
  font-size: 12px; cursor: pointer; font-family: var(--font-sans);
  transition: all var(--transition);
}
.nearby-btn:hover { border-color: var(--accent); color: var(--accent); background: var(--accent-soft); }

/* Error */
.map-error {
  position: absolute; top: 60px; left: 50%; transform: translateX(-50%);
  z-index: 200; padding: 8px 16px; border-radius: 8px;
  background: var(--danger-soft); color: var(--danger); font-size: 13px;
  box-shadow: var(--shadow-md);
}

@media (max-width: 700px) {
  .top-bar { top: 8px; width: calc(100% - 16px); }
  .search-wrap { gap: 6px; padding: 5px 6px 5px 10px; }
  .search-wrap input { min-width: 0; font-size: 14px; }
  .btn-search { padding: 8px 12px; min-height: 36px; }
  .btn-locate { width: 38px; height: 38px; flex-shrink: 0; }
  .city-picker { width: min(220px, calc(100vw - 32px)); }
  .city-item { padding: 10px 12px; }

  .route-panel { top: 96px; left: 8px; right: 8px; width: auto; }
  .panel-body { max-height: 56vh; overflow-y: auto; }
  .suggest-list { max-height: 36vh; left: 18px; right: 0; }
  .route-modes { gap: 6px; }
  .mode-btn { min-height: 38px; }
  .btn-plan { min-height: 42px; }

  .nearby-bar {
    bottom: 10px; max-width: calc(100% - 16px);
    padding: 6px 10px; overflow-x: auto;
    justify-content: flex-start; scrollbar-width: none;
    -webkit-overflow-scrolling: touch;
  }
  .nearby-bar::-webkit-scrollbar { display: none; }
  .nearby-label { flex-shrink: 0; }
  .nearby-btn { flex-shrink: 0; padding: 8px 12px; }

  .map-error { top: 108px; width: calc(100% - 24px); text-align: center; }
}
</style>
