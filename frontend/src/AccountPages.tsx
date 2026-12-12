import {Subscriptions,SubscribeButton,personalPaths} from './Subscriptions'
import {Reputation} from './Reputation'
import {MarkdownEditor, RichText} from './MarkdownEditor'
import { DiscussionFeed } from './DiscussionPages'
import { PhotoGallery } from './PhotoGallery'
import { CollectionsPage } from './CollectionPages'
import { useState, type FormEvent } from 'react'
import { Link, Navigate, useLocation, useNavigate } from 'react-router-dom'
import { Check, Eye, EyeOff, Layers3, LogOut, Pencil, Star, UserRound } from 'lucide-react'
import { api } from './api'
import { RegistrationSteps } from './ProfileSetupPage'
import { useAuth } from './auth'

function PasswordField({ label, name, confirm = false, register = false }: { label: string; name: string; confirm?: boolean; register?: boolean }) {
  const [show, setShow] = useState(false)
  return <label className="field"><span>{label}</span><div className="password-input"><input required name={name} type={show ? 'text' : 'password'} minLength={register ? 8 : undefined} maxLength={register ? 72 : undefined} autoComplete={register || confirm ? 'new-password' : 'current-password'} placeholder={register ? 'Не менее 8 символов' : 'Введите пароль'}/><button type="button" className="icon-button" onClick={() => setShow(!show)} aria-label={show ? `Скрыть ${label.toLowerCase()}` : `Показать ${label.toLowerCase()}`}>{show ? <EyeOff size={18}/> : <Eye size={18}/>}</button></div></label>
}
export function AuthPage({ register = false }: { register?: boolean }) {
  const auth = useAuth()
  const navigate = useNavigate()
  const location = useLocation()
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState('')
  const [registered, setRegistered] = useState(false)
  if (auth.token) return <Navigate to={register ? "/register/profile" : "/profile"} replace/>
  async function submit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault(); setError('')
    const data = new FormData(event.currentTarget)
    const username = String(data.get('username')).trim()
    const password = String(data.get('password'))
    if (register && password !== data.get('confirmPassword')) { setError('Пароли не совпадают. Проверьте повторный ввод.'); return }
    if (!username || (register && username.length < 3)) { setError('Логин должен содержать от 3 до 50 символов.'); return }
    if (register && new TextEncoder().encode(password).length > 72) { setError('Пароль слишком длинный: максимум 72 байта (кириллица занимает больше одного байта).'); return }
    setBusy(true)
    let created = false
    try {
      if (register) { await api.register({ username, email: String(data.get('email')).trim(), password, confirmPassword: String(data.get('confirmPassword')) }); created = true; setRegistered(true) }
      await auth.login(username, password)
      navigate(register ? '/register/profile' : '/profile', { replace: true })
    } catch (err) {
      setError(created ? 'Аккаунт создан, но автоматический вход не удался. Войдите с указанным логином и паролем.' : err instanceof Error ? err.message : 'Не удалось выполнить запрос.')
    } finally { setBusy(false) }
  }
  return <main id="main-content" className="auth-layout"><section className="auth-form-wrap"><Link className="back-link" to="/">Вернуться к сообществу</Link>{register && <RegistrationSteps step={1}/>}<div className="auth-form-heading"><h2>{register ? 'Регистрация' : 'С возвращением'}</h2><p>{register ? 'Сначала данные для входа, затем ваш профиль.' : 'Войдите, чтобы продолжить свою коллекцию.'}</p></div><form onSubmit={submit}><fieldset disabled={busy || registered}>
  <label className="field">
    <span>Логин</span>
    <input name="username" type="text" autoComplete="username" autoCapitalize="none" spellCheck={false} minLength={register ? 3 : undefined} maxLength={50} aria-describedby={register ? 'registration-username-hint' : undefined} placeholder={register ? 'Придумайте логин, например collector_ivan' : 'Ваш логин'} required/>
  </label>
  {register && <p id="registration-username-hint" className="field-hint">От 3 до 50 символов. Этот логин понадобится для входа.</p>}
  {register && <label className="field"><span>Электронная почта</span><input name="email" type="email" autoComplete="email" maxLength={255} placeholder="you@example.com" required/></label>}<PasswordField label="Пароль" name="password" register={register}/>{register && <PasswordField label="Повторите пароль" name="confirmPassword" register confirm/>}</fieldset>{(error || auth.error || location.state?.message) && <div className="form-error" role="alert">{error || auth.error || location.state?.message}</div>}{registered && error ? <Link className="button primary full" to="/login">Перейти ко входу</Link> : <>{/* <button className="button primary full submit-button" type="submit" disabled={busy}>{busy ? 'Подождите…' : register ? 'Продолжить' : 'Войти'}</button> */}{!register&&<button className="button primary full submit-button" type="submit" disabled={busy}>{busy ? 'Подождите…' : 'Войти'}</button>}</>}{register && <p className="form-note">Присоединяясь, вы соглашаетесь соблюдать <Link to="/about#rules">правила сообщества</Link>.</p>}</form>{/* <p className="auth-switch">{register ? 'Уже есть аккаунт?' : 'Впервые здесь?'} <Link to={register ? '/login' : '/register'}>{register ? 'Войти' : 'Зарегистрироваться'}</Link></p> */}{register&&<p className="auth-switch">Уже есть аккаунт? <Link to="/login">Войти</Link></p>}</section></main>
}
export function ProfilePage() {
  const { token, account, loading, error, logout, reload } = useAuth()
  const [tab, setTab] = useState('Посты')
  const navigate = useNavigate()
  if (!token) return <Navigate to="/login" replace/>
  if (loading) return <main id="main-content" className="panel empty-state" role="status"><span className="loading-ring"/><h2>Загружаем профиль…</h2></main>
  if (!account) return <main id="main-content" className="panel empty-state"><UserRound size={34}/><h1>Не удалось загрузить профиль</h1><p role="alert">{error || 'Проверьте подключение к серверу.'}</p><button className="button primary" onClick={reload}>Попробовать снова</button><button className="button subtle" onClick={logout}>Выйти</button></main>
  const { user, profile } = account
  if (!profile) return <Navigate to="/register/profile" replace/>
  const name = profile?.publicName || user.username
  const empty = { 'Коллекции': ['Первая коллекция ещё впереди', 'Здесь будут ваши коллекции и экспонаты.'], 'Стена': ['Ваши истории будут здесь', 'Посты и вопросы, которыми вы поделитесь с сообществом, появятся в этом разделе.'], 'Отзывы': ['Отзывы появятся после сделок', 'Здесь будут оценки и отзывы участников завершённых сделок.'] }[tab]!
  return <main id="main-content" className="profile-page"><div className="profile-heading"><div className="heading-with-action"><h1>Мой профиль</h1><Link className="button secondary" to="/profile/edit" aria-label="Редактировать профиль" title="Редактировать профиль"><Pencil size={20} strokeWidth={2} aria-hidden="true"/></Link></div><div className="profile-actions"><button className="button subtle" onClick={() => { logout(); navigate('/') }}><LogOut size={17}/>Выйти</button></div></div><section className="profile-card">{profile.coverFilename && <PhotoGallery className="profile-cover" photos={[{src:api.fileUrl(profile.coverFilename),alt:"Обложка профиля"}]}/>}<div className="profile-summary"><div className="profile-avatar">{profile.avatarFilename ? <PhotoGallery photos={[{src:api.fileUrl(profile.avatarFilename),alt:`Аватарка ${name}`}]}/> : name.slice(0, 2).toLocaleUpperCase('ru')}</div><div className="profile-name"><h2>{name}</h2><span>@{user.username} · репутация <Reputation userId={user.id}/></span></div></div><div className="profile-bio">{(profile.city || profile.country) && <p className="profile-location">{[profile.city, profile.country].filter(Boolean).join(', ')}</p>}<RichText text={profile?.description || 'Расскажите о себе и о вещах, которые вам интересны.'}/><span className="muted small">{user.createdAt ? `В сообществе с ${new Date(user.createdAt + 'T00:00:00').toLocaleDateString('ru', { month: 'long', year: 'numeric' })}` : ''}</span></div></section>{user.id&&<SubscribeButton userId={user.id}/>}<section className="profile-materials"><div className="profile-tabs" role="tablist" aria-label="Материалы профиля">{['Посты','Коллекции','Подписки','Отзывы'].map(label=><button role="tab" key={label} aria-selected={tab===label} onClick={()=>setTab(label)}>{label}</button>)}</div><div className="comments-heading" role="tabpanel" aria-label={tab}><Link className="text-link" to={'/my/'+personalPaths[tab]}>Открыть раздел «{tab}»</Link>{tab==='Подписки'&&<Subscriptions/>}{tab==='Отзывы'&&<h2>Отзывы</h2>}{tab==='Посты'&&profile.communityId&&<DiscussionFeed communityId={profile.communityId} wall sectionTitle="Посты"/>}{tab==='Коллекции'&&user.id!=null&&<CollectionsPage ownerId={user.id}/>}</div></section></main>
}
