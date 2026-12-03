import { useEffect, useRef, useState, type FormEvent } from 'react'
import { Link, Navigate, useNavigate } from 'react-router-dom'
import { Camera, ImagePlus, X } from 'lucide-react'
import { api, ApiError } from './api'
import { useAuth } from './auth'

export function RegistrationSteps({ step }: { step: 1 | 2 }) {
  return <ol className="registration-steps" aria-label="Шаги регистрации">
    <li aria-current={step === 1 ? 'step' : undefined}>1. Аккаунт</li>
    <li aria-current={step === 2 ? 'step' : undefined}>2. Профиль</li>
  </ol>
}

function ImagePicker({ kind, file, onChange }: { kind: 'avatar' | 'cover'; file: File | null; onChange: (file: File | null) => void }) {
  const [preview, setPreview] = useState('')
  const [error, setError] = useState('')
  const input = useRef<HTMLInputElement>(null)
  const title = kind === 'avatar' ? 'Аватарка' : 'Обложка'
  useEffect(() => {
    if (!file) { setPreview(''); return }
    const url = URL.createObjectURL(file); setPreview(url)
    return () => URL.revokeObjectURL(url)
  }, [file])
  return <div className={`image-picker ${kind}-picker`}>
    <label className="image-picker-label">
      <span className="image-preview">{preview ? <img src={preview} alt={`Предпросмотр: ${title.toLowerCase()}`}/> : kind === 'avatar' ? <Camera size={25}/> : <ImagePlus size={26}/>}</span>
      <span className="image-picker-caption"><strong>{title}</strong><span>{file ? 'Заменить изображение' : 'Выбрать изображение'}</span></span>
      <input ref={input} className="visually-hidden" type="file" accept="image/jpeg,image/png" aria-label={title} onChange={event => {
        const selected = event.target.files?.[0]; event.target.value = ''
        if (!selected) return
        if (!['image/jpeg', 'image/png'].includes(selected.type)) { setError('Выберите изображение в формате JPG или PNG.'); return }
        if (selected.size > 5 * 1024 * 1024 || selected.size === 0) { setError('Выберите непустое изображение размером до 5 МБ.'); return }
        setError(''); onChange(selected)
      }}/>
    </label>
    {file && <button type="button" className="icon-button remove-image" aria-label={`Удалить ${kind === 'avatar' ? 'аватарку' : 'обложку'}`} onClick={() => { onChange(null); setError('') }}><X size={18}/></button>}
    {error && <p className="field-error" role="alert">{error}</p>}
  </div>
}

export function ProfileSetupPage() {
  const auth = useAuth()
  const navigate = useNavigate()
  const [publicName, setPublicName] = useState('')
  const [description, setDescription] = useState('')
  const [country, setCountry] = useState('')
  const [city, setCity] = useState('')
  const [avatar, setAvatar] = useState<File | null>(null)
  const [cover, setCover] = useState<File | null>(null)
  const [username, setUsername] = useState('')
  const [busy, setBusy] = useState(false)
  const [status, setStatus] = useState('')
  const [error, setError] = useState('')
  const owner = useRef<number | null>(null)
  const uploaded = useRef(new WeakMap<File, number>())
  useEffect(() => {
    if (!auth.account || owner.current === auth.account.user.id) return
    owner.current = auth.account.user.id
    setUsername(auth.account.user.username); setPublicName(auth.account.user.username)
    setDescription(''); setCountry(''); setCity(''); setAvatar(null); setCover(null)
    uploaded.current = new WeakMap()
  }, [auth.account])
  if (auth.account?.profile) return <Navigate to="/profile" replace/>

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
    if (!!country.trim() !== !!city.trim()) { setError('Укажите и страну, и город или оставьте оба поля пустыми.'); return }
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
      const avatarFileId = await upload(avatar, 'Загружаем аватарку…')
      const coverFileId = await upload(cover, 'Загружаем обложку…')
      setStatus('Сохраняем профиль…')
      await auth.createProfile({ publicName: publicName.trim(), description: description.trim(), country: country.trim(), city: city.trim(), avatarFileId, coverFileId })
      navigate('/profile', { replace: true })
    } catch (err) {
      if (err instanceof ApiError && err.status === 401) auth.logout()
      setError(err instanceof Error ? err.message : 'Не удалось сохранить профиль.')
    } finally { setBusy(false); setStatus('') }
  }
  return <main id="main-content" className="auth-layout profile-setup-layout">
    <Link className="back-link" to="/">Вернуться к сообществу</Link>
    <RegistrationSteps step={2}/>
    <div className="auth-form-heading"><h1>Ваш профиль</h1><p>Расскажите, кто стоит за коллекцией.</p></div>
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
          <ImagePicker kind="cover" file={cover} onChange={setCover}/>
          <ImagePicker kind="avatar" file={avatar} onChange={setAvatar}/>
          <p className="field-hint image-hint">Изображения необязательны. JPG или PNG, до 5 МБ и 20 Мп каждое.</p>
        </div>
        <label className="field"><span>Отображаемое имя</span><input name="publicName" value={publicName} onChange={e => setPublicName(e.target.value)} maxLength={255} required autoComplete="nickname" placeholder="Как вас называть?"/></label>
        <label className="field"><span>О себе и своих увлечениях <small>необязательно</small></span><textarea name="description" rows={4} maxLength={4000} value={description} onChange={e => setDescription(e.target.value)} placeholder="Что вы коллекционируете? С чего всё началось?"/></label>
        <div className="location-fields">
          <label className="field"><span>Страна <small>необязательно</small></span><input name="country" autoComplete="country-name" maxLength={255} value={country} onChange={e => setCountry(e.target.value)} placeholder="Например, Россия"/></label>
          <label className="field"><span>Город <small>необязательно</small></span><input name="city" autoComplete="address-level2" maxLength={255} value={city} onChange={e => setCity(e.target.value)} placeholder="Например, Москва"/></label>
        </div>
        <p className="form-note profile-visibility">Эти данные будут видны в вашем профиле. Почта остаётся приватной.</p>
        <button type="submit" className="button primary full" disabled={busy || !auth.token || !auth.account}>{busy ? status || 'Подождите…' : 'Завершить регистрацию'}</button>
      </fieldset>
      {status && <p className="visually-hidden" role="status">{status}</p>}
    </form>
    {error && <p className="form-error" role="alert">{error}</p>}
  </main>
}
