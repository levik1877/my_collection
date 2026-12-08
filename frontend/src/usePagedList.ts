import {useEffect, useState} from 'react'
import {request} from './api'
import {useAuth} from './auth'

export type Page<T> = {content:T[]; page:number; size:number; hasNext:boolean}

// Keep page and results tied to the query so a new filter never requests an old page.
export function usePagedList<T>(path:string, identity:(row:T)=>number) {
 const {token}=useAuth()
 const key=path+'|'+(token||'')
 const [cursor,setCursor]=useState({key,page:0})
 const page=cursor.key===key?cursor.page:0
 const [result,setResult]=useState<{key:string;rows:T[];next:boolean}>({key:'',rows:[],next:false})
 const [pending,setPending]=useState(true)
 const [error,setError]=useState('')
 const [version,setVersion]=useState(0)
 useEffect(()=>{
  const c=new AbortController();setPending(true);setError('')
  request<Page<T>>(path+(path.includes('?')?'&':'?')+'page='+page,{token:token||undefined,signal:c.signal})
   .then(data=>{
    if(c.signal.aborted)return
    if(!Array.isArray(data?.content))throw Error('Не удалось загрузить список. Попробуйте ещё раз.')
    setResult(old=>{
     const rows=page&&old.key===key?[...old.rows,...data.content]:data.content
     return {key,rows:Array.from(new Map(rows.map(row=>[identity(row),row])).values()),next:data.hasNext}
    })
   }).catch(e=>{if(!c.signal.aborted)setError(e.message)})
   .finally(()=>{if(!c.signal.aborted)setPending(false)})
  return()=>c.abort()
 },[key,page,version])
 return {rows:result.key===key?result.rows:[],next:result.key===key&&result.next,
  loading:pending, error, reload:()=>setVersion(v=>v+1),more:()=>setCursor({key,page:page+1})}
}
