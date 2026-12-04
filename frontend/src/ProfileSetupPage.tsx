import { PhotoGallery } from './PhotoGallery'
import { useEffect, useRef, useState, type FormEvent } from 'react'
import { Link, Navigate, useNavigate } from 'react-router-dom'
import { Camera, ChevronDown, ImagePlus, X } from 'lucide-react'
import { api, ApiError, type LocationOption } from './api'
import { useAuth } from './auth'

export function RegistrationSteps({ step }: { step: 1 | 2 }) {
  return <ol className="registration-steps" aria-label="Шаги регистрации">
    <li aria-current={step === 1 ? 'step' : undefined}>1. Аккаунт</li>
    <li aria-current={step === 2 ? 'step' : undefined}>2. Профиль</li>
  </ol>
}

function ImagePicker({ kind, file, onChange, existing }: { existing?: string | null; kind: 'avatar' | 'cover'; file: File | null; onChange: (file: File | null) => void }) {
  const [preview, setPreview] = useState('')
  const [error, setError] = useState('')
  const input = useRef<HTMLInputElement>(null)
  const title = kind === 'avatar' ? 'Аватарка' : 'Обложка'
  useEffect(() => {
    if (!file) { setPreview(existing ? api.fileUrl(existing) : ''); return }
    const url = URL.createObjectURL(file); setPreview(url)
    return () => URL.revokeObjectURL(url)
  }, [file, existing])
  return <div className={`image-picker ${kind}-picker`}>
    <div className="image-picker-label">
      <span className="image-preview">{preview ? <PhotoGallery photos={[{src:preview,alt:`Предпросмотр: ${title.toLowerCase()}`}]} /> : kind === 'avatar' ? <Camera size={25}/> : <ImagePlus size={26}/>}</span>
      <button type="button" className="image-picker-caption" onClick={() => input.current?.click()}><strong>{title}</strong><span>{file || existing ? 'Заменить изображение' : 'Выбрать изображение'}</span></button>
      <input ref={input} className="visually-hidden" type="file" accept="image/jpeg,image/png" aria-label={title} onChange={event => {
        const selected = event.target.files?.[0]; event.target.value = ''
        if (!selected) return
        if (!['image/jpeg', 'image/png'].includes(selected.type)) { setError('Выберите изображение в формате JPG или PNG.'); return }
        if (selected.size > 10 * 1024 * 1024 || selected.size === 0) { setError('Выберите непустое изображение размером до 10 МБ.'); return }
        setError(''); onChange(selected)
      }}/>
    </div>
    {file && <button type="button" className="icon-button remove-image" aria-label={`Удалить ${kind === 'avatar' ? 'аватарку' : 'обложку'}`} onClick={() => { onChange(null); setError('') }}><X size={18}/></button>}
    {error && <p className="field-error" role="alert">{error}</p>}
  </div>
}

export function ProfileSetupPage({ edit = false }: { edit?: boolean }) {
  const auth = useAuth()
  const navigate = useNavigate()
  const [publicName, setPublicName] = useState('')
  const [description, setDescription] = useState('')
  const [country, setCountry] = useState('')
  const [locationId, setLocationId] = useState('')
  const [locationChanged, setLocationChanged] = useState(false)
  const [locations, setLocations] = useState<LocationOption[]>([])
  const [locationsLoading, setLocationsLoading] = useState(true)
  const [locationsError, setLocationsError] = useState('')
  const [locationsAttempt, setLocationsAttempt] = useState(0)
  const [avatar, setAvatar] = useState<File | null>(null)
  const [cover, setCover] = useState<File | null>(null)
  const [username, setUsername] = useState('')
  const [busy, setBusy] = useState(false)
  const [status, setStatus] = useState('')
  const [error, setError] = useState('')
  const owner = useRef<string | null>(null)
  const uploaded = useRef(new WeakMap<File, number>())
  useEffect(() => {
    if (!auth.account || owner.current === auth.account.user.username) return
    owner.current = auth.account.user.username
    setUsername(auth.account.user.username); setPublicName(edit ? auth.account.profile?.publicName || auth.account.user.username : auth.account.user.username)
    setDescription(edit ? auth.account.profile?.description || '' : ''); setCountry(edit ? auth.account.profile?.country || '' : ''); setLocationId(''); setLocationChanged(false); setAvatar(null); setCover(null)
    uploaded.current = new WeakMap()
  }, [auth.account])
  useEffect(() => {
    const controller = new AbortController()
    setLocationsLoading(true); setLocationsError('')
    api.locations(controller.signal).then(result => { if (!controller.signal.aborted) setLocations(result) }).catch(() => {
      if (!controller.signal.aborted) setLocationsError('Не удалось загрузить города.')
    }).finally(() => { if (!controller.signal.aborted) setLocationsLoading(false) })
    return () => controller.abort()
  }, [locationsAttempt])
  useEffect(() => {
    if (!edit || locationChanged || !auth.account?.profile) return
    const profile = auth.account.profile
    const city = locations.find(value => value.country === profile.country && value.city === profile.city)
    setLocationId(city ? String(city.id) : '')
  }, [locations, auth.account, edit, locationChanged])
  if (edit && auth.account && !auth.account.profile) return <Navigate to="/register/profile" replace/>
  if (!edit && auth.account?.profile) return <Navigate to="/profile" replace/>

  async function resume(event: FormEvent<HTMLFormElement>) {
    event.preventDefault(); setError(''); setBusy(true)
    const data = new FormData(event.currentTarget)
    try { await auth.login(username.trim(), String(data.get('password'))) }
    catch (err) { setError(err instanceof Error ? err.message : 'Не удалось войти.') }
    finally { setBusy(false) }
  }
  async function submit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault(); setError('')
    if (!publicName.trim()) { setError('Введите отображаемое имя.'); return }
    if ((!edit || locationChanged) && country && !locations.some(value => String(value.id) === locationId && value.country === country)) { setError('Выберите город или оставьте местоположение пустым.'); return }
    const token = auth.token
    if (!token || !auth.account) return
    setBusy(true)
    async function upload(file: File | null, message: string) {
      if (!file) return null
      const cached = uploaded.current.get(file)
      if (cached) return cached
      setStatus(message)
      const result = await api.uploadImage(token!, file)
      uploaded.current.set(file, result.id)
      return result.id
    }
    try {
      let selectedLocationId: number | null = null
      if (locationId && (!edit || locationChanged)) {
        setStatus('Сохраняем местоположение…')
        const location = await api.resolveLocation(token, Number(locationId))
        selectedLocationId = location.id
      }
      const avatarFileId = await upload(avatar, 'Загружаем аватарку…')
      const coverFileId = await upload(cover, 'Загружаем обложку…')
      setStatus('Сохраняем профиль…')
      await auth.createProfile({ publicName: publicName.trim(), description: description.trim(), locationId: selectedLocationId, avatarFileId, coverFileId }, edit)
      navigate('/profile', { replace: true })
    } catch (err) {
      if (err instanceof ApiError && err.status === 401) auth.logout()
      setError(err instanceof Error ? err.message : 'Не удалось сохранить профиль.')
    } finally { setBusy(false); setStatus('') }
  }
  return <main id="main-content" className="auth-layout profile-setup-layout">
    <Link className="back-link" to="/">Вернуться к сообществу</Link>
    {!edit && <RegistrationSteps step={2}/>}
    <div className="auth-form-heading"><h1>{edit ? 'Редактирование профиля' : 'Ваш профиль'}</h1><p>Расскажите, кто стоит за коллекцией.</p></div>
    {!auth.token && <section className="resume-session">
      <h2>Войдите, чтобы продолжить</h2><p>Если сессия завершилась, войдите снова. Заполненные поля и выбранные файлы останутся на этой странице.</p>
      <form onSubmit={resume}><fieldset disabled={busy}>
        <label className="field"><span>Логин</span><input value={username} onChange={e => setUsername(e.target.value)} autoComplete="username" required/></label>
        <label className="field"><span>Пароль</span><input name="password" type="password" autoComplete="current-password" required/></label>
        <button className="button primary" disabled={busy}>{busy ? 'Входим…' : 'Войти и продолжить'}</button>
      </fieldset></form>
      {!owner.current && <p><Link className="text-link" to="/register">Сначала создать аккаунт</Link></p>}
    </section>}
    {auth.loading && <p role="status" className="setup-status">Загружаем аккаунт…</p>}
    {auth.token && !auth.loading && !auth.account && <div className="form-error" role="alert"><p>{auth.error || 'Не удалось загрузить аккаунт.'}</p><button className="text-link" onClick={auth.reload}>Попробовать снова</button></div>}
    <form onSubmit={submit} aria-label="Заполнение профиля">
      <fieldset disabled={busy || !auth.token || !auth.account || auth.loading}>
        <div className="profile-image-fields">
          <ImagePicker kind="cover" file={cover} onChange={setCover} existing={edit ? auth.account?.profile?.coverFilename : null}/>
          <ImagePicker kind="avatar" file={avatar} onChange={setAvatar} existing={edit ? auth.account?.profile?.avatarFilename : null}/>
          <p className="field-hint image-hint">Изображения необязательны. JPG или PNG, до 10 МБ каждое.</p>
        </div>
        <label className="field"><span>Отображаемое имя</span><input name="publicName" value={publicName} onChange={e => setPublicName(e.target.value)} maxLength={255} required autoComplete="nickname" placeholder="Как вас называть?"/></label>
        <label className="field"><span>О себе и своих увлечениях <small>необязательно</small></span><textarea name="description" rows={4} maxLength={4000} value={description} onChange={e => setDescription(e.target.value)} placeholder="Что вы коллекционируете? С чего всё началось?"/></label>
        <div className="location-fields">
          <label className="field"><span>Страна <small>необязательно</small></span><div className="select-wrap"><select name="country" value={country} disabled={locationsLoading || !locations.length} onChange={e => { setCountry(e.target.value); setLocationId(''); setLocationChanged(true) }}>
            {!edit || !auth.account?.profile?.locationId ? <option value="">Не указывать</option> : null}{[...new Set(locations.map(value => value.country))].map(value => <option key={value} value={value}>{value}</option>)}
          </select><ChevronDown size={16}/></div></label>
          <label className="field"><span>Город <small>необязательно</small></span><div className="select-wrap"><select name="locationId" value={locationId} disabled={!country || locationsLoading} onChange={e => { setLocationId(e.target.value); setLocationChanged(true) }}>
            <option value="">{country ? 'Выберите город' : 'Сначала выберите страну'}</option>{locations.filter(value => value.country === country).map(value => <option key={value.id} value={value.id}>{value.city}</option>)}
          </select><ChevronDown size={16}/></div></label>
        </div>
        {locationsLoading && <p className="field-hint" role="status">Загружаем города…</p>}
        {locationsError ? <p className="field-hint">{locationsError} <button type="button" className="text-link" onClick={() => setLocationsAttempt(value => value + 1)}>Повторить</button></p> : null}
        <p className="form-note profile-visibility">Эти данные будут видны в вашем профиле. Почта остаётся приватной.</p>
        <button type="submit" className="button primary full" disabled={busy || !auth.token || !auth.account}>{busy ? status || 'Подождите…' : edit ? 'Сохранить изменения' : 'Завершить регистрацию'}</button>
      </fieldset>
      {edit && <Link className="button subtle full" to="/profile">Отмена</Link>}
      {status && <p className="visually-hidden" role="status">{status}</p>}
    </form>
    {error && <p className="form-error" role="alert">{error}</p>}
  </main>
}
