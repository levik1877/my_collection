import { act, fireEvent, render, screen, waitFor } from '@testing-library/react'
import { afterEach, describe, expect, it, vi } from 'vitest'
import { AuthProvider, useAuth } from '../auth'
import { request } from '../api'

const token = 'session-token'
const ban = { id: 8, user: { id: 7 }, message: 'Blocked', time: null, moderator: null, bannedAt: '2026-12-12T00:00:00Z', isDeleted: false, status: 'BANNED' }
const account = { user: { id: 7, username: 'test', email: '', createdAt: null }, profile: null }
const json = (body: unknown, status = 200) => new Response(JSON.stringify(body), { status })
function Probe() {
  const auth = useAuth()
  return <><span data-testid="token">{auth.token || 'none'}</span><span data-testid="account">{auth.account?.user.username || 'none'}</span><span data-testid="ban">{auth.ban?.message || 'none'}</span><button onClick={() => void request('/posts/1/vote', { token: auth.token!, method: 'PUT', body: { value: 1 } }).catch(() => {})}>Request</button></>
}
function mount() { sessionStorage.setItem('mycollection.session', token); render(<AuthProvider><Probe/></AuthProvider>) }
afterEach(() => vi.useRealTimers())

describe('banned sessions', () => {
  it('clears the token, persisted session and account after any banned API response', async () => {
    vi.stubGlobal('fetch', vi.fn(async (url: string) => url.endsWith('/user/me') ? json(account) : json(ban, 403)))
    mount()
    await waitFor(() => expect(screen.getByTestId('account').textContent).toBe('test'))
    fireEvent.click(screen.getByText('Request'))
    await waitFor(() => expect(screen.getByTestId('token').textContent).toBe('none'))
    expect(screen.getByTestId('account').textContent).toBe('none')
    expect(screen.getByTestId('ban').textContent).toBe('Blocked')
    expect(sessionStorage.getItem('mycollection.session')).toBeNull()
  })
  it('does not log out for ordinary permission failures or a stale token response', async () => {
    vi.stubGlobal('fetch', vi.fn(async (url: string) => url.endsWith('/user/me') ? json(account) : json({ message: 'Forbidden' }, 403)))
    mount()
    await waitFor(() => expect(screen.getByTestId('account').textContent).toBe('test'))
    fireEvent.click(screen.getByText('Request'))
    await act(async () => { await Promise.resolve() })
    expect(screen.getByTestId('token').textContent).toBe(token)
    vi.stubGlobal('fetch', vi.fn(async () => json(ban, 403)))
    await act(async () => { await request('/anything', { token: 'old-token' }).catch(() => {}) })
    expect(screen.getByTestId('token').textContent).toBe(token)
  })
  it('detects a ban while idle on the next heartbeat', async () => {
    vi.useFakeTimers()
    let blocked = false
    vi.stubGlobal('fetch', vi.fn(async () => blocked ? json(ban, 403) : json(account)))
    await act(async () => { mount() })
    expect(screen.getByTestId('account').textContent).toBe('test')
    blocked = true
    await act(async () => { await vi.advanceTimersByTimeAsync(15000) })
    expect(screen.getByTestId('token').textContent).toBe('none')
    expect(sessionStorage.getItem('mycollection.session')).toBeNull()
  })
  it('does not restore account data from a pending request after a ban', async () => {
    let resolveMe!: (response: Response) => void
    vi.stubGlobal('fetch', vi.fn((url: string) => url.endsWith('/user/me') ? new Promise<Response>(resolve => { resolveMe = resolve }) : Promise.resolve(json(ban, 403))))
    mount()
    await act(async () => { await request('/posts/1', { token }).catch(() => {}) })
    await act(async () => { resolveMe(json(account)) })
    expect(screen.getByTestId('token').textContent).toBe('none')
    expect(screen.getByTestId('account').textContent).toBe('none')
  })
})
