import { defineStore } from 'pinia'
import { ref } from 'vue'
import { streamChat, deleteSession, renameSession, fetchHistory, fetchSessions } from '../services/api.js'

let nextId = 1
function genId() { return 'msg-' + (nextId++) }

// Load saved sessions from localStorage
function loadSessions() {
  try {
    const saved = localStorage.getItem('ai-assistant-sessions')
    if (!saved) return []
    const parsed = JSON.parse(saved)
    return Array.isArray(parsed) ? parsed : []
  } catch { return [] }
}

function saveSessions(sessions) {
  try {
    localStorage.setItem('ai-assistant-sessions', JSON.stringify(sessions))
  } catch (e) {
    console.warn('Failed to save sessions to localStorage:', e)
  }
}

export const useChatStore = defineStore('chat', () => {
  const sessions = ref(loadSessions())
  const currentSessionId = ref(
    sessions.value.length > 0 ? sessions.value[0].id : generateSessionId()
  )

  // Load sessions from backend and merge with localStorage
  async function loadRemoteSessions() {
    try {
      const remote = await fetchSessions()
      if (remote && remote.length > 0) {
        const localIds = new Set(sessions.value.map(s => s.id))
        for (const s of remote) {
          if (!localIds.has(s.id)) {
            sessions.value.push({ id: s.id, title: s.title, time: Date.now() })
          }
        }
        sessions.value.sort((a, b) => b.id.localeCompare(a.id))
        saveSessions(sessions.value)
      }
    } catch (e) {
      console.warn('Failed to load remote sessions:', e)
    }
  }

  // Init: load from server
  loadRemoteSessions()
  const messages = ref([])
  const isStreaming = ref(false)
  const settings = ref({ model: 'deepseek-v4-flash', temperature: 0.7 })
  const pendingMessage = ref('')
  let stopFn = null

  function generateSessionId() {
    return 'sess-' + Date.now() + '-' + Math.random().toString(36).slice(2, 8)
  }

  function createSession() {
    currentSessionId.value = generateSessionId()
    messages.value = []
    sessions.value.unshift({ id: currentSessionId.value, title: '新对话', time: Date.now() })
    saveSessions(sessions.value)
  }

  async function switchSession(sessionId) {
    currentSessionId.value = sessionId
    messages.value = []
    // 从后端加载历史，失败时优雅降级（不清空界面）
    try {
      const history = await fetchHistory(sessionId)
      if (Array.isArray(history) && history.length > 0) {
        messages.value = history
          .filter(msg => msg && msg.role)
          .map(msg => ({
            id: genId(),
            role: msg.role,
            content: msg.content || '',
            toolCalls: msg.toolCalls || [],
            timestamp: Date.now()
          }))
      }
    } catch (e) {
      console.warn('Failed to load history for session', sessionId, e)
    }
  }

  function sendMessage(text) {
    if (!text.trim() || isStreaming.value) return

    const userMsg = { id: genId(), role: 'user', content: text, toolCalls: [], timestamp: Date.now() }
    messages.value.push(userMsg)

    const assistantMsg = { id: genId(), role: 'assistant', content: '', toolCalls: [], timestamp: Date.now() }
    messages.value.push(assistantMsg)

    isStreaming.value = true

    const sess = sessions.value.find(s => s.id === currentSessionId.value)
    if (sess && sess.title === '新对话') {
      sess.title = text.slice(0, 20) + (text.length > 20 ? '...' : '')
      saveSessions(sessions.value)
    }

    stopFn = streamChat(currentSessionId.value, text, {
      onDelta(content) {
        assistantMsg.content += content
      },
      onToolCall({ name, params }) {
        assistantMsg.toolCalls.push({ name, params, result: '', status: 'pending' })
      },
      onToolResult({ name, success, displayText }) {
        const tc = assistantMsg.toolCalls.find(t => t.name === name && t.status === 'pending')
        if (tc) {
          tc.result = displayText
          tc.status = success ? 'done' : 'error'
        }
      },
      onError(message) {
        assistantMsg.content += '\n\n⚠️ ' + message
        isStreaming.value = false
      },
      onDone() {
        isStreaming.value = false
        stopFn = null
      }
    })
  }

  function clearCurrentHistory() {
    messages.value = []
  }

  function stopStreaming() {
    if (stopFn) {
      stopFn()
      stopFn = null
    }
    isStreaming.value = false
  }

  async function removeSession(sessionId) {
    await deleteSession(sessionId)
    sessions.value = sessions.value.filter(s => s.id !== sessionId)
    saveSessions(sessions.value)
    if (currentSessionId.value === sessionId) {
      if (sessions.value.length > 0) {
        await switchSession(sessions.value[0].id)
      } else {
        createSession()
      }
    }
  }

  async function renameCurrentSession(sessionId, newTitle) {
    await renameSession(sessionId, newTitle)
    const sess = sessions.value.find(s => s.id === sessionId)
    if (sess) {
      sess.title = newTitle
      saveSessions(sessions.value)
    }
  }

  return {
    sessions, currentSessionId, messages, isStreaming, settings, pendingMessage,
    createSession, switchSession, sendMessage, stopStreaming,
    removeSession, renameCurrentSession, clearCurrentHistory
  }
})
