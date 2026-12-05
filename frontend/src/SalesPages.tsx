import { useEffect, useState, type FormEvent } from 'react'
import { Link, useParams } from 'react-router-dom'
import { Shield } from 'lucide-react'
import { api, request } from './api'
import { useAuth } from './auth'
import { PhotoGallery } from './PhotoGallery'
type Kind = 'collections'|'items'
type Product = {id:number;name:string;description:string;coverFile?:{uri:string};images?:{id:number;uri:string}[]}
type Sale = {id:number;price:string|number;collection?:Product;item?:Product}
type Review = {id:number;status:string;salesCollection?:Sale;salesItem?:Sale}
const field = (kind:Kind) => kind==='collections'?'salesCollection':'salesItem'
export function isModerator(token:string|null) {try{return JSON.parse(atob(token!.split('.')[1].replace(/-/g,'+').replace(/_/g,'/'))).roles.some((role:string)=>['ROLE_ADMIN','ROLE_MODERATOR'].includes(role))}catch{return false}}
export function ModerationLink(){const {token}=useAuth();return isModerator(token)?<Link className="button secondary" to="/moderation" aria-label="Модерация"><Shield size={19}/></Link>:null}
export function SellButton({kind,id}:{kind:Kind;id:number}) {
 const {token}=useAuth();const [open,setOpen]=useState(false);const [busy,setBusy]=useState(false);const [error,setError]=useState('');const [sent,setSent]=useState(false)
 async function submit(event:FormEvent<HTMLFormElement>){event.preventDefault();if(!token||busy)return;const price=String(new FormData(event.currentTarget).get('price')).replace(',','.');if(!/^\d{1,17}(\.\d{1,2})?$/.test(price)){setError('Укажите цену с точностью до двух знаков после запятой.');return}setBusy(true);setError('');try{
 const key=kind==='collections'?'collection':'item';const sales=await request<Sale[]>('/sales/'+kind,{token});let sale=sales.find(s=>s[key]?.id===id)
 if(!sale) sale=await request<Sale>('/sales/'+kind,{token,method:'POST',body:{[key]:{id},price}})
 const reviews=await request<Review[]>('/requests/'+kind,{token});const existing=reviews.find(r=>r[field(kind)]?.id===sale!.id)
 if(existing){if(existing.status==='REJECTED')throw Error('Это объявление отклонено. Повторная подача пока недоступна.');if(existing.status==='APPROVED')throw Error('Это объявление уже одобрено.');setSent(true);return}
 if(String(sale.price)!==price) await request('/sales/'+kind+'/'+sale.id,{token,method:'PUT',body:{[key]:{id},price}})
 await request('/requests/'+kind,{token,method:'POST',body:{[field(kind)]:{id:sale.id}}});setSent(true)
 }catch(e){setError(e instanceof Error?e.message:'Не удалось отправить объявление.')}finally{setBusy(false)}}
 return <div>{!open?<button className="button primary" onClick={()=>setOpen(true)}>Продать</button>:sent?<p role="status">Объявление отправлено на рассмотрение.</p>:<form className="panel catalog-editor" onSubmit={submit}><h2>Выставить на продажу</h2><p>Название, описание и фотографии используются из выбранного объекта.</p><label className="field"><span>Цена</span><input name="price" inputMode="decimal" required disabled={busy} placeholder="0.00"/></label><button className="button primary" disabled={busy}>{busy?'Отправляем…':'Отправить на рассмотрение'}</button><button type="button" className="button subtle" disabled={busy} onClick={()=>setOpen(false)}>Отмена</button>{error&&<p role="alert" className="form-error">{error}</p>}</form>}</div>
}
function ProductView({sale,kind,detail=false}:{sale:Sale;kind:Kind;detail?:boolean}) {
 const product=sale.collection||sale.item
 if(!product)return null
 const photos=product.coverFile?[{src:api.fileUrl(product.coverFile.uri),alt:product.name}]:(product.images||[]).map(image=>({src:api.fileUrl(image.uri),alt:product.name}))
 const price=Number(sale.price).toLocaleString('ru-RU',{maximumFractionDigits:2})
 const href='/market/'+kind+'/'+sale.id
 if(detail)return <article className="catalog-page">{!!photos.length&&<PhotoGallery className="item-gallery" carousel photos={photos}/>}<h1>{product.name}</h1><p className="catalog-description">{product.description}</p><strong className="sale-price">{price}</strong></article>
 return <article className="panel market-card sale-card">
   {photos.length?<PhotoGallery className="sale-card-photo" photos={photos}/>:<div className="sale-card-photo sale-no-photo">Нет фотографии</div>}
   <div><p className="sale-kind">{kind==='collections'?'Коллекция':'Экспонат'}</p><h2><Link to={href}>{product.name}</Link></h2><p className="sale-price-label">Цена</p><strong className="sale-price">{price}</strong><Link className="sale-details" to={href}>Подробнее</Link></div>
 </article>
}
export function SalesPage({moderation=false}:{moderation?:boolean}){const {token}=useAuth();const [kind,setKind]=useState<Kind>('collections');const [rows,setRows]=useState<Sale[]>([]);const [reviews,setReviews]=useState<Review[]>([]);const [error,setError]=useState('');const [loading,setLoading]=useState(true);const [busy,setBusy]=useState(false);const [version,setVersion]=useState(0)
 useEffect(()=>{if(!token)return;const c=new AbortController();setLoading(true);setError('');request<(Sale|Review)[]>('/'+(moderation?'requests':'sales')+'/'+kind,{token,signal:c.signal}).then(data=>{if(c.signal.aborted)return;if(moderation)setReviews((data as Review[]).filter(r=>r.status==='PENDING'));else setRows(data as Sale[])}).catch(e=>{if(!c.signal.aborted)setError(e.message)}).finally(()=>{if(!c.signal.aborted)setLoading(false)});return()=>c.abort()},[token,kind,moderation,version])
 async function decide(review:Review,status:string){if(!token||busy)return;setBusy(true);setError('');try{await request('/requests/'+kind+'/'+review.id,{token,method:'PUT',body:{[field(kind)]:{id:review[field(kind)]!.id},status}});setVersion(v=>v+1)}catch(e){setError((e as Error).message)}finally{setBusy(false)}}
 if(!token)return <p><Link to="/login">Войдите</Link>, чтобы открыть объявления.</p>;if(moderation&&!isModerator(token))return <p>Раздел доступен модератору.</p>
 return <main className="catalog-page"><h1>{moderation?'Модерация объявлений':'Мои объявления'}</h1><div className="collection-actions"><button className="button secondary" aria-pressed={kind==='collections'} onClick={()=>setKind('collections')}>Коллекции</button><button className="button secondary" aria-pressed={kind==='items'} onClick={()=>setKind('items')}>Экспонаты</button></div>{error&&<p role="alert">{error}<button onClick={()=>setVersion(v=>v+1)}>Повторить</button></p>}{loading?<p role="status">Загрузка…</p>:moderation?reviews.length?<div className="market-grid">{reviews.map(review=><section key={review.id}><ProductView sale={review[field(kind)]!} kind={kind}/><div className="collection-actions"><button className="button primary" disabled={busy} onClick={()=>decide(review,'APPROVED')}>Подтвердить</button><button className="button secondary" disabled={busy} onClick={()=>decide(review,'REJECTED')}>Отклонить</button></div></section>)}</div>:<p>Нет заявок на рассмотрение.</p>:rows.length?<div className="market-grid">{rows.map(sale=><ProductView key={sale.id} sale={sale} kind={kind}/>)}</div>:<p>Объявлений нет.</p>}</main>
}

type PublicSale = {id:number;type:'COLLECTION'|'ITEM';objectId:number;name:string;description:string;price:string|number;images:{id:number;filename:string}[]}
function fromPublic(value:PublicSale):Sale {
 const product:Product={id:value.objectId,name:value.name,description:value.description,images:(value.images||[]).map(image=>({id:image.id,uri:image.filename}))}
 return {id:value.id,price:value.price,...(value.type==='COLLECTION'?{collection:product}:{item:product})}
}
export function PublicMarket(){
 const [rows,setRows]=useState<PublicSale[]>([]);const [kind,setKind]=useState('ALL');const [loading,setLoading]=useState(true);const [error,setError]=useState('');const [version,setVersion]=useState(0)
 useEffect(()=>{const c=new AbortController();setLoading(true);setError('');request<PublicSale[]>('/sales',{signal:c.signal}).then(data=>{if(!c.signal.aborted)setRows(data)}).catch(e=>{if(!c.signal.aborted)setError(e.message)}).finally(()=>{if(!c.signal.aborted)setLoading(false)});return()=>c.abort()},[version])
 const visible=rows.filter(row=>kind==='ALL'||row.type===kind)
 return <main className="catalog-page"><h1>Объявления</h1><div className="collection-actions">{[['ALL','Все'],['COLLECTION','Коллекции'],['ITEM','Экспонаты']].map(([value,label])=><button key={value} className="button secondary" aria-pressed={kind===value} onClick={()=>setKind(value)}>{label}</button>)}</div>{loading?<p role="status">Загрузка…</p>:error?<div role="alert">{error}<button className="button secondary" onClick={()=>setVersion(v=>v+1)}>Повторить</button></div>:visible.length?<div className="market-grid">{visible.map(row=><ProductView key={row.type+row.id} sale={fromPublic(row)} kind={row.type==='COLLECTION'?'collections':'items'}/>)}</div>:<p>Объявлений нет.</p>}</main>
}
export function SaleDetail(){
 const {kind,id}=useParams();const {token}=useAuth();const [sale,setSale]=useState<Sale|null>(null);const [error,setError]=useState('');const [version,setVersion]=useState(0)
 useEffect(()=>{const c=new AbortController();setSale(null);setError('');if(!['collections','items'].includes(kind||'')){setError('Объявление не найдено.');return}
 async function load(){try{const rows=await request<PublicSale[]>('/sales',{signal:c.signal});const found=rows.find(row=>String(row.id)===id&&row.type===(kind==='collections'?'COLLECTION':'ITEM'));if(found){if(!c.signal.aborted)setSale(fromPublic(found));return}
 if(token){const own=await request<Sale>('/sales/'+kind+'/'+id,{token,signal:c.signal});if(!c.signal.aborted)setSale(own)}else if(!c.signal.aborted)setError('Объявление не найдено или недоступно.')
 }catch(e){if(!c.signal.aborted)setError((e as Error).message)}}void load();return()=>c.abort()},[kind,id,token,version])
 return <main><Link className="back-link" to="/market">Объявления</Link>{error?<div role="alert">{error}<button className="button secondary" onClick={()=>setVersion(v=>v+1)}>Повторить</button></div>:sale?<ProductView sale={sale} kind={kind as Kind} detail/>:<p role="status">Загрузка…</p>}</main>
}
