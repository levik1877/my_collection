import {createContext,useContext,useEffect,useState,type ReactNode} from 'react'
import {Link} from 'react-router-dom'
import {Gavel} from 'lucide-react'
import {request} from './api'
import {useAuth} from './auth'
import {useAuctionStatus,type Auction} from './AuctionsPage'
type ListedAuction=Auction&{kind:'collections'|'items'}
const Context=createContext<ListedAuction[]>([])
export function AuctionListingsProvider({children}:{children:ReactNode}){
 const {token}=useAuth();const [rows,setRows]=useState<ListedAuction[]>([])
 useEffect(()=>{
  const controller=new AbortController();let pending=false;setRows([])
  const refresh=async()=>{if(pending)return;pending=true;try{
   const results=await Promise.allSettled((['collections','items'] as const).map(async kind=>({kind,rows:await request<Auction[]>('/auctions/'+kind,{token:token||undefined,signal:controller.signal})})))
   if(!controller.signal.aborted)setRows(previous=>results.flatMap((result,index)=>result.status==='fulfilled'?result.value.rows.map(row=>({...row,kind:result.value.kind})):previous.filter(row=>row.kind===(index===0?'collections':'items'))))
  }finally{pending=false}}
  void refresh();const timer=window.setInterval(refresh,15000);window.addEventListener('focus',refresh)
  return()=>{controller.abort();window.clearInterval(timer);window.removeEventListener('focus',refresh)}
 },[token])
 return <Context.Provider value={rows}>{children}</Context.Provider>
}
export function useObjectAuction(kind:string,id:number){
 const rows=useContext(Context);const type=kind==='COLLECTION'||kind==='collections'?'collections':'items'
 const auction=rows.filter(row=>row.kind===type&&(row.collectionId??row.itemId)===id&&['APPROVED','ACTIVE'].includes(row.status)).sort((a,b)=>b.id-a.id)[0]||null
 const status=useAuctionStatus(auction)
 return auction&&['APPROVED','ACTIVE'].includes(status||'')?{...auction,status:status!}:null
}
export function AuctionIndicator({auction,compact=false}:{auction:ListedAuction;compact?:boolean}){
 const active=auction.status==='ACTIVE';const price=active?auction.currentPrice??auction.startingPrice:auction.startingPrice
 const title=active?'Текущая ставка':'Стартовая ставка';const amount=Number(price).toLocaleString('ru-RU',{style:'currency',currency:'RUB'})
 if(compact)return <span className="sale-mark object-auction-mark" title={title+': '+amount} aria-label={'На аукционе. '+title+': '+amount}><Gavel size={20}/><span>{amount}</span></span>
 return <div className="detail-sale-price"><span className="sale-mark object-auction-mark" aria-label="На аукционе"><Gavel size={20}/></span><div><span className="muted small">{title}</span><strong className="auction-price">{amount}</strong></div><Link className="button secondary" to={'/auctions/'+auction.kind+'/'+auction.id}>Открыть аукцион</Link></div>
}
export function AuctionPriceOrSale({kind,id,children}:{kind:string;id:number;children:ReactNode}){const auction=useObjectAuction(kind,id);return auction?<AuctionIndicator auction={auction}/>:<>{children}</>}
