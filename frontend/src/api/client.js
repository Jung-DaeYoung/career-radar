import axios from 'axios'

const TOKEN_KEY = 'accessToken'

export const tokenStore = {
  get: () => localStorage.getItem(TOKEN_KEY),
  set: (t) => localStorage.setItem(TOKEN_KEY, t),
  clear: () => localStorage.removeItem(TOKEN_KEY),
}

export const api = axios.create({ baseURL: '/api' })

api.interceptors.request.use((config) => {
  const token = tokenStore.get()
  if (token) config.headers.Authorization = `Bearer ${token}`
  return config
})

api.interceptors.response.use(
  (res) => res.data.data,
  (err) => {
    // only a rejected token means the session is over; other 401s (wrong password) are form errors
    if (err.response?.data?.error?.code === 'UNAUTHORIZED' && tokenStore.get()) {
      tokenStore.clear()
      window.dispatchEvent(new Event('auth:expired'))
    }
    return Promise.reject(err)
  },
)

/** Server error envelope → { message, fields } for forms. */
export function errorOf(err) {
  const e = err.response?.data?.error
  if (!e) return { message: '서버에 연결할 수 없습니다. 잠시 후 다시 시도해 주세요.', fields: {} }
  return { message: e.message, fields: e.details ?? {} }
}
