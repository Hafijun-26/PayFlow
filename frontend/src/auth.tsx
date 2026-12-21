import { createContext, useContext, useEffect, useMemo, useState, type ReactNode } from 'react'
import { useNavigate } from 'react-router-dom'
import { api, type AuthResponse, type Role, type UserSummary } from './api'

type AuthContextValue = { user: UserSummary | null; token: string | null; isAuthenticated: boolean; login: (email: string, password: string) => Promise<void>; register: (fullName: string, email: string, password: string) => Promise<void>; logout: () => void; hasRole: (...roles: Role[]) => boolean }
const AuthContext = createContext<AuthContextValue | null>(null)
const TOKEN_KEY = 'payflow.session.token'
const USER_KEY = 'payflow.session.user'

function storedUser(): UserSummary | null {
  try { const value = sessionStorage.getItem(USER_KEY); return value ? JSON.parse(value) as UserSummary : null } catch { return null }
}

export function AuthProvider({ children }: { children: ReactNode }) {
  const [token, setToken] = useState(() => sessionStorage.getItem(TOKEN_KEY))
  const [user, setUser] = useState<UserSummary | null>(storedUser)
  const [expiresAt, setExpiresAt] = useState(() => Number(sessionStorage.getItem('payflow.session.expires') || 0))

  const clear = () => {
    sessionStorage.removeItem(TOKEN_KEY); sessionStorage.removeItem(USER_KEY); sessionStorage.removeItem('payflow.session.expires')
    setToken(null); setUser(null); setExpiresAt(0)
  }
  useEffect(() => {
    const unauthorized = () => clear()
    window.addEventListener('payflow:unauthorized', unauthorized)
    return () => window.removeEventListener('payflow:unauthorized', unauthorized)
  }, [])
  useEffect(() => {
    if (!token || !expiresAt) return
    const remaining = expiresAt - Date.now()
    if (remaining <= 0) { clear(); return }
    const timer = window.setTimeout(clear, remaining)
    return () => window.clearTimeout(timer)
  }, [token, expiresAt])

  const save = (result: AuthResponse) => {
    const expiry = Date.now() + result.expiresInSeconds * 1000
    sessionStorage.setItem(TOKEN_KEY, result.accessToken); sessionStorage.setItem(USER_KEY, JSON.stringify(result.user)); sessionStorage.setItem('payflow.session.expires', String(expiry))
    setToken(result.accessToken); setUser(result.user); setExpiresAt(expiry)
  }
  const value = useMemo<AuthContextValue>(() => ({
    user, token, isAuthenticated: Boolean(token && user),
    login: async (email, password) => save(await api<AuthResponse>('/api/auth/login', jsonRequest(email, password))),
    register: async (fullName, email, password) => { await api('/api/auth/register', { method: 'POST', body: JSON.stringify({ fullName, email, password }) }) },
    logout: clear,
    hasRole: (...roles) => Boolean(user?.roles.some(role => roles.includes(role))),
  }), [user, token])
  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>
}

function jsonRequest(email: string, password: string): RequestInit { return { method: 'POST', body: JSON.stringify({ email, password }) } }

export function useAuth() {
  const value = useContext(AuthContext)
  if (!value) throw new Error('useAuth must be used inside AuthProvider')
  return value
}

export function RequireAuth({ children, roles }: { children: ReactNode; roles?: Role[] }) {
  const { isAuthenticated, hasRole } = useAuth()
  const navigate = useNavigate()
  useEffect(() => { if (!isAuthenticated) navigate('/login', { replace: true }) }, [isAuthenticated, navigate])
  if (!isAuthenticated) return null
  if (roles && !hasRole(...roles)) return <div className="access-denied"><h1>Access restricted</h1><p>Your account does not have permission to view this page.</p><a className="button button-primary" href="/">Return to your dashboard</a></div>
  return children
}
