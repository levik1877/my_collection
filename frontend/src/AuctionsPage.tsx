import {useState} from 'react'
import {Link} from 'react-router-dom'
import {api} from './api'
import {TagFilterRail} from './TagFilterRail'
import {usePagedList} from './usePagedList'
import type {Tag} from './TagPicker'

type Auction={id:number;type:'COLLECTION'|'ITEM';objectId:number;name:string;description:string;images:{id:number;filename:string}[];tags:Tag[];startingPrice:number|string;currentPrice:number|string|null;status:string;startsAt:string;endsAt:string}
const money=(value:string|number)=>Number(value).toLocaleString('ru-RU',{style:'currency',currency:'RUB',maximumFractionDigits:2})
const statuses:Record<string,string>={SCHEDULED:'Скоро начнётся',ACTIVE:'Идут торги',ENDED:'Торги завершены',CANCELLED:'Торги отменены'}
export function AuctionsPage(){
 const [tag,setTag]=useState('')
 const state=usePagedList<Auction>('/auctions?size=20'+(tag?'&tagId='+tag:''),row=>row.id)
 return <main id="main-content" className="catalog-page catalog-detail-layout"><div className="catalog-detail-content">
  <header className="section-heading"><h1>Аукционы</h1></header>
  <div className="market-grid">{state.rows.map(lot=><article className="panel market-card sale-card" key={lot.id}>
   {lot.images?.[0]?<img className="sale-card-photo" src={api.fileUrl(lot.images[0].filename)} alt="" loading="lazy"/>:<div className="sale-card-photo sale-no-photo">Нет фотографии</div>}
   <div><p className="sale-kind">{lot.type==='COLLECTION'?'Коллекция':'Экспонат'}</p><h2><Link to={'/'+(lot.type==='COLLECTION'?'collections':'items')+'/'+lot.objectId}>{lot.name}</Link></h2>
    <p className="sale-price-label">{lot.currentPrice==null?'Стартовая цена':'Текущая цена'}</p><strong className="sale-price">{money(lot.currentPrice??lot.startingPrice)}</strong>
    {statuses[lot.status]&&<p>{statuses[lot.status]}</p>}
    <p>Начало: <time dateTime={lot.startsAt}>{new Date(lot.startsAt).toLocaleString('ru-RU')}</time></p><p>Окончание: <time dateTime={lot.endsAt}>{new Date(lot.endsAt).toLocaleString('ru-RU')}</time></p>
   </div>
  </article>)}</div>
  {state.loading?<p role="status">Загрузка…</p>:state.error?<div role="alert"><p>Не удалось загрузить аукционы.</p><button className="button secondary" onClick={state.reload}>Повторить</button></div>:!state.rows.length?<p className="muted">{tag?'По выбранному тегу аукционов нет.':'Аукционов пока нет.'}</p>:null}
  {state.next&&!state.loading&&!state.error&&<button className="button secondary" onClick={state.more}>Загрузить ещё</button>}
 </div><TagFilterRail selected={tag} onSelect={setTag}/></main>
}
