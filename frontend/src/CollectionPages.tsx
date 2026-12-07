import { SellButton } from './SalesPages'
import { TagPicker, type Tag } from './TagPicker'
import { PhotoGallery } from './PhotoGallery'
import { useEffect, useRef, useState, type FormEvent } from 'react'
import { Link, useParams } from 'react-router-dom'
import { Plus, Heart, Image as ImageIcon } from 'lucide-react'
import { api, request, ApiError } from './api'
import { useAuth } from './auth'

type Entry = { id: number; ownerId: number; collectionId?: number | null; status?: string; name: string; description: string; coverFilename: string | null; coverFileId: number | null; visibility: string; tags: Tag[]; images: {id:number;filename:string}[]; likeCount:number }
function Likes({ count, id, kind }: {count:number;id:number;kind:'collections'|'items'}) {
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
function Editor({ value, collectionId, done, cancel }: {value?:Entry;collectionId?:number;done:()=>void;cancel:()=>void}) {
 const {token}=useAuth(); const [busy,setBusy]=useState(false);const [error,setError]=useState('');const [tagBusy,setTagBusy]=useState(false); const [selected,setSelected]=useState<Tag[]>(value?.tags||[])
 async function save(e:FormEvent<HTMLFormElement>) {e.preventDefault();if(!token||tagBusy)return;const data=new FormData(e.currentTarget);setBusy(true);setError('');try {
 const files=data.getAll('images').filter((file):file is File=>file instanceof File && file.size>0);const ids:number[]=[];
 for(const file of files) {if(!['image/png','image/jpeg'].includes(file.type)||file.size>10*1024*1024)throw Error('Выберите JPG или PNG до 10 МБ.');ids.push((await api.uploadImage(token,file)).id)}
 const body={name:String(data.get('name')).trim(),description:String(data.get('description')),visibility:String(data.get('visibility')),tagIds:selected.map(tag=>tag.id),...(collectionId?{collectionId,imageIds:[...(value?.images?.map(i=>i.id)||[]),...ids]}:{coverFileId:ids[0]||value?.coverFileId||null})};
 await request(`/${collectionId?'items':'collections'}${value?'/'+value.id:''}`,{method:value?'PATCH':'POST',token,body});done()
 }catch(err){setError(err instanceof Error?err.message:'Не удалось сохранить.')}finally{setBusy(false)}}
 return <form className="panel catalog-editor" onSubmit={save}><h2>{value?'Редактирование':collectionId?'Новый экспонат':'Новая коллекция'}</h2><fieldset disabled={busy}><label className="field"><span>Название</span><input name="name" required maxLength={255} defaultValue={value?.name}/></label><label className="field"><span>Описание</span><textarea name="description" rows={5} defaultValue={value?.description}/></label><label className="field"><span>Видимость</span><select name="visibility" defaultValue={value?.visibility||'PUBLIC'}><option value="PUBLIC">Для всех</option><option value="PRIVATE">Только мне</option></select></label><label className="field"><span>{collectionId?'Добавить фотографии':'Обложка'}</span><input name="images" type="file" multiple={!!collectionId} accept="image/png,image/jpeg"/></label><TagPicker value={selected} onChange={setSelected} token={token} onBusy={setTagBusy}/><button className="button primary" disabled={tagBusy}>{busy?'Сохраняем…':'Сохранить'}</button><button type="button" className="button subtle" onClick={cancel}>Отмена</button></fieldset>{error&&<p role="alert" className="form-error">{error}</p>}</form>
}
export function CollectionsPage({ownerId}: {ownerId?:number}) {
 const {token,account}=useAuth();const [entries,setEntries]=useState<Entry[]>([]);const [loading,setLoading]=useState(true);const [error,setError]=useState('');const [version,setVersion]=useState(0);const [creating,setCreating]=useState(false);const [search,setSearch]=useState('');const [sort,setSort]=useState('name');const [tag,setTag]=useState('')
 useEffect(()=>{const c=new AbortController();setLoading(true);setError('');request<Entry[]>(`/collections${ownerId?'?ownerId='+ownerId:''}`,{token:token||undefined,signal:c.signal}).then(setEntries).catch(e=>{if(!c.signal.aborted)setError(e.message)}).finally(()=>{if(!c.signal.aborted)setLoading(false)});return()=>c.abort()},[ownerId,token,version]);
 return <section className="catalog-page"><header className="section-heading heading-with-action">{ownerId?<h2>Коллекции</h2>:<h1>Коллекции</h1>}{token&&ownerId&&account?.user.id===ownerId&&<button className="button primary" onClick={()=>setCreating(true)} aria-label="Добавить коллекцию"><Plus size={20} strokeWidth={2} aria-hidden="true"/></button>}</header><div className="section-toolbar"><input className="auto-search" placeholder="Поиск коллекций" aria-label="Поиск коллекций" value={search} onChange={e=>setSearch(e.target.value)}/><select aria-label="Тег коллекции" value={tag} onChange={e=>setTag(e.target.value)}><option value="">Все теги</option>{Array.from(new Map(entries.flatMap(e=>e.tags||[]).map(t=>[String(t.id),t.name])).entries()).map(([id,name])=><option key={id} value={id}>{name}</option>)}</select><select aria-label="Сортировка коллекций" value={sort} onChange={e=>setSort(e.target.value)}><option value="name">По названию</option><option value="likes">По лайкам</option></select></div>{creating&&<Editor cancel={()=>setCreating(false)} done={()=>{setCreating(false);setVersion(v=>v+1)}}/>}{loading?<p role="status">Загружаем коллекции…</p>:error?<div role="alert"><p>{error}</p><button className="button secondary" onClick={()=>setVersion(v=>v+1)}>Повторить</button></div>:entries.length?entries.filter(entry=>(!tag||entry.tags?.some(t=>String(t.id)===tag))&&(entry.name+' '+entry.description).toLocaleLowerCase().includes(search.toLocaleLowerCase())).sort((a,b)=>sort==='likes'?b.likeCount-a.likeCount:a.name.localeCompare(b.name)).map(entry=><article key={entry.id} className="panel collection-row collection-preview-row"><div className="collection-cover">{entry.coverFilename?<PhotoGallery photos={[{src:api.fileUrl(entry.coverFilename),alt:entry.name}]}/>:<ImageIcon size={34}/>}</div><div className="collection-summary"><div className="collection-info"><h2><Link to={'/collections/'+entry.id}>{entry.name}</Link></h2><Tags tags={entry.tags}/><Likes count={entry.likeCount} id={entry.id} kind="collections"/></div><CollectionPreview id={entry.id}/></div></article>):<p className="muted">Коллекций нет.</p>}</section>
}
export function CollectionDetail() {
 const {id}=useParams();const {token,account}=useAuth();const [entry,setEntry]=useState<Entry|null>(null);const [items,setItems]=useState<Entry[]>([]);const [error,setError]=useState('');const [loading,setLoading]=useState(true);const [version,setVersion]=useState(0);const [editor,setEditor]=useState<{kind:'collection'|'item';value?:Entry}|null>(null)
 useEffect(()=>{const c=new AbortController();setLoading(true);setError('');Promise.all([request<Entry>('/collections/'+id,{token:token||undefined,signal:c.signal}),request<Entry[]>(`/collections/${id}/items`,{token:token||undefined,signal:c.signal})]).then(([list,children])=>{setEntry(list);setItems(children)}).catch(e=>{if(!c.signal.aborted)setError(e.message)}).finally(()=>{if(!c.signal.aborted)setLoading(false)});return()=>c.abort()},[id,token,version]);
 if(loading)return <p role="status">Загружаем коллекцию…</p>;if(error)return <div role="alert">{error}<button className="button secondary" onClick={()=>setVersion(v=>v+1)}>Повторить</button></div>;if(!entry)return <p>Коллекция не найдена.</p>;const own=account?.user.id===entry.ownerId;
 return <main className="catalog-page"><Link className="back-link" to="/collections">Все коллекции</Link>{entry.coverFilename&&<PhotoGallery className="catalog-hero" photos={[{src:api.fileUrl(entry.coverFilename),alt:entry.name}]}/>}<div className="profile-heading"><h1>{entry.name}</h1><Likes count={entry.likeCount} id={entry.id} kind="collections"/></div><p className="catalog-description">{entry.description}</p><Tags tags={entry.tags}/>{own&&<SellButton kind="collections" id={entry.id}/>} {own&&<div className="collection-actions"><button className="button secondary" onClick={()=>setEditor({kind:'collection',value:entry})}>Редактировать коллекцию</button><button className="button primary" onClick={()=>setEditor({kind:'item'})}>Добавить экспонат</button></div>}{editor&&<Editor key={editor.kind+editor.value?.id} value={editor.value} collectionId={editor.kind==='item'?entry.id:undefined} cancel={()=>setEditor(null)} done={()=>{setEditor(null);setVersion(v=>v+1)}}/>}<h2>Экспонаты</h2><div className="catalog-items">{items.map(item=><article className="panel item-card" key={item.id}><div className="item-cover">{item.images?.length?<PhotoGallery photos={item.images.map(photo=>({src:api.fileUrl(photo.filename),alt:item.name}))}/>:<ImageIcon size={40}/>}</div><h3><Link to={"/collections/"+entry.id+"/items/"+item.id}>{item.name}</Link></h3><p>{item.description}</p><Tags tags={item.tags}/><div className="collection-actions"><Link className="text-link" to={"/collections/"+entry.id+"/items/"+item.id}>Подробнее</Link><Likes count={item.likeCount} id={item.id} kind="items"/>{own&&<button className="text-link" onClick={()=>setEditor({kind:'item',value:item})}>Редактировать</button>}</div></article>)}</div>{!items.length&&<p className="muted">Экспонатов нет.</p>}</main>
}
export function ItemDetail() {
  const { collectionId, itemId } = useParams()
  const { token, account } = useAuth()
  const [entry, setEntry] = useState<Entry | null>(null)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [version, setVersion] = useState(0)
  const [editing, setEditing] = useState(false)
  useEffect(() => {
    const controller = new AbortController()
    setLoading(true); setError(''); setEditing(false)
    request<Entry>(`/items/${itemId}`, { token: token || undefined, signal: controller.signal })
      .then(item => { if (!controller.signal.aborted) setEntry(item) })
      .catch(error => { if (!controller.signal.aborted) { if (error instanceof ApiError && error.status === 404) setEntry(null); else setError(error.message) } })
      .finally(() => { if (!controller.signal.aborted) setLoading(false) })
    return () => controller.abort()
  }, [collectionId, itemId, token, version])
  return <main className="catalog-page" id="main-content">
    <Link className="back-link" to={'/collections/' + (entry?.collectionId ?? collectionId)}>К коллекции</Link>
    {loading ? <p role="status">Загружаем экспонат…</p> : error ? <div role="alert"><p>{error}</p><button className="button secondary" onClick={() => setVersion(v => v + 1)}>Повторить</button></div> : !entry ? <p>Экспонат не найден или недоступен.</p> : <>
      <div className="profile-heading"><h1>{entry.name}</h1><Likes count={entry.likeCount} id={entry.id} kind="items"/></div>
      {entry.images?.length ? <PhotoGallery key={entry.id} className="item-gallery" carousel photos={entry.images.map(photo => ({ src: api.fileUrl(photo.filename), alt: entry.name }))}/> : <div className="item-no-photo"><ImageIcon size={48}/><span>Нет фотографий</span></div>}
      <p className="catalog-description">{entry.description}</p><Tags tags={entry.tags}/>
      {account?.user.id === entry.ownerId && <SellButton kind="items" id={entry.id}/>} {account?.user.id === entry.ownerId && <div className="collection-actions"><button className="button secondary" onClick={() => setEditing(true)}>Редактировать экспонат</button></div>}
      {editing && <Editor value={entry} collectionId={entry.collectionId ?? Number(collectionId)} cancel={() => setEditing(false)} done={() => { setEditing(false); setVersion(v => v + 1) }}/>}</>}
  </main>
}

function CollectionPreview({id}:{id:number}) {
 const {token}=useAuth()
 const [items,setItems]=useState<Entry[]>([])
 const rail=useRef<HTMLDivElement>(null)
 useEffect(()=>{const c=new AbortController();request<Entry[]>('/collections/'+id+'/items',{token:token||undefined,signal:c.signal}).then(data=>{if(!c.signal.aborted)setItems(data)}).catch(()=>{});return()=>c.abort()},[id,token])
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
