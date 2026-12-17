import http, { getToken } from './http.js'

export function streamChat(sessionId, message, callbacks) {
  const t = getToken()
  const tokenQS = t ? `&token=${encodeURIComponent(t)}` : ''
  const url = `/api/chat/stream?sessionId=${encodeURIComponent(sessionId)}&message=${encodeURIComponent(message)}${tokenQS}`
  const source = new EventSource(url)

  source.addEventListener('message', (e) => {
    try {
      const data = JSON.parse(e.data)
      if (data && data.content) {
        callbacks.onDelta(data.content)
      }
    } catch (err) {
      console.warn('SSE message parse error:', err)
    }
  })

  source.addEventListener('tool_call', (e) => {
    try {
      const data = JSON.parse(e.data)
      callbacks.onToolCall({ name: data.name, params: data.params })
    } catch (err) {
      console.warn('SSE tool_call parse error:', err)
    }
  })

  source.addEventListener('tool_result', (e) => {
    try {
      const data = JSON.parse(e.data)
      callbacks.onToolResult({ name: data.name, success: data.success, displayText: data.displayText })
    } catch (err) {
      console.warn('SSE tool_result parse error:', err)
    }
  })

  source.addEventListener('error', (e) => {
    let message = '连接异常'
    try {
      if (e.data) {
        const data = JSON.parse(e.data)
        message = data.message || message
      }
    } catch (err) {}
    callbacks.onError(message)
    source.close()
  })

  source.addEventListener('done', () => {
    callbacks.onDone()
    source.close()
  })

  return () => source.close()
}

export async function fetchSessions() {
  const { data } = await http.get('/api/sessions')
  return data
}

export async function fetchTools() {
  const { data } = await http.get('/api/tools')
  return data
}

export async function fetchHistory(sessionId) {
  const { data } = await http.get(`/api/chat/${encodeURIComponent(sessionId)}/history`)
  return data
}

export async function deleteSession(sessionId) {
  await http.delete(`/api/chat/${encodeURIComponent(sessionId)}`)
}

export async function renameSession(sessionId, title) {
  await http.put(`/api/chat/${encodeURIComponent(sessionId)}/rename`, { title })
}
