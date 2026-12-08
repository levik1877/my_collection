import {useEffect,useState} from 'react'
import {Link} from 'react-router-dom'
import {UserRound} from 'lucide-react'
import {usePagedList} from './usePagedList'

type PublicProfile={userId:number;username:string;publicName:string;description:string|null;avatarUrl:string|null}
export function CollectorsPage(){
 const [search,setSearch]=useState('')
 const [query,setQuery]=useState('')
 useEffect(()=>{const timer=setTimeout(()=>setQuery(search.trim()),300);return()=>clearTimeout(timer)},[search])
 const state=usePagedList<PublicProfile>('/users/profiles?size=20&search='+encodeURIComponent(query),row=>row.userId)
 return <main id="main-content" className="catalog-page">
  <header className="section-heading"><h1>Коллекционеры</h1></header>
  <div className="section-toolbar"><input type="search" className="auto-search" aria-label="Поиск коллекционеров" placeholder="Имя или логин" value={search} onChange={e=>setSearch(e.target.value)}/></div>
  {state.rows.map(profile=><article className="community-row collector-row" key={profile.userId}>
   <span className="collector-avatar">{profile.avatarUrl?<img src={profile.avatarUrl} alt="" loading="lazy"/>:<UserRound aria-hidden="true"/>}</span>
   <div><h2><Link to={'/users/'+profile.userId}>{profile.publicName||profile.username}</Link></h2><span className="muted">@{profile.username}</span>{profile.description&&<p>{profile.description}</p>}</div>
  </article>)}
  {state.loading?<p role="status">Загрузка…</p>:state.error?<div role="alert"><p>Не удалось загрузить коллекционеров.</p><button className="button secondary" onClick={state.reload}>Повторить</button></div>:!state.rows.length?<p className="muted">{query?'Коллекционеры не найдены.':'Профилей пока нет.'}</p>:null}
  {state.next&&!state.loading&&!state.error&&<button className="button secondary" onClick={state.more}>Загрузить ещё</button>}
 </main>
}
