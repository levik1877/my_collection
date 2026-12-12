import {AuctionsPage,SaleChoice} from './AuctionsPage'
import {BanAction,BanHistory,BansPage} from './BanModeration'
import {TagFilterRail} from './TagFilterRail'
import type {Tag} from './TagPicker'
import { FilterDialog } from './FilterDialog'
import { useEffect, useRef, useState, type FormEvent } from 'react'
import { Link, Navigate, useParams, useSearchParams } from 'react-router-dom'
import { Shield, X, RussianRuble } from 'lucide-react'
import { api, request, ApiError } from './api'
import { useAuth } from './auth'
import { PhotoGallery } from './PhotoGallery'
type Kind = 'collections'|'items'
type Product = {id:number;name:string;description:string;coverFile?:{uri:string};images?:{id:number;uri:string}[]}
type Sale = {status?:string;id:number;price:string|number;collection?:Product;item?:Product}
type Review = {isDeleted?:boolean;createAt?:string;checkedMessage?:string;id:number;status:string;salesCollection?:Sale;salesItem?:Sale}
const field = (kind:Kind) => kind==='collections'?'salesCollection':'salesItem'
export function isModerator(token:string|null) {try{return JSON.parse(atob(token!.split('.')[1].replace(/-/g,'+').replace(/_/g,'/'))).roles.some((role:string)=>['ROLE_ADMIN','ROLE_MODERATOR'].includes(role))}catch{return false}}
export function ModerationLink(){const {token}=useAuth();return isModerator(token)?<Link className="button secondary" to="/moderation" aria-label="Модерация"><Shield size={19}/></Link>:null}
export function SellButton({kind,id,showPrice=false}:{kind:Kind;id:number;showPrice?:boolean}) {
 const submitting=useRef(false)
 const {token}=useAuth();const [open,setOpen]=useState(false);const [busy,setBusy]=useState(false);const [error,setError]=useState('');const [sent,setSent]=useState(false)

 const [rejection,setRejection]=useState('');const [dismissed,setDismissed]=useState(false)
 const [saleStatus,setSaleStatus]=useState<string|null>(null)
 const [saleId,setSaleId]=useState<number|null>(null)
 const [listedPrice,setListedPrice]=useState<string|number|null>(null)
 const [checking,setChecking]=useState(showPrice)
 const [lookupError,setLookupError]=useState('')
 const [retry,setRetry]=useState(0)
 useEffect(()=>{
  if(!showPrice||!token){setChecking(false);return}
  const controller=new AbortController();setChecking(true);setLookupError('');setListedPrice(null)
  Promise.all([request<Sale[]>('/sales/'+kind,{token,signal:controller.signal}),request<Review[]>('/requests/'+kind,{token,signal:controller.signal})]).then(([sales,reviews])=>{
   if(!controller.signal.aborted){const sale=sales.find(sale=>(kind==='collections'?sale.collection:sale.item)?.id===id);const review=reviews.filter(r=>!r.isDeleted&&r[field(kind)]?.id===sale?.id).sort((a,b)=>Number(b.status==='PENDING')-Number(a.status==='PENDING')||(Date.parse(b.createAt||'')||0)-(Date.parse(a.createAt||'')||0)||b.id-a.id)[0];setRejection(review?.checkedMessage||'');setDismissed(false);setSaleStatus(review?.status??sale?.status??null);setListedPrice(sale?.price??null);setSaleId(sale?.id??null)}
  }).catch(error=>{if(!controller.signal.aborted)setLookupError(error.message)}).finally(()=>{if(!controller.signal.aborted)setChecking(false)})
  return()=>controller.abort()
 },[kind,id,token,showPrice,retry])
 async function submit(event:FormEvent<HTMLFormElement>){event.preventDefault();if(!token||submitting.current)return;const location=String(new FormData(event.currentTarget).get('location')).trim();const price=String(new FormData(event.currentTarget).get('price')).replace(',','.');if(!/^\d{1,17}(\.\d{1,2})?$/.test(price)){setError('Укажите цену с точностью до двух знаков после запятой.');return}setBusy(true);setError('');try{
 const key=kind==='collections'?'collection':'item';const sales=await request<Sale[]>('/sales/'+kind,{token});let sale=sales.find(s=>s[key]?.id===id)
 if(!sale) sale=await request<Sale>('/sales/'+kind,{token,method:'POST',body:{[key]:{id},price,location}})
 setSaleId(sale.id)
 const reviews=await request<Review[]>('/requests/'+kind,{token});const existing=reviews.find(r=>!r.isDeleted&&r.status==='PENDING'&&r[field(kind)]?.id===sale!.id)
 if(existing){setSent(true);setSaleStatus('PENDING');if(showPrice)setListedPrice(sale.price);return}
 if(sale) await request('/sales/'+kind+'/'+sale.id,{token,method:'PUT',body:{[key]:{id},price,location}})
 try{await request('/requests/'+kind,{token,method:'POST',body:{[field(kind)]:{id:sale.id}}})}catch(e){if(!(e instanceof ApiError&&e.status===409))throw e;setRetry(v=>v+1)}setRejection('');setDismissed(false);setSent(true);setSaleStatus('PENDING');if(showPrice)setListedPrice(price)
 }catch(e){setError(e instanceof Error?e.message:'Не удалось отправить объявление.')}finally{submitting.current=false;setBusy(false)}}
 if(showPrice&&checking)return <p role="status" className="muted">Проверяем объявление…</p>
 if(showPrice&&lookupError)return <div role="alert"><p>{lookupError}</p><button className="button secondary" onClick={()=>setRetry(value=>value+1)}>Повторить</button></div>
 async function withdraw(){if(!token||!saleId||busy)return;setBusy(true);setError('');try{await request('/sales/'+kind+'/'+saleId,{token,method:'DELETE'});setListedPrice(null);setSaleId(null);setSent(false);setOpen(false)}catch(e){setError(e instanceof Error?e.message:'Не удалось снять с продажи.')}finally{setBusy(false)}}
 if(showPrice&&listedPrice!==null&&saleStatus!=='REJECTED')return <div>{saleStatus==='PENDING'&&<p role="status" className="sale-review-notice">Объявление на рассмотрении модератора.</p>}{saleStatus==='APPROVED'&&<p className="muted">Выставлено на продажу</p>}<div className="profile-actions detail-sale-price">{saleStatus==='APPROVED'&&<span className="sale-mark" aria-label="Продаётся"><RussianRuble size={20}/></span>}<strong className="sale-price" aria-label="Цена">{Number(listedPrice).toLocaleString('ru-RU',{maximumFractionDigits:2})}</strong><button className="button secondary" disabled={busy} onClick={withdraw}>{saleStatus==='PENDING'?'Отозвать объявление':'Снять с продажи'}</button></div>{error&&<p role="alert">{error}</p>}</div>
 return <div>{saleStatus==='REJECTED'&&!dismissed&&<div role="status" className="sale-review-notice"><button type="button" className="icon-button" aria-label="Закрыть уведомление об отказе" onClick={()=>setDismissed(true)}><X size={18}/></button><strong>Объявление не прошло проверку</strong>{rejection&&<p>{rejection}</p>}</div>}{!open?<SaleChoice kind={kind} id={id} onSale={()=>setOpen(true)}/>:sent?<p role="status">Объявление отправлено на рассмотрение.</p>:<form className="panel catalog-editor" onSubmit={submit}><h2>Выставить на продажу</h2><p>Название, описание и фотографии используются из выбранного объекта.</p><label className="field"><span>Место продажи</span><input name="location" required maxLength={255} placeholder="Город, место встречи"/></label><label className="field"><span>Цена</span><input name="price" inputMode="decimal" required disabled={busy} placeholder="0.00"/></label><button className="button primary" disabled={busy}>{busy?'Отправляем…':'Отправить на рассмотрение'}</button><button type="button" className="button subtle" disabled={busy} onClick={()=>setOpen(false)}>Отмена</button>{error&&<p role="alert" className="form-error">{error}</p>}</form>}</div>
}
function ProductView({sale,kind,detail=false,direct=false}:{sale:Sale;kind:Kind;detail?:boolean;direct?:boolean}) {
 const product=sale?.collection||sale?.item
 if(!product)return null
 const photos=product.coverFile?[{src:api.fileUrl(product.coverFile.uri),alt:product.name}]:(product.images||[]).map(image=>({src:api.fileUrl(image.uri),alt:product.name}))
 const price=Number(sale.price).toLocaleString('ru-RU',{maximumFractionDigits:2})
 const href=direct?'/'+kind+'/'+product.id:'/market/'+kind+'/'+sale.id
 if(detail)return <article className="catalog-page">{!!photos.length&&<PhotoGallery className="item-gallery" carousel photos={photos}/>}<h1>{product.name}</h1><p className="catalog-description">{product.description}</p><strong className="sale-price">{price}</strong></article>
 return <article className="panel market-card sale-card">
   {photos.length?direct?<Link to={href} aria-label={"Открыть: "+product.name}><img className="sale-card-photo" src={photos[0].src} alt="" loading="lazy"/></Link>:<PhotoGallery className="sale-card-photo" photos={photos}/>:<div className="sale-card-photo sale-no-photo">Нет фотографии</div>}
   <div><p className="sale-kind">{kind==='collections'?'Коллекция':'Экспонат'}</p><h2><Link to={href}>{product.name}</Link></h2><p className="sale-price-label">Цена</p><strong className="sale-price">{price}</strong><Link className="sale-details" to={href}>Подробнее</Link></div>
 </article>
}
export function SalesPage({moderation=false}:{moderation?:boolean}){const [params]=useSearchParams();const reports=moderation&&['reports','comment-reports'].includes(params.get('tab')||'');const [rejecting,setRejecting]=useState<number|null>(null);const [message,setMessage]=useState('');const {token}=useAuth();const [kind,setKind]=useState<Kind>('collections');const [rows,setRows]=useState<Sale[]>([]);const [reviews,setReviews]=useState<Review[]>([]);const [error,setError]=useState('');const [loading,setLoading]=useState(true);const [busy,setBusy]=useState(false);const [version,setVersion]=useState(0)
 useEffect(()=>{if(!token)return;const c=new AbortController();setLoading(true);setError('');request<(Sale|Review)[]>('/'+(moderation?'requests':'sales')+'/'+kind,{token,signal:c.signal}).then(data=>{if(c.signal.aborted)return;if(moderation)setReviews((data as Review[]).filter(r=>r.status==='PENDING'));else setRows(data as Sale[])}).catch(e=>{if(!c.signal.aborted)setError(e.message)}).finally(()=>{if(!c.signal.aborted)setLoading(false)});return()=>c.abort()},[token,kind,moderation,version])
 function changeKind(next:Kind){if(next===kind||busy)return;setLoading(true);setRows([]);setReviews([]);setRejecting(null);setMessage('');setError('');setKind(next)}
 async function decide(review:Review,status:string){if(!token||busy)return;setBusy(true);setError('');try{await request('/requests/'+kind+'/'+review.id,{token,method:'PUT',body:{[field(kind)]:{id:review[field(kind)]!.id},status,checkedMessage:status==='REJECTED'?message.trim():null}});setVersion(v=>v+1);setRejecting(null);setMessage('')}catch(e){setError((e as Error).message)}finally{setBusy(false)}}
 if(!token)return <p><Link to="/login">Войдите</Link>, чтобы открыть объявления.</p>;if(moderation&&!isModerator(token))return <p>Раздел доступен модератору.</p>
 if(moderation&&params.get('tab')==='auctions')return <AuctionsPage moderation/>;
 if(moderation&&params.get('tab')==='bans')return <BansPage/>;
 if(reports)return <main id="main-content" className="catalog-page"><ReportTabs/><PostReports key={params.get('tab')} comments={params.get('tab')==='comment-reports'}/></main>;
 return <main id="main-content" className="catalog-page"><h1>{moderation?'Модерация объявлений':'Мои объявления'}</h1><div className="section-toolbar"><div className="filter-pills" role="group" aria-label="Тип объявления"><button className="button secondary" aria-pressed={kind==='collections'} disabled={busy} onClick={()=>changeKind('collections')}>Коллекции</button><button className="button secondary" aria-pressed={kind==='items'} disabled={busy} onClick={()=>changeKind('items')}>Экспонаты</button></div></div>{error&&<p role="alert">{error}<button onClick={()=>setVersion(v=>v+1)}>Повторить</button></p>}{loading?<p role="status">Загрузка…</p>:moderation?reviews.length?<div className="market-grid">{reviews.map(review=><section key={review.id}><ProductView sale={review[field(kind)]!} kind={kind}/><div className="collection-actions"><button className="button primary" disabled={busy} onClick={()=>decide(review,'APPROVED')}>Подтвердить</button><button className="button secondary" disabled={busy} onClick={()=>{setRejecting(review.id);setMessage('')}}>Отклонить</button></div>{rejecting===review.id&&<form onSubmit={e=>{e.preventDefault();void decide(review,'REJECTED')}}><label className="field">Причина отказа<textarea required maxLength={4000} value={message} onChange={e=>setMessage(e.target.value)} disabled={busy}/></label><button className="button primary" disabled={busy||!message.trim()}>Отправить отказ</button><button type="button" className="button subtle" disabled={busy} onClick={()=>setRejecting(null)}>Отмена</button></form>}</section>)}</div>:<p>Нет заявок на рассмотрение.</p>:rows.length?<div className="market-grid">{rows.map(sale=><ProductView key={sale.id} sale={sale} kind={kind}/>)}</div>:<p>Объявлений нет.</p>}</main>
}

type PublicSale = {tags?:Tag[];id:number;type:'COLLECTION'|'ITEM';objectId:number;name:string;description:string;price:string|number;images:{id:number;filename:string}[]}
function fromPublic(value:PublicSale):Sale {
 const product:Product={id:value.objectId,name:value.name,description:value.description,images:(value.images||[]).map(image=>({id:image.id,uri:image.filename}))}
 return {id:value.id,price:value.price,...(value.type==='COLLECTION'?{collection:product}:{item:product})}
}
export function PublicMarket(){const [search,setSearch]=useState('');
 const [tag,setTag]=useState('');const [rows,setRows]=useState<PublicSale[]>([]);const [kind,setKind]=useState('ALL');const [loading,setLoading]=useState(true);const [error,setError]=useState('');const [version,setVersion]=useState(0)
 useEffect(()=>{const c=new AbortController();setLoading(true);setError('');request<PublicSale[]>('/sales'+(tag?'?tagId='+tag:''),{signal:c.signal}).then(data=>{if(!c.signal.aborted)setRows(data)}).catch(e=>{if(!c.signal.aborted)setError(e.message)}).finally(()=>{if(!c.signal.aborted)setLoading(false)});return()=>c.abort()},[version,tag])
 const visible=rows.filter(row=>(row.name+' '+row.description).toLocaleLowerCase().includes(search.toLocaleLowerCase())&&(kind==='ALL'||row.type===kind)&&(!tag||row.tags?.some(t=>String(t.id)===tag)))
 return <main id="main-content" className="catalog-page catalog-detail-layout"><div className="catalog-detail-content"><header className="section-heading"><h1>Магазин</h1></header><div className="section-toolbar"><input type="search" className="auto-search" aria-label="Поиск в магазине" placeholder="Поиск в магазине" value={search} onChange={e=>setSearch(e.target.value)}/></div><div className="filter-pills" role="group" aria-label="Тип объявления">{[['ALL','Все'],['COLLECTION','Коллекции'],['ITEM','Экспонаты']].map(([value,label])=><button key={value} className="button secondary" aria-pressed={kind===value} onClick={()=>setKind(value)}>{label}</button>)}</div>{loading?<p role="status">Загрузка…</p>:error?<div role="alert">{error}<button className="button secondary" onClick={()=>setVersion(v=>v+1)}>Повторить</button></div>:visible.length?<div className="market-grid">{visible.map(row=><ProductView direct key={row.type+row.id} sale={fromPublic(row)} kind={row.type==='COLLECTION'?'collections':'items'}/>)}</div>:<p>Объявлений нет.</p>}</div><TagFilterRail selected={tag} onSelect={setTag}/></main>
}
export function SaleDetail(){
 const {kind,id}=useParams();const {token}=useAuth();const [sale,setSale]=useState<Sale|null>(null);const [error,setError]=useState('');const [version,setVersion]=useState(0)
 useEffect(()=>{const c=new AbortController();setSale(null);setError('');if(!['collections','items'].includes(kind||'')){setError('Объявление не найдено.');return}
 async function load(){try{const rows=await request<PublicSale[]>('/sales',{signal:c.signal});const found=rows.find(row=>String(row.id)===id&&row.type===(kind==='collections'?'COLLECTION':'ITEM'));if(found){if(!c.signal.aborted)setSale(fromPublic(found));return}
 if(token){const own=await request<Sale>('/sales/'+kind+'/'+id,{token,signal:c.signal});if(!c.signal.aborted)setSale(own)}else if(!c.signal.aborted)setError('Объявление не найдено или недоступно.')
 }catch(e){if(!c.signal.aborted)setError((e as Error).message)}}void load();return()=>c.abort()},[kind,id,token,version])
 return <main id="main-content" className="catalog-page"><Link className="back-link" to="/market">Объявления</Link>{error?<div role="alert">{error}<button className="button secondary" onClick={()=>setVersion(v=>v+1)}>Повторить</button></div>:sale?<Navigate replace to={'/'+kind+'/'+(sale.collection||sale.item)!.id}/>:<p role="status">Загрузка…</p>}</main>
}

function PostReports({comments=false}:{comments?:boolean}){
 const [sort,setSort]=useState('date');const [ascending,setAscending]=useState(false);const [banCounts,setBanCounts]=useState<Record<number,number>>({});
 const [deleting,setDeleting]=useState<number|null>(null);const {token}=useAuth();const [rows,setRows]=useState<{id:number;createdAt?:string;message:string;status:string;author?:{id:number;username:string;publicName?:string};post:{id:number;title?:string;isDeleted?:boolean;author?:{id:number;username:string;publicName?:string}};isDeleted?:boolean}[]>([]);const [loading,setLoading]=useState(true);const [error,setError]=useState('');const [version,setVersion]=useState(0)
 useEffect(()=>{const c=new AbortController();setLoading(true);setError('');request<typeof rows>(comments?'/comment-reports':'/post-reports',{token:token||undefined,signal:c.signal}).then(data=>{if(!c.signal.aborted)setRows(data.filter(row=>!row.isDeleted).map(row=>comments?{...row,post:(row as unknown as {comment:typeof row.post}).comment}:row))}).catch(e=>{if(!c.signal.aborted)setError(e.message)}).finally(()=>{if(!c.signal.aborted)setLoading(false)});return()=>c.abort()},[token,version,comments])
 async function removePost(postId:number){if(!token||deleting!==null)return;setDeleting(postId);setError('');try{await request((comments?'/comments/':'/posts/')+postId,{token,method:'DELETE'});setRows(old=>old.map(row=>row.post.id===postId?{...row,post:{...row.post,isDeleted:true}}:row))}catch(e){setError((e as Error).message)}finally{setDeleting(null)}}
 useEffect(()=>{const c=new AbortController();request<{user:{id:number}}[]>('/bans',{token:token||undefined,signal:c.signal}).then(data=>{if(!c.signal.aborted){const counts:Record<number,number>={};data.forEach(b=>{counts[b.user.id]=(counts[b.user.id]||0)+1});setBanCounts(counts)}}).catch(()=>{});return()=>c.abort()},[token,version]);
 function sortValue(row:typeof rows[number]):string|number {if(sort==='date')return Date.parse(row.createdAt||'')||0;if(sort==='bans')return banCounts[row.post.author?.id||0]||0;if(sort==='author')return row.author?.publicName||row.author?.username||'';if(sort==='suspect')return row.post.author?.publicName||row.post.author?.username||'';return row.message}
 const sorted=[...rows].sort((a,b)=>{const x=sortValue(a),y=sortValue(b);return (typeof x==='number'&&typeof y==='number'?x-y:String(x).localeCompare(String(y),'ru'))*(ascending?1:-1)})
 function heading(key:string,label:string){return <th aria-sort={sort===key?ascending?'ascending':'descending':'none'}><button onClick={()=>{if(sort===key)setAscending(v=>!v);else{setSort(key);setAscending(true)}}}>{label}{sort===key?(ascending?' ↑':' ↓'):''}</button></th>}
 return <section className="post-reports"><h2>{comments?'Жалобы на комментарии':'Жалобы на посты'}</h2>{error&&<div role="alert"><p>{error}</p><button className="button secondary" onClick={()=>setVersion(v=>v+1)}>Повторить</button></div>}{loading?<p role="status">Загрузка жалоб…</p>:rows.length?<div className="report-table-wrap"><table className="report-table"><thead><tr>{heading('date','Дата жалобы')}{heading('message','Сообщение')}{heading('author','Автор жалобы')}{heading('suspect','Подозреваемый')}{heading('bans','Предыдущие блокировки')}<th>Публикация</th><th>Действия</th></tr></thead><tbody>{sorted.map(row=><tr key={row.id}><td>{row.createdAt?<time dateTime={row.createdAt}>{new Date(row.createdAt).toLocaleString('ru')}</time>:'—'}</td><td>{row.message}</td><td>{row.author?<Link to={'/users/'+row.author.id}>{row.author.publicName||row.author.username}</Link>:'—'}</td><td>{row.post.author?<Link to={'/users/'+row.post.author.id}>{row.post.author.publicName||row.post.author.username}</Link>:'—'}</td><td>{row.post.author&&<BanHistory userId={row.post.author.id}/>}</td><td>{row.post.isDeleted?<span className="muted">{comments?'Комментарий удалён':'Пост удалён'}</span>:<Link className="button secondary" to={(comments?'/comments/':'/post/')+row.post.id}>{comments?'Открыть комментарий':'Открыть пост'}</Link>}</td><td><div className="report-actions"><button className="button secondary" disabled={deleting!==null||row.post.isDeleted} onClick={()=>removePost(row.post.id)}>{comments?'Удалить комментарий':'Удалить пост'}</button><>{row.post.author&&<BanAction userId={row.post.author.id} reportId={row.id} comments={comments} onDeleted={async()=>{await request((comments?'/comments/':'/posts/')+row.post.id,{token:token!,method:'DELETE'});setVersion(v=>v+1)}}/>}</></div></td></tr>)}</tbody></table></div>:!error&&<p className="muted">Жалоб пока нет.</p>}</section>
}

function ReportTabs(){const [params,setParams]=useSearchParams();return <div className="section-toolbar"><div className="filter-pills">{[['reports','Посты'],['comment-reports','Комментарии']].map(([value,label])=><button key={value} className="button secondary" aria-pressed={params.get('tab')===value} onClick={()=>setParams({tab:value})}>{label}</button>)}</div></div>}
