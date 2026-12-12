import { createContext, useContext, useEffect, useRef, useState, type ReactNode } from 'react'
import { api, ApiError, BanError, onSessionBanned, type BanDto, type Account, type ProfileInput } from './api'

const storageKey = 'mycollection.session'
function storedToken() { try { return sessionStorage.getItem(storageKey) } catch { return null } }
function persist(token: string | null) { try { token ? sessionStorage.setItem(storageKey, token) : sessionStorage.removeItem(storageKey) } catch { /* An in-memory session still works. */ } }
export function tokenExpiresAt(token: string): number | null {
  try { const payload = JSON.parse(atob(token.split('.')[1].replace(/-/g, '+').replace(/_/g, '/'))); return typeof payload.exp === 'number' ? payload.exp * 1000 : null } catch { return null }
}
type Auth = { ban:BanDto|null; token: string | null; account: Account | null; loading: boolean; error: string; login: (username: string, password: string) => Promise<void>; logout: () => void; reload: () => void; createProfile: (profile: ProfileInput, edit?: boolean) => Promise<void> }
const Context = createContext<Auth | null>(null)
export function AuthProvider({ children }: { children: ReactNode }) {
  const [ban,setBan]=useState<BanDto|null>(null)
  const [token, setToken] = useState(storedToken)
  const [account, setAccount] = useState<Account | null>(null)
  const [loading, setLoading] = useState(!!token)
  const [error, setError] = useState('')
  const [attempt, setAttempt] = useState(0)
  const generation = useRef(0)
  const activeToken = useRef(token)
  function logout() { activeToken.current = null; setBan(null); generation.current++; persist(null); setToken(null); setAccount(null); setLoading(false); setError('') }
  function endBannedSession(value: BanDto) { logout(); setBan(value) }
  useEffect(() => onSessionBanned((requestToken, value) => {
    if (requestToken === activeToken.current) endBannedSession(value)
  }), [])
  useEffect(() => {
    if (!token) return
    const controller = new AbortController()
    setLoading(true); setError('')
    const current = generation.current
    api.me(token, controller.signal).then(value => {
      if (!controller.signal.aborted && current === generation.current) setAccount(value)
    }).catch(err => {
      if (controller.signal.aborted || current !== generation.current) return
      if(err instanceof BanError) endBannedSession(err.ban)
      else if (err instanceof ApiError && err.status === 401) { logout(); setError(err.message) }
      else setError(err.message)
    }).finally(() => { if (!controller.signal.aborted && current === generation.current) setLoading(false) })
    return () => controller.abort()
  }, [token, attempt])
  useEffect(() => {
    if (!token) return
    const expiry = tokenExpiresAt(token)
    if (!expiry) return
    const expire = () => { logout(); setError('Сессия завершилась. Войдите снова.') }
    const timer = window.setTimeout(expire, Math.max(0, Math.min(expiry - Date.now(), 2147483647)))
    return () => clearTimeout(timer)
  }, [token])
  useEffect(() => {
    if (!token) return
    const controller = new AbortController()
    let checking = false
    const check = async () => {
      if (document.hidden || checking || activeToken.current !== token) return
      checking = true
      try { await api.me(token, controller.signal) }
      catch (err) {
        if (controller.signal.aborted || activeToken.current !== token) return
        if (err instanceof BanError) endBannedSession(err.ban)
        else if (err instanceof ApiError && err.status === 401) logout()
      } finally { checking = false }
    }
    const timer = window.setInterval(check, 15000)
    window.addEventListener('focus', check)
    document.addEventListener('visibilitychange', check)
    return () => {
      controller.abort()
      clearInterval(timer)
      window.removeEventListener('focus', check)
      document.removeEventListener('visibilitychange', check)
    }
  }, [token])
  async function login(username: string, password: string) {
    const current = ++generation.current
    let result;try{result=await api.login(username,password)}catch(err){if(err instanceof BanError){if(current===generation.current){endBannedSession(err.ban)}return}throw err}
    if (!result?.token) throw new Error('Сервер не вернул токен входа.')
    if (current !== generation.current) return
    activeToken.current = result.token; setBan(null); persist(result.token); setAccount(null); setLoading(true); setError(''); setToken(result.token)
  }
  async function createProfile(input: ProfileInput, edit = false) {
    if (!token || !account) throw new Error('Войдите в аккаунт, чтобы создать профиль.')
    const current = generation.current
    try {
      const profile = await (edit ? api.updateProfile(token, input) : api.createProfile(token, input))
      if (current === generation.current) setAccount(value => value ? { ...value, user: { ...value.user, id: profile.ownerId }, profile } : value)
    } catch (err) { if (err instanceof ApiError && err.status === 401) logout(); throw err }
  }
  return <Context.Provider value={{ ban, token, account, loading, error, login, logout, reload: () => setAttempt(x => x + 1), createProfile }}>{children}</Context.Provider>
}
export function useAuth() { const value = useContext(Context); if (!value) throw new Error('AuthProvider is required'); return value }
