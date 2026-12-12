import {useEffect,useState} from 'react'
import {request} from './api'
import {useAuth} from './auth'
export function Reputation({userId}:{userId:number|null|undefined}){
 const {token}=useAuth()
 const [value,setValue]=useState<number|null>(null)
 const [error,setError]=useState(false)
 const [retry,setRetry]=useState(0)
 useEffect(()=>{
  if(userId==null)return
  let controller:AbortController|undefined
  setValue(null);setError(false)
  function refresh(){
   controller?.abort();controller=new AbortController();const current=controller
   request<{reputation:number|null}>('/users/'+userId+'/profile',{token:token||undefined,signal:current.signal})
    .then(profile=>{if(!current.signal.aborted){setValue(profile.reputation);setError(false)}})
    .catch(()=>{if(!current.signal.aborted){setError(true);setValue(null)}})
  }
  function visible(){if(document.visibilityState==='visible')refresh()}
  refresh();window.addEventListener('focus',visible);document.addEventListener('visibilitychange',visible)
  return()=>{controller?.abort();window.removeEventListener('focus',visible);document.removeEventListener('visibilitychange',visible)}
 },[userId,token,retry])
 return error?<button className="text-link" onClick={()=>setRetry(v=>v+1)} title="Повторить загрузку репутации">Повторить загрузку</button>:<strong aria-label="Репутация" aria-live="polite">{value==null?'—':value.toLocaleString('ru-RU')}</strong>
}
