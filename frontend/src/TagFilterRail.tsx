import {useEffect,useState} from 'react'
import {request} from './api'
import type {Tag} from './TagPicker'

export function TagFilterRail({selected,onSelect}:{selected:string;onSelect:(id:string)=>void}) {
 const [tags,setTags]=useState<Tag[]>([])
 const [loading,setLoading]=useState(true)
 const [error,setError]=useState('')
 const [attempt,setAttempt]=useState(0)
 useEffect(()=>{const controller=new AbortController();setLoading(true);setError('');request<Tag[]>('/tags',{signal:controller.signal}).then(data=>{if(!controller.signal.aborted)setTags(data.filter(tag=>!tag.isDeleted))}).catch(e=>{if(!controller.signal.aborted)setError(e.message)}).finally(()=>{if(!controller.signal.aborted)setLoading(false)});return()=>controller.abort()},[attempt])
 return <aside className="catalog-tag-rail" aria-label="Фильтр по тегам">
  {loading?<p role="status">Загрузка тегов…</p>:error?<div role="alert"><p>{error}</p><button className="button secondary" onClick={()=>setAttempt(a=>a+1)}>Повторить загрузку тегов</button></div>:<>
   <button type="button" className="nav-item" aria-pressed={!selected} onClick={()=>onSelect('')}>Все теги</button>
   {tags.map(tag=><button type="button" className="nav-item" key={tag.id} aria-pressed={selected===String(tag.id)} onClick={()=>onSelect(selected===String(tag.id)?'':String(tag.id))}>#{tag.name}</button>)}
   {!tags.length&&<p className="muted">Тегов пока нет.</p>}
  </>}
 </aside>
}
