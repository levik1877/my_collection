export type BanDto={id:number;user:Record<string,unknown>;message:string;time:string|null;moderator:Record<string,unknown>|null;bannedAt:string|null;isDeleted:boolean;status:string}
export class BanError extends Error {constructor(public ban:BanDto){super(ban.message)}}
type BanListener = (token: string, ban: BanDto) => void
const banListeners = new Set<BanListener>()
export function onSessionBanned(listener: BanListener) {
  banListeners.add(listener)
  return () => { banListeners.delete(listener) }
}
export type User = { id: number | null; username: string; email: string; createdAt: string | null }
export type Profile = { communityId?: number; id: number; ownerId: number; publicName: string; description: string | null; reputation: number; avatarFileId: number | null; coverFileId: number | null; avatarFilename: string | null; coverFilename: string | null; locationId: number | null; country: string | null; city: string | null }
export type ProfileInput = { publicName: string; description: string; locationId: number | null; avatarFileId: number | null; coverFileId: number | null }
export type LocationOption = { id: number; country: string; city: string }
export type UploadedImage = { id: number; filename: string; url: string }
export type Account = { user: User; profile: Profile | null }
export type Registration = { username: string; email: string; password: string; confirmPassword: string }
export class ApiError extends Error {
  constructor(public status: number, message: string) { super(message) }
}
const base = (import.meta.env.VITE_API_BASE_URL || '/api').replace(/\/$/, '')
export async function request<T>(path: string, options: { method?: string; body?: unknown; token?: string; signal?: AbortSignal; timeoutMs?: number } = {}): Promise<T> {
  let response: Response
  const multipart = options.body instanceof FormData
  try {
    response = await fetch(`${base}${path}`, {
      method: options.method || 'GET',
      headers: { Accept: 'application/json', ...(options.body && !multipart ? { 'Content-Type': 'application/json' } : {}), ...(options.token ? { Authorization: `Bearer ${options.token}` } : {}) },
      body: multipart ? options.body as FormData : options.body ? JSON.stringify(options.body) : undefined,
      signal: options.signal ? AbortSignal.any([options.signal, AbortSignal.timeout(options.timeoutMs ?? 15000)]) : AbortSignal.timeout(options.timeoutMs ?? 15000),
    })
  } catch (error) {
    if (error instanceof DOMException && error.name === 'AbortError') throw error
    throw new ApiError(0, 'Не удалось связаться с сервером. Проверьте подключение и попробуйте ещё раз.')
  }
  const text = await response.text()
  let data: any = null
  try { data = text ? JSON.parse(text) : null } catch { /* Empty proxy errors are handled by status. */ }
  if (response.status===403&&data&&typeof data.id==='number'&&data.user&&typeof data.message==='string'&&'bannedAt' in data&&data.status==='BANNED') {
    if (options.token) banListeners.forEach(listener => listener(options.token!, data))
    throw new BanError(data)
  }
  if (!response.ok) {
    if (response.status === 401) throw new ApiError(401, path === '/auth' ? 'Неверный логин или пароль.' : 'Сессия завершилась. Войдите снова.')
    if (response.status === 413) throw new ApiError(413, 'Изображение слишком большое. Выберите файл до 10 МБ.')
    if (path === '/media' && response.status === 400) throw new ApiError(400, 'Сервер не принял изображение. Попробуйте другой файл JPG или PNG.')
    if (path === '/registration/profile' && response.status === 409) throw new ApiError(409, 'Профиль уже создан. Обновите страницу, чтобы открыть его.')
    if (response.status >= 500) throw new ApiError(response.status, 'Сервер временно недоступен. Попробуйте позже.')
    const detail = data?.detailedMessage || data?.message || ''
    const message = /already|duplicate|unique/i.test(detail) ? 'Эти данные уже используются. Проверьте логин и почту.' : /Passwords are not equal/i.test(detail) ? 'Пароли не совпадают.' : response.status === 403 ? 'Недостаточно прав для этого действия.' : 'Не удалось сохранить данные. Проверьте поля и попробуйте снова.'
    throw new ApiError(response.status, message)
  }
  return data as T
}
type ProfileDto = { communityId?:number; id:number; owner: {id:number;username:string;email?:string;createdAt?:string}; publicName:string;description:string|null;reputation:number;avatarFile:{id:number;uri:string}|null;coverFile:{id:number;uri:string}|null;location:{id:number;country:{name:string};city:{name:string}}|null }
export function profileFromDto(value: ProfileDto | Profile): Profile {
 if (!('owner' in value)) return value
 return {communityId:value.communityId,id:value.id,ownerId:value.owner.id,publicName:value.publicName,description:value.description,reputation:value.reputation,avatarFileId:value.avatarFile?.id??null,coverFileId:value.coverFile?.id??null,avatarFilename:value.avatarFile?.uri??null,coverFilename:value.coverFile?.uri??null,locationId:value.location?.id??null,country:value.location?.country?.name??null,city:value.location?.city?.name??null}
}
function sessionUser(token:string):User {
 let username='';try{username=JSON.parse(atob(token.split('.')[1].replace(/-/g,'+').replace(/_/g,'/'))).sub||''}catch{}
 return {id:null,username,email:'',createdAt:null}
}
export const api = {
  login: (username: string, password: string) => request<{ token: string }>('/auth', { method: 'POST', body: { username, password } }),
  register: (body: Registration) => request<User>('/registration', { method: 'POST', body }),
  me: async (token: string, signal?: AbortSignal):Promise<Account> => {
 try { const data=await request<ProfileDto | Account>('/user/me',{token,signal});
 if ('user' in data) return data
 return {user:{id:data.owner.id,username:data.owner.username,email:data.owner.email||'',createdAt:data.owner.createdAt||null},profile:profileFromDto(data)}
 } catch(e) {if(e instanceof ApiError && e.status===404)return {user:sessionUser(token),profile:null};throw e}
 },
  createProfile: (token: string, profile: ProfileInput) => request<ProfileDto>('/registration/profile', { method: 'POST', token, body: profile }).then(profileFromDto),
  updateProfile: (token: string, profile: ProfileInput) => request<ProfileDto>('/users/me', { method: 'PATCH', token, body: profile }).then(profileFromDto),
  locations: (signal?: AbortSignal) => request<LocationOption[]>('/locations', { signal }),
  resolveLocation: (token: string, cityId: number) => request<LocationOption>('/locations', { method: 'POST', token, body: { cityId } }),
  uploadImage: (token: string, file: File) => {
    const body = new FormData(); body.append('file', file)
    return request<UploadedImage>('/media', { method: 'POST', token, body })
  },
  fileUrl: (filename: string) => `${base}/media/${encodeURIComponent(filename)}`,
}
