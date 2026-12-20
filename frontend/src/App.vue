<template>
  <LoginView v-if="!user" @logged-in="onLoggedIn" />
  <div v-else class="app-container">
    <div class="bg-animated"></div>
    <NavRail v-model="view" :user="user" @logout="onLogout" />
    <main class="main-area">
      <HomePage      v-if="view === 'home'"      @navigate="view = $event" @send-quick="onSendQuick" />
      <ChatPage      v-if="view === 'chat'"      ref="chatPageRef" />
      <KnowledgeBase v-if="view === 'kb'" />
      <SearchPage    v-if="view === 'search'" />
      <CalculatorPage v-if="view === 'calculator'" />
      <WeatherPage   v-if="view === 'weather'" />
      <MapPage       v-if="view === 'map'" />
      <DailyDigest   v-if="view === 'digest'"   @go-subscribe="view = 'subscribe'" />
      <SubscribeManage v-if="view === 'subscribe'" />
    </main>
  </div>
</template>

<script setup>
import { ref, onMounted, onBeforeUnmount, nextTick } from 'vue'
import NavRail from './components/NavRail.vue'
import HomePage from './components/HomePage.vue'
import ChatPage from './components/ChatPage.vue'
import KnowledgeBase from './components/KnowledgeBase.vue'
import SearchPage from './components/SearchPage.vue'
import CalculatorPage from './components/CalculatorPage.vue'
import WeatherPage from './components/WeatherPage.vue'
import MapPage from './components/MapPage.vue'
import DailyDigest from './components/DailyDigest.vue'
import SubscribeManage from './components/SubscribeManage.vue'
import LoginView from './components/LoginView.vue'
import { getStoredUser, getToken, logout } from './services/auth.js'
import { useChatStore } from './stores/chatStore.js'

const view = ref('home')
const user = ref(getToken() ? getStoredUser() : null)
const chatPageRef = ref(null)
const store = useChatStore()

function onLoggedIn() {
  window.location.reload()
}

function onLogout() {
  logout()
  user.value = null
  localStorage.removeItem('ai-assistant-sessions')
  window.location.reload()
}

function handleAuthLogout() {
  user.value = null
  localStorage.removeItem('ai-assistant-sessions')
}

async function onSendQuick(msg) {
  if (!msg) { view.value = 'chat'; return }
  view.value = 'chat'
  await nextTick()
  // 把快速提问塞入 chat store 然后触发发送
  store.pendingMessage = msg
}

onMounted(() => window.addEventListener('auth:logout', handleAuthLogout))
onBeforeUnmount(() => window.removeEventListener('auth:logout', handleAuthLogout))
</script>

<style scoped>
.app-container {
  display: flex; height: 100%; position: relative; overflow: hidden;
}
.main-area {
  flex: 1; display: flex; min-width: 0; position: relative; z-index: 12;
  overflow: hidden;
}
</style>
