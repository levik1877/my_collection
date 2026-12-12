import {render,screen,act} from '@testing-library/react'
import {MemoryRouter} from 'react-router-dom'
import {it,expect,vi} from 'vitest'
import {AuthProvider} from '../auth'
import {AuctionListingsProvider,AuctionPriceOrSale,useObjectAuction,AuctionIndicator} from '../ObjectAuction'
function Badge(){const auction=useObjectAuction('ITEM',3);return auction?<AuctionIndicator auction={auction} compact/>:null}
it('shows starting price before the auction, current price during it, and removes the mark at the end',async()=>{
 vi.useFakeTimers();vi.setSystemTime(new Date('2030-01-01T10:00:00Z'));
 vi.stubGlobal('fetch',vi.fn(async(url:string)=>new Response(JSON.stringify(url==='/api/auctions/items'?[{id:7,itemId:3,status:'APPROVED',startingPrice:100,currentPrice:150,startsAt:'2030-01-01T10:00:02Z',endsAt:'2030-01-01T10:00:04Z',bids:[]}]:[]))));
 try{render(<MemoryRouter><AuthProvider><AuctionListingsProvider><Badge/><AuctionPriceOrSale kind="items" id={3}><span>Обычная продажа</span></AuctionPriceOrSale></AuctionListingsProvider></AuthProvider></MemoryRouter>);
 await act(async()=>{await vi.advanceTimersByTimeAsync(0)});
 expect(screen.getByText('Стартовая ставка')).toBeTruthy();expect(screen.getByLabelText(/На аукционе. Стартовая ставка: 100/)).toBeTruthy();expect(screen.queryByText('Обычная продажа')).toBeNull();
 await act(async()=>{await vi.advanceTimersByTimeAsync(2002)});
 expect(screen.getByText('Текущая ставка')).toBeTruthy();expect(screen.getByLabelText(/На аукционе. Текущая ставка: 150/)).toBeTruthy();expect(screen.getByRole('link',{name:'Открыть аукцион'}).getAttribute('href')).toBe('/auctions/items/7');
 await act(async()=>{await vi.advanceTimersByTimeAsync(2000)});
 expect(screen.queryByLabelText(/На аукционе/)).toBeNull();expect(screen.getByText('Обычная продажа')).toBeTruthy();
 }finally{vi.useRealTimers()}
})
it('does not present a pending or rejected auction as available for bidding',async()=>{
 vi.stubGlobal('fetch',vi.fn(async()=>new Response(JSON.stringify([{id:7,itemId:3,status:'PENDING',startingPrice:100,startsAt:'2020-01-01',endsAt:'2099-01-01'}]))));
 render(<MemoryRouter><AuthProvider><AuctionListingsProvider><AuctionPriceOrSale kind="items" id={3}><span>Обычная продажа</span></AuctionPriceOrSale></AuctionListingsProvider></AuthProvider></MemoryRouter>);expect(await screen.findByText('Обычная продажа')).toBeTruthy();expect(screen.queryByRole('link',{name:'Открыть аукцион'})).toBeNull();
})
