import {AuctionPriceOrSale,AuctionIndicator,useObjectAuction} from './ObjectAuction'
import {MarkdownEditor, RichText} from './MarkdownEditor'
import {TagFilterRail} from './TagFilterRail'
import { FilterDialog } from './FilterDialog'
import { SellButton } from './SalesPages'
import { TagPicker, type Tag } from './TagPicker'
import { PhotoGallery } from './PhotoGallery'
import { useEffect, useRef, useState, type FormEvent } from 'react'
import { Link, useNavigate, useParams } from 'react-router-dom'
import { RussianRuble, LockKeyhole, Plus, Pencil, Trash2, Heart, Image as ImageIcon } from 'lucide-react'
import { api, request, ApiError } from './api'
import { useAuth } from './auth'

type Entry = { id: number; ownerId: number; collectionId?: number | null; status?: string; name: string; description: string; coverFilename: string | null; coverFileId: number | null; visibility: string; tags: Tag[]; images: {id:number;filename:string}[]; likeCount:number }
export function Likes({ count, id, kind }: {count:number;id:number;kind:'collections'|'items'}) {
 const {token,account,logout}=useAuth();const key='mycollection.like:'+account?.user.id+':'+kind+':'+id
 const [liked,setLiked]=useState(false);const [total,setTotal]=useState(count||0);const [busy,setBusy]=useState(false);const [error,setError]=useState('');const pending=useRef(false)
 useEffect(()=>{try{setLiked(!!account&&sessionStorage.getItem(key)==='1')}catch{setLiked(false)}setTotal(count||0);setError('')},[key,count,account?.user.id])
 async function toggle(){if(!token||!account||pending.current)return;pending.current=true;setBusy(true);setError('');try{
 const result=await request<{id:number;likeCount:number}>('/'+kind+'/'+id+'/like',{method:liked?'DELETE':'POST',token})
 setTotal(result.likeCount);setLiked(!liked);try{sessionStorage.setItem(key,liked?'0':'1')}catch{}
 }catch(e){if(e instanceof ApiError&&e.status===401)logout();setError(e instanceof Error?e.message:'Не удалось сохранить лайк.')}finally{pending.current=false;setBusy(false)}}
 return <span><button className="catalog-likes" disabled={busy||!token||!account} title={!token?'Войдите, чтобы поставить лайк':liked?'Убрать лайк':'Нравится'} aria-pressed={liked} aria-label={'Лайки: '+total} onClick={toggle}><Heart size={18} fill={liked?'currentColor':'none'}/>{total}</button>{error&&<span className="field-error" role="alert">{error}</span>}</span>
}
function Tags({tags}: {tags:Tag[]}) { return <div className="catalog-tags">{tags?.map(tag => <span key={tag.id}>#{tag.name}</span>)}</div> }
function TagRail({tags}:{tags:Tag[]}) {
 return tags?.length?<aside className="catalog-tag-rail" aria-label="Теги">{tags.map(tag=><span className="nav-item" key={tag.id}>#{tag.name}</span>)}</aside>:null
}
function CollectionOwner({id}:{id:number}) {
 const [owner,setOwner]=useState<{publicName?:string;username:string;avatarUrl?:string}|null>(null)
 const [error,setError]=useState('');const [retry,setRetry]=useState(0)
 useEffect(()=>{const c=new AbortController();setOwner(null);setError('');request<{publicName?:string;username:string;avatarUrl?:string}>('/users/'+id+'/profile',{signal:c.signal}).then(value=>{if(!c.signal.aborted)setOwner(value)}).catch(e=>{if(!c.signal.aborted)setError(e.message)});return()=>c.abort()},[id,retry])
 if(error)return <div role="alert">{error}<button className="button subtle" onClick={()=>setRetry(value=>value+1)}>Повторить</button></div>
 if(!owner)return <p className="muted" role="status">Загружаем владельца…</p>
 const name=owner.publicName||owner.username
 return <div className="catalog-owner-section"><Link className="discussion-meta collection-owner" to={'/users/'+id}><span className="discussion-avatar">{owner.avatarUrl?<img src={owner.avatarUrl} alt=""/>:name.slice(0,2)}</span><span>{name}</span></Link></div>
}
function Editor({ value, collectionId, done, cancel, revealKey }: {value?:Entry;collectionId?:number;done:()=>void;cancel:()=>void;revealKey?:object|number}) {
 const formRef=useRef<HTMLFormElement>(null)
 useEffect(()=>{
  if(revealKey===undefined||!formRef.current)return
  formRef.current.focus({preventScroll:true})
  formRef.current.scrollIntoView({block:'start',behavior:window.matchMedia?.('(prefers-reduced-motion: reduce)').matches?'instant':'smooth'})
 },[revealKey])
 const [existingImages,setExistingImages]=useState(value?.images||[])
 const {token}=useAuth(); const [busy,setBusy]=useState(false);const [error,setError]=useState('');const [tagBusy,setTagBusy]=useState(false); const [selected,setSelected]=useState<Tag[]>(value?.tags||[])
 async function save(e:FormEvent<HTMLFormElement>) {e.preventDefault();if(!token||tagBusy)return;const data=new FormData(e.currentTarget);setBusy(true);setError('');try {
 const files=data.getAll('images').filter((file):file is File=>file instanceof File && file.size>0);const ids:number[]=[];
 for(const file of files) {if(!['image/png','image/jpeg'].includes(file.type)||file.size>10*1024*1024)throw Error('Выберите JPG или PNG до 10 МБ.');ids.push((await api.uploadImage(token,file)).id)}
 const body={name:String(data.get('name')).trim(),description:String(data.get('description')),visibility:String(data.get('visibility')),tagIds:selected.map(tag=>tag.id),...(collectionId?{collectionId,imageIds:[...existingImages.map(image=>image.id),...ids]}:{coverFileId:ids[0]||value?.coverFileId||null})};
 await request(`/${collectionId?'items':'collections'}${value?'/'+value.id:''}`,{method:value?'PATCH':'POST',token,body});done()
 }catch(err){setError(err instanceof Error?err.message:'Не удалось сохранить.')}finally{setBusy(false)}}
 return <form ref={formRef} id={collectionId?'item-editor':'collection-editor'} tabIndex={-1} className="panel catalog-editor catalog-editor-anchor" onSubmit={save}><h2>{value?'Редактирование':collectionId?'Новый экспонат':'Новая коллекция'}</h2><fieldset disabled={busy}><label className="field"><span>Название</span><input name="name" required maxLength={255} defaultValue={value?.name}/></label><MarkdownEditor name="description" defaultValue={value?.description}/><label className="field"><span>Видимость</span><select name="visibility" defaultValue={value?.visibility||'PUBLIC'}><option value="PUBLIC">Для всех</option><option value="PRIVATE">Только мне</option></select></label><label className="field"><span>{collectionId?'Добавить фотографии':'Обложка'}</span><input name="images" type="file" multiple={!!collectionId} accept="image/png,image/jpeg"/></label>{collectionId&&value&&<section className="field" aria-label="Изменить фотографии"><span>Изменить фотографии</span>{existingImages.length?<div className="catalog-items">{existingImages.map((photo,index)=><div className="panel item-card" key={photo.id}><div className="item-cover"><PhotoGallery photos={[{src:api.fileUrl(photo.filename),alt:`${value.name} — фото ${index+1}`} ]}/><div className="item-edit heading-with-action"><button type="button" className="button secondary" aria-label={`Удалить фото ${index+1}`} title="Удалить фотографию" onClick={()=>setExistingImages(images=>images.filter(image=>image.id!==photo.id))}><Trash2 size={20} strokeWidth={2} aria-hidden="true"/></button></div></div></div>)}</div>:<p className="muted">Добавленных фотографий нет.</p>}</section>}<TagPicker generationType={collectionId?'ITEM':'COLLECTION'} value={selected} onChange={setSelected} token={token} onBusy={setTagBusy}/><button className="button primary" disabled={tagBusy}>{busy?'Сохраняем…':'Сохранить'}</button><button type="button" className="button subtle" onClick={cancel}>Отмена</button></fieldset>{error&&<p role="alert" className="form-error">{error}</p>}</form>
}
export function CollectionsPage({ownerId,publicOnly=false}: {ownerId?:number;publicOnly?:boolean}) {
 const {token,account}=useAuth();const [entries,setEntries]=useState<Entry[]>([]);const [loading,setLoading]=useState(true);const [error,setError]=useState('');const [version,setVersion]=useState(0);const [creating,setCreating]=useState(false);const [search,setSearch]=useState('');const [sort,setSort]=useState('name');const [tag,setTag]=useState('')
 useEffect(()=>{const c=new AbortController();setLoading(true);setError('');request<Entry[]>(ownerId ? (!publicOnly&&account?.user.id===ownerId?'/collections/me':'/collections/user/'+ownerId) : '/collections',{token:token||undefined,signal:c.signal}).then(data=>{if(!c.signal.aborted)setEntries(data)}).catch(e=>{if(!c.signal.aborted)setError(e.message)}).finally(()=>{if(!c.signal.aborted)setLoading(false)});return()=>c.abort()},[ownerId,token,version,publicOnly,account?.user.id]);
 const visible=entries.filter(entry=>(!publicOnly||entry.visibility==='PUBLIC')&&(!tag||entry.tags?.some(t=>String(t.id)===tag))&&(entry.name+' '+entry.description).toLocaleLowerCase().includes(search.toLocaleLowerCase())).sort((a,b)=>sort==='likes'?b.likeCount-a.likeCount:a.name.localeCompare(b.name));
 const Root=ownerId?'section':'main';return <Root id={ownerId?undefined:'main-content'} className={ownerId?"catalog-page":"catalog-page catalog-detail-layout"}><div className="catalog-detail-content"><header className="section-heading heading-with-action">{ownerId?<h2>Коллекции</h2>:<h1>Коллекции</h1>}{token&&ownerId&&account?.user.id===ownerId&&<button className="button primary" onClick={()=>setCreating(true)} aria-label="Добавить коллекцию"><Plus size={20} strokeWidth={2} aria-hidden="true"/></button>}</header><div className="section-toolbar"><input className="auto-search" placeholder="Поиск коллекций" aria-label="Поиск коллекций" value={search} onChange={e=>setSearch(e.target.value)}/><FilterDialog><select aria-label="Тег коллекции" value={tag} onChange={e=>setTag(e.target.value)}><option value="">Все теги</option>{tag&&!entries.some(entry=>entry.tags?.some(item=>String(item.id)===tag))&&<option value={tag}>Выбранный тег</option>}{Array.from(new Map(entries.flatMap(e=>e.tags||[]).map(t=>[String(t.id),t.name])).entries()).map(([id,name])=><option key={id} value={id}>{name}</option>)}</select><select aria-label="Сортировка коллекций" value={sort} onChange={e=>setSort(e.target.value)}><option value="name">По названию</option><option value="likes">По лайкам</option></select></FilterDialog></div>{creating&&<Editor cancel={()=>setCreating(false)} done={()=>{setCreating(false);setVersion(v=>v+1)}}/>}{loading?<p role="status" className="muted">Загружаем коллекции…</p>:error?<div role="alert" className="load-error"><p>{error}</p><button className="button secondary" onClick={()=>setVersion(v=>v+1)}>Повторить</button></div>:visible.length?visible.map(entry=><article key={entry.id} className="panel collection-row collection-preview-row"><div className="collection-cover"><SaleMark kind="COLLECTION" id={entry.id}/>{entry.coverFilename?<PhotoGallery photos={[{src:api.fileUrl(entry.coverFilename),alt:entry.name}]}/>:<ImageIcon size={34}/>}</div><div className="collection-summary"><div className="collection-info"><h2><Link to={'/collections/'+entry.id}>{entry.name}</Link>{entry.visibility==='PRIVATE'&&<LockKeyhole size={16} aria-label="Приватная коллекция"/>}</h2><Tags tags={entry.tags}/><span className="collection-ownership"><Likes count={entry.likeCount} id={entry.id} kind="collections"/>{account?.user.id===entry.ownerId&&<span className="muted small">Ваша коллекция</span>}</span></div><CollectionPreview id={entry.id} ownerId={entry.ownerId}/></div></article>):<p className="muted">{tag||search?'По выбранным условиям коллекций нет.':'Коллекций нет.'}</p>}</div>{!ownerId&&<TagFilterRail selected={tag} onSelect={setTag}/>}</Root>
}
export function CollectionDetail() {
 const navigate=useNavigate();const [deleting,setDeleting]=useState(false);const [deleteError,setDeleteError]=useState('')
 async function deleteCollection(){if(!token||!entry||deleting||!window.confirm('Удалить коллекцию?'))return;setDeleting(true);setDeleteError('');try{await request('/collections/'+entry.id,{token,method:'DELETE'});navigate('/collections')}catch(e){setDeleteError(e instanceof Error?e.message:'Не удалось удалить коллекцию.')}finally{setDeleting(false)}}

 const {id}=useParams();const {token,account}=useAuth();const [entry,setEntry]=useState<Entry|null>(null);const [items,setItems]=useState<Entry[]>([]);const [error,setError]=useState('');const [loading,setLoading]=useState(true);const [version,setVersion]=useState(0);const [editor,setEditor]=useState<{kind:'collection'|'item';value?:Entry}|null>(null)
 useEffect(()=>{const c=new AbortController();setLoading(true);setError('');request<Entry>('/collections/'+id,{token:token||undefined,signal:c.signal}).then(async list=>{const children=await request<Entry[]>(token&&account?.user.id===list.ownerId?'/items/me':'/items/user/'+list.ownerId,{token:token||undefined,signal:c.signal});if(!c.signal.aborted){setEntry(list);setItems(children.filter(item=>String(item.collectionId)===id&&(item.visibility==='PUBLIC'||!!token&&item.ownerId===account?.user.id)))}}).catch(e=>{if(!c.signal.aborted)setError(e.message)}).finally(()=>{if(!c.signal.aborted)setLoading(false)});return()=>c.abort()},[id,token,version,account?.user.id]);
 if(loading)return <p role="status" className="muted page-status">Загружаем коллекцию…</p>;if(error)return <div role="alert" className="load-error page-status">{error}<button className="button secondary" onClick={()=>setVersion(v=>v+1)}>Повторить</button></div>;if(!entry)return <p>Коллекция не найдена.</p>;const own=account?.user.id===entry.ownerId;
 return <main id="main-content" className="catalog-page catalog-detail-layout"><div className="catalog-detail-content"><Link className="back-link" to="/collections">Все коллекции</Link>{entry.coverFilename&&<PhotoGallery className="catalog-hero" photos={[{src:api.fileUrl(entry.coverFilename),alt:entry.name}]}/>}<div className="profile-heading"><div className="heading-with-action"><h1>{entry.name}</h1>{own&&<button className="button secondary" onClick={()=>setEditor({kind:'collection',value:entry})} aria-label="Редактировать коллекцию" title="Редактировать коллекцию"><Pencil size={20} strokeWidth={2} aria-hidden="true"/></button>}{own&&<button className="button secondary" disabled={deleting} onClick={deleteCollection} aria-label="Удалить коллекцию" title="Удалить коллекцию"><Trash2 size={20} strokeWidth={2} aria-hidden="true"/></button>}</div><span className="collection-ownership">{own&&<span className="muted small">Ваша коллекция</span>}<Likes count={entry.likeCount} id={entry.id} kind="collections"/></span></div>{deleteError&&<p role="alert">{deleteError}</p>}<AuctionPriceOrSale kind="collections" id={entry.id}>{own?<SellButton key={entry.id} kind="collections" id={entry.id} showPrice/>:<PublicSalePrice key={entry.id} kind="COLLECTION" id={entry.id}/>}</AuctionPriceOrSale><div className="catalog-description-section"><RichText text={entry.description}/></div><CollectionOwner key={entry.ownerId} id={entry.ownerId}/> {editor&&<Editor revealKey={editor} key={editor.kind+editor.value?.id} value={editor.value} collectionId={editor.kind==='item'?entry.id:undefined} cancel={()=>setEditor(null)} done={()=>{setEditor(null);setVersion(v=>v+1)}}/>}<header className="items-heading heading-with-action"><h2>Экспонаты</h2>{own&&<button className="button primary" onClick={()=>setEditor({kind:'item'})} aria-label="Добавить экспонат"><Plus size={20} strokeWidth={2} aria-hidden="true"/></button>}</header><div className="catalog-items">{items.map(item=><article className="panel item-card" key={item.id}><div className="item-cover"><SaleMark kind="ITEM" id={item.id}/>{item.images?.length?<PhotoGallery photos={item.images.map(photo=>({src:api.fileUrl(photo.filename),alt:item.name}))}/>:<ImageIcon size={40}/ >}{own&&<div className="item-edit heading-with-action"><button className="button secondary" onClick={()=>setEditor({kind:'item',value:item})} aria-label="Редактировать экспонат" title="Редактировать экспонат"><Pencil size={20} strokeWidth={2} aria-hidden="true"/></button></div>}</div><h3><Link title={item.name} to={"/collections/"+entry.id+"/items/"+item.id}>{item.name}</Link>{item.visibility==='PRIVATE'&&<LockKeyhole size={16} aria-label="Приватный экспонат"/>}</h3><RichText text={item.description}/><Tags tags={item.tags}/><div className="collection-actions"><Likes count={item.likeCount} id={item.id} kind="items"/></div></article>)}</div>{!items.length&&<p className="muted">Экспонатов нет.</p>}</div><TagRail tags={entry.tags}/></main>
}
export function ItemDetail() {
  const navigate = useNavigate()
  const [deleting, setDeleting] = useState(false)
  const [deleteError, setDeleteError] = useState('')
  async function deleteItem() {
    if (!token || !entry || deleting || !window.confirm('Удалить экспонат?')) return
    setDeleting(true); setDeleteError('')
    try { await request('/items/' + entry.id, { token, method: 'DELETE' }); navigate('/collections/' + (entry.collectionId ?? collectionId)) }
    catch (error) { setDeleteError(error instanceof Error ? error.message : 'Не удалось удалить экспонат.') }
    finally { setDeleting(false) }
  }

  const { collectionId, itemId } = useParams()
  const { token, account } = useAuth()
  const [entry, setEntry] = useState<Entry | null>(null)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [version, setVersion] = useState(0)
  const [editing, setEditing] = useState(false)
  const [editRequest,setEditRequest]=useState(0)
  useEffect(() => {
    const controller = new AbortController()
    setLoading(true); setError(''); setEditing(false)
    request<Entry>(`/items/${itemId}`, { token: token || undefined, signal: controller.signal })
      .then(item => { if (!controller.signal.aborted) setEntry(item.visibility==='PUBLIC'||!!token&&item.ownerId===account?.user.id?item:null) })
      .catch(error => { if (!controller.signal.aborted) { if (error instanceof ApiError && error.status === 404) setEntry(null); else setError(error.message) } })
      .finally(() => { if (!controller.signal.aborted) setLoading(false) })
    return () => controller.abort()
  }, [collectionId, itemId, token, version, account?.user.id])
  return <main className="catalog-page catalog-detail-layout" id="main-content"><div className="catalog-detail-content">
    <Link className="back-link" to={entry?.collectionId||collectionId ? '/collections/' + (entry?.collectionId ?? collectionId) : '/collections'}>К коллекции</Link>
    {loading ? <p role="status">Загружаем экспонат…</p> : error ? <div role="alert"><p>{error}</p><button className="button secondary" onClick={() => setVersion(v => v + 1)}>Повторить</button></div> : !entry ? <p>Экспонат не найден или недоступен.</p> : <>
      {entry.images?.length ? <PhotoGallery key={entry.id} className="item-gallery" carousel photos={entry.images.map(photo => ({ src: api.fileUrl(photo.filename), alt: entry.name }))}/> : <div className="item-no-photo"><ImageIcon size={48}/><span>Нет фотографий</span></div>}
      <div className="profile-heading"><div className="heading-with-action"><h1>{entry.name}</h1>{account?.user.id === entry.ownerId && <><button className="button secondary" onClick={() => {setEditing(true);setEditRequest(n=>n+1)}} aria-label="Редактировать экспонат" title="Редактировать экспонат"><Pencil size={20} strokeWidth={2} aria-hidden="true"/></button><button className="button secondary" disabled={deleting} onClick={deleteItem} aria-label="Удалить экспонат" title="Удалить экспонат"><Trash2 size={20} strokeWidth={2} aria-hidden="true"/></button></>}</div><Likes count={entry.likeCount} id={entry.id} kind="items"/></div>
      {deleteError && <p role="alert">{deleteError}</p>}
      <AuctionPriceOrSale kind="items" id={entry.id}>{account?.user.id === entry.ownerId ? <SellButton key={entry.id} kind="items" id={entry.id} showPrice/> : <PublicSalePrice key={entry.id} kind="ITEM" id={entry.id}/>}</AuctionPriceOrSale>
      <div className="catalog-description-section"><RichText text={entry.description}/></div><CollectionOwner key={entry.ownerId} id={entry.ownerId}/>
      {editing && <Editor revealKey={editRequest} value={entry} collectionId={entry.collectionId ?? Number(collectionId)} cancel={() => setEditing(false)} done={() => { setEditing(false); setVersion(v => v + 1) }}/>}</>}
  </div>{!loading&&!error&&entry&&<TagRail tags={entry.tags}/>}</main>
}

function CollectionPreview({id,ownerId}:{id:number;ownerId:number}) {
 const {token,account}=useAuth()
 const [items,setItems]=useState<Entry[]>([])
 const rail=useRef<HTMLDivElement>(null)
 useEffect(()=>{const c=new AbortController();request<Entry[]>(token&&account?.user.id===ownerId?'/items/me':'/items/user/'+ownerId,{token:token||undefined,signal:c.signal}).then(data=>{if(!c.signal.aborted)setItems(data.filter(item=>item.collectionId===id&&(item.visibility==='PUBLIC'||!!token&&item.ownerId===account?.user.id)))}).catch(()=>{});return()=>c.abort()},[id,token,ownerId,account?.user.id])
 useEffect(()=>{
  const element=rail.current
  if(!element)return
  function wheel(event:WheelEvent){
   if(event.ctrlKey||!element)return
   const delta=Math.abs(event.deltaX)>Math.abs(event.deltaY)?event.deltaX:event.deltaY
   const distance=delta*(event.deltaMode===1?20:event.deltaMode===2?element.clientWidth:1)
   const max=element.scrollWidth-element.clientWidth
   if(max<=0||(distance>0&&element.scrollLeft>=max-1)||(distance<0&&element.scrollLeft<=1))return
   event.preventDefault()
   element.scrollLeft+=distance
  }
  element.addEventListener('wheel',wheel,{passive:false})
  return()=>element.removeEventListener('wheel',wheel)
 },[])
 return <div ref={rail} className="collection-miniatures" role="region" aria-label="Экспонаты коллекции" tabIndex={items.length?0:undefined} onKeyDown={event=>{if(event.target!==event.currentTarget)return;if(event.key==='ArrowRight'||event.key==='ArrowLeft'){event.preventDefault();event.currentTarget.scrollLeft+=event.key==='ArrowRight'?88:-88}}}>
  {items.map(item=><Link key={item.id} to={'/collections/'+id+'/items/'+item.id} title={item.name} aria-label={item.name}>{item.images?.[0]?<img src={api.fileUrl(item.images[0].filename)} alt="" loading="lazy"/>:<ImageIcon size={28}/>}</Link>)}
 </div>
}


export function SaleMark({kind,id}:{kind:string;id:number}) {
 const auction=useObjectAuction(kind,id)
 const [sold,setSold]=useState(false)
 useEffect(()=>{const c=new AbortController();request<{type:string;objectId:number}[]>('/sales',{signal:c.signal}).then(rows=>{if(!c.signal.aborted)setSold(rows.some(row=>row.type===kind&&row.objectId===id))}).catch(()=>{});return()=>c.abort()},[kind,id])
 return auction?<AuctionIndicator auction={auction} compact/>:sold?<span className="sale-mark" title="Продаётся" aria-label="Продаётся"><RussianRuble size={20}/></span>:null
}

function PublicSalePrice({kind,id}:{kind:'COLLECTION'|'ITEM';id:number}) {
 const [price,setPrice]=useState<string|number|null>(null)
 const [error,setError]=useState(false)
 const [retry,setRetry]=useState(0)
 useEffect(()=>{const c=new AbortController();setPrice(null);setError(false);request<{type:string;objectId:number;price:string|number}[]>('/sales',{signal:c.signal}).then(rows=>{if(!c.signal.aborted)setPrice(rows.find(row=>row.type===kind&&row.objectId===id)?.price??null)}).catch(()=>{if(!c.signal.aborted)setError(true)});return()=>c.abort()},[kind,id,retry])
 if(error)return <div role="alert" className="muted">Не удалось загрузить информацию о продаже. <button className="button subtle" onClick={()=>setRetry(v=>v+1)}>Повторить</button></div>
 return price!==null?<div className="detail-sale-price"><span className="sale-mark" aria-label="Продаётся"><RussianRuble size={20}/></span><strong className="sale-price" aria-label="Цена продажи">{Number(price).toLocaleString('ru-RU',{style:'currency',currency:'RUB',maximumFractionDigits:2})}</strong></div>:null
}
