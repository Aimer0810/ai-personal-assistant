import http, { setAuth, clearAuth, getStoredUser, getToken } from './http.js'

export async function login(username, password) {
  const { data } = await http.post('/api/auth/login', { username, password })
  setAuth(data.token, data.user)
  return data.user
}

export async function register(username, password, nickname) {
  const { data } = await http.post('/api/auth/register', { username, password, nickname })
  setAuth(data.token, data.user)
  return data.user
}

export function logout() {
  clearAuth()
}

export { getStoredUser, getToken }
