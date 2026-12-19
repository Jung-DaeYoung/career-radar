import { createContext, useCallback, useContext, useEffect, useState } from 'react'
import { api, tokenStore } from '../api/client'

const AuthContext = createContext(null)

export function AuthProvider({ children }) {
  const [user, setUser] = useState(null)
  const [loading, setLoading] = useState(Boolean(tokenStore.get()))

  useEffect(() => {
    if (!tokenStore.get()) return
    api.get('/auth/me')
      .then(setUser)
      .catch((err) => { if (err.response?.status === 404) tokenStore.clear() }) // account gone; keep token on network/5xx errors
      .finally(() => setLoading(false))
  }, [])

  useEffect(() => {
    const onExpired = () => setUser(null)
    window.addEventListener('auth:expired', onExpired)
    return () => window.removeEventListener('auth:expired', onExpired)
  }, [])

  const login = useCallback(async (email, password) => {
    const { accessToken } = await api.post('/auth/login', { email, password })
    tokenStore.set(accessToken)
    setUser(await api.get('/auth/me'))
  }, [])

  const refreshUser = useCallback(() => api.get('/auth/me').then(setUser), [])

  const logout = useCallback(() => {
    tokenStore.clear()
    setUser(null)
  }, [])

  return <AuthContext value={{ user, loading, login, logout, refreshUser }}>{children}</AuthContext>
}

export const useAuth = () => useContext(AuthContext)
