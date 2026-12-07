import { render, screen, waitFor } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { MemoryRouter } from 'react-router-dom'
import { beforeEach, describe, expect, it, vi } from 'vitest'
import App from '../App'
import { AuthProvider } from '../auth'

const user = { id: 7, username: 'collector', email: 'collector@example.test' }
const token = `test.${btoa(JSON.stringify({ exp: Math.floor(Date.now() / 1000) + 3600 }))}.test`
const json = (data: unknown, status = 200) => new Response(JSON.stringify(data), { status })
const avatar = () => new File(['avatar'], 'avatar.png', { type: 'image/png' })
const cover = () => new File(['cover'], 'cover.jpg', { type: 'image/jpeg' })
function start(fetchMock: ReturnType<typeof vi.fn>) {
  sessionStorage.setItem('mycollection.session', token)
  vi.stubGlobal('fetch', fetchMock)
  return render(<MemoryRouter initialEntries={['/register/profile']}><AuthProvider><App/></AuthProvider></MemoryRouter>)
}
function backend() {
  let saved: unknown = null
  return vi.fn(async (url: string, options?: RequestInit) => {
    if (url === '/api/user/me') return json({ user, profile: saved })
    if (url === '/api/auth') return json({ token })
    if (url === '/api/locations' && options?.method === 'POST') return json({ id: 21, country: 'Россия', city: 'Москва' })
    if (url === '/api/locations') return json([{ id: 21, country: 'Россия', city: 'Москва' }, { id: 22, country: 'Франция', city: 'Париж' }])
    if (url === '/api/media') {
      const isAvatar = ((options?.body as FormData).get('file') as File).name === 'avatar.png'
      return json({ id: isAvatar ? 11 : 12, filename: isAvatar ? 'stored-avatar.png' : 'stored-cover.jpg', url: 'http://localhost:8080/api/media/example' }, 201)
    }
    if (url === '/api/registration/profile') {
      const input = JSON.parse(String(options?.body))
      saved = { id: 3, ownerId: 7, reputation: 0, ...input, avatarFilename: input.avatarFileId ? 'stored-avatar.png' : null, coverFilename: input.coverFileId ? 'stored-cover.jpg' : null, country: input.locationId ? 'Россия' : null, city: input.locationId ? 'Москва' : null }; return json(saved, 201)
    }
    throw Error(`Unexpected request: ${url}`)
  })
}
beforeEach(() => {
  vi.spyOn(URL, 'createObjectURL').mockReturnValue('blob:preview')
  vi.spyOn(URL, 'revokeObjectURL').mockImplementation(() => {})
})

describe('profile setup', () => {
  it('clears the city when the country changes and permits no location when the directory is empty', async () => {
    const fetchMock = backend(); const view = start(fetchMock); const actor = userEvent.setup()
    await screen.findByLabelText('Публичное имя'); await actor.type(screen.getByLabelText('Публичное имя'),'collector')
    await actor.selectOptions(screen.getByLabelText(/Страна/), 'Россия')
    await actor.selectOptions(screen.getByLabelText(/Город/), '21')
    await actor.selectOptions(screen.getByLabelText(/Страна/), 'Франция')
    expect((screen.getByLabelText(/Город/) as HTMLSelectElement).value).toBe('')
    view.unmount()
    const empty = vi.fn(async (url: string, options?: RequestInit) => url === '/api/locations' ? json([]) : fetchMock(url, options))
    start(empty)
    await screen.findByLabelText('Публичное имя'); await actor.type(screen.getByLabelText('Публичное имя'),'collector')
    expect(screen.queryByRole('button', { name: 'Указать страну и город вручную' })).toBeNull()
    await actor.click(screen.getByRole('button', { name: 'Завершить регистрацию' }))
    await screen.findByRole('heading', { name: 'Мой профиль' })
    const call = empty.mock.calls.find(value => value[0] === '/api/registration/profile')
    expect(JSON.parse(String(call?.[1]?.body)).locationId).toBeNull()
  })

  it('shows a conflict without uploading the files again', async () => {
    const mock = backend()
    const fetchMock = vi.fn(async (url: string, options?: RequestInit) => url === '/api/registration/profile' ? json({}, 409) : mock(url, options))
    start(fetchMock); const actor = userEvent.setup()
    await screen.findByLabelText('Публичное имя'); await actor.type(screen.getByLabelText('Публичное имя'),'collector')
    await actor.upload(screen.getByLabelText('Аватарка'), avatar())
    await actor.click(screen.getByRole('button', { name: 'Завершить регистрацию' }))
    expect((await screen.findByRole('alert')).textContent).toContain('Профиль уже создан')
    await actor.click(screen.getByRole('button', { name: 'Завершить регистрацию' }))
    expect(fetchMock.mock.calls.filter(call => call[0] === '/api/media')).toHaveLength(1)
  })
  it('uploads both files as multipart, saves all fields and restores images after remount', async () => {
    const fetchMock = backend(); const view = start(fetchMock); const actor = userEvent.setup()
    await screen.findByLabelText('Публичное имя'); await actor.type(screen.getByLabelText('Публичное имя'),'collector')
    await actor.upload(screen.getByLabelText('Аватарка'), avatar())
    await actor.upload(screen.getByLabelText('Обложка'), cover())
    expect(screen.getByAltText('Предпросмотр: аватарка')).toBeTruthy()
    await actor.type(screen.getByLabelText(/О себе/), 'Монеты и книги')
    await actor.selectOptions(screen.getByLabelText(/Страна/), 'Россия')
    await actor.selectOptions(screen.getByLabelText(/Город/), '21')
    await actor.click(screen.getByRole('button', { name: 'Завершить регистрацию' }))
    await screen.findByRole('heading', { name: 'Мой профиль' })
    const uploads = fetchMock.mock.calls.filter(call => call[0] === '/api/media')
    expect(uploads).toHaveLength(2)
    expect(uploads[0][1]?.body).toBeInstanceOf(FormData)
    expect(uploads[0][1]?.headers).toMatchObject({ Authorization: `Bearer ${token}` })
    expect(uploads[0][1]?.headers).not.toHaveProperty('Content-Type')
    const payload = JSON.parse(String(fetchMock.mock.calls.find(call => call[0] === '/api/registration/profile')?.[1]?.body))
    expect(payload).toEqual({ publicName: 'collector', description: 'Монеты и книги', locationId: 21, avatarFileId: 11, coverFileId: 12 })
    expect(screen.getByText('Москва, Россия')).toBeTruthy()
    view.unmount(); start(fetchMock)
    await screen.findByRole('heading', { name: 'Мой профиль' })
    expect(screen.getByAltText('Аватарка collector').getAttribute('src')).toBe('/api/media/stored-avatar.png')
    expect(screen.getByAltText('Обложка профиля').getAttribute('src')).toBe('/api/media/stored-cover.jpg')
  })

  it('keeps fields and files during reauthentication and reuses a successful upload on retry', async () => {
    const mock = backend(); let uploads = 0
    const fetchMock = vi.fn(async (url: string, options?: RequestInit) => {
      if (url === '/api/media' && ++uploads === 2) return json({}, 401)
      return mock(url, options)
    })
    start(fetchMock); const actor = userEvent.setup()
    await screen.findByLabelText('Публичное имя'); await actor.type(screen.getByLabelText('Публичное имя'),'collector')
    await actor.clear(screen.getByLabelText('Публичное имя')); await actor.type(screen.getByLabelText('Публичное имя'), 'Мой музей')
    await actor.upload(screen.getByLabelText('Аватарка'), avatar()); await actor.upload(screen.getByLabelText('Обложка'), cover())
    await actor.click(screen.getByRole('button', { name: 'Завершить регистрацию' }))
    await screen.findByRole('heading', { name: 'Войдите, чтобы продолжить' })
    expect(screen.getByDisplayValue('Мой музей')).toBeTruthy()
    expect(screen.getByAltText('Предпросмотр: обложка')).toBeTruthy()
    await actor.type(screen.getByLabelText('Пароль'), 'password123')
    await actor.click(screen.getByRole('button', { name: 'Войти и продолжить' }))
    await waitFor(() => expect(screen.queryByRole('heading', { name: 'Войдите, чтобы продолжить' })).toBeNull())
    await actor.click(screen.getByRole('button', { name: 'Завершить регистрацию' }))
    await screen.findByRole('heading', { name: 'Мой музей' })
    expect(uploads).toBe(3)
    expect(fetchMock.mock.calls.filter(call => call[0] === '/api/registration')).toHaveLength(0)
  })

  it('validates image type, file size and paired location fields; supports removing a selected image', async () => {
    const fetchMock = backend(); start(fetchMock); const actor = userEvent.setup({ applyAccept: false })
    await screen.findByLabelText('Публичное имя'); await actor.type(screen.getByLabelText('Публичное имя'),'collector')
    await actor.upload(screen.getByLabelText('Аватарка'), new File(['text'], 'bad.txt', { type: 'text/plain' }))
    expect(screen.getByRole('alert').textContent).toContain('JPG или PNG')
    await actor.upload(screen.getByLabelText('Аватарка'), new File([new Uint8Array(10 * 1024 * 1024 + 1)], 'huge.png', { type: 'image/png' }))
    expect(screen.getByRole('alert').textContent).toContain('до 10 МБ')
    await actor.upload(screen.getByLabelText('Аватарка'), avatar())
    await actor.click(screen.getByRole('button', { name: 'Удалить аватарку' }))
    expect(screen.queryByAltText('Предпросмотр: аватарка')).toBeNull()
    await actor.selectOptions(screen.getByLabelText(/Страна/), 'Россия')
    await actor.click(screen.getByRole('button', { name: 'Завершить регистрацию' }))
    await screen.findByRole('heading', { name: 'Мой профиль' })
    expect(JSON.parse(String(fetchMock.mock.calls.find(call=>call[0]==='/api/registration/profile')?.[1]?.body)).locationId).toBeNull()
  })
})
