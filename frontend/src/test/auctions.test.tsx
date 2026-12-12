import {render,screen,waitFor,within,act} from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import {MemoryRouter,Routes,Route} from 'react-router-dom'
import {it,expect,vi} from 'vitest'
import {AuthProvider} from '../auth'
import {AuctionDetail,AuctionsPage,AuctionCreate,effectiveAuctionStatus} from '../AuctionsPage'
const auction={id:7,collectionId:4,startingPrice:100,bidStep:10,currentPrice:130,status:'ACTIVE',startsAt:'2025-01-01T10:00:00Z',endsAt:'2099-01-01T10:00:00Z',bids:[{id:2,userId:2,amount:130,createdAt:'2026-01-01T11:00:00Z'},{id:1,userId:1,amount:110,createdAt:'2026-01-01T10:00:00Z'}]}
function mockApi(value=auction,ownerId=9){sessionStorage.setItem('mycollection.session','token');const fetcher=vi.fn(async(url:string,options?:RequestInit)=>{let data:unknown={};if(url==='/api/user/me')data={user:{id:1,username:'me'},profile:null};else if(url.startsWith('/api/users/'))data={publicName:'Участник '+url.split('/')[3],avatarUrl:'/avatar.png'};else if(url==='/api/collections/4')data={id:4,ownerId,name:'Монеты',description:'Описание',coverFilename:'coin.jpg',tags:[]};else if(url==='/api/auctions/collections/7')data=value;else if(url==='/api/auctions/collections')data=[value];else if(url==='/api/auctions/items')data=options?.method==='POST'?{...value,id:8,itemId:12}:[];else if(url==='/api/tags')data=[];return new Response(JSON.stringify(data))});vi.stubGlobal('fetch',fetcher);return fetcher}
it('orders bids newest first and submits minimum and previous own increment',async()=>{const fetcher=mockApi();render(<MemoryRouter initialEntries={['/auctions/collections/7']}><AuthProvider><Routes><Route path='/auctions/:kind/:id' element={<AuctionDetail/>}/></Routes></AuthProvider></MemoryRouter>);await screen.findByRole('heading',{name:'Монеты',level:1});const rows=within(screen.getByRole('table')).getAllByRole('row');expect(rows[1].textContent).toContain('130');expect(rows[2].textContent).toContain('110');const user=userEvent.setup();await user.click(screen.getByRole('button',{name:/Быстрая ставка/}));await waitFor(()=>expect(fetcher.mock.calls.some(([url,options])=>url.endsWith('/bids')&&JSON.parse(String(options?.body)).amount==='140.00')).toBe(true));await user.click(screen.getByRole('button',{name:/Последняя ставка/}));await waitFor(()=>expect(fetcher.mock.calls.filter(([url])=>url.endsWith('/bids')).length).toBe(2))})
it('moderates auctions through review endpoint and switches item requests',async()=>{const fetcher=mockApi({...auction,status:'PENDING'});render(<MemoryRouter><AuthProvider><AuctionsPage moderation/></AuthProvider></MemoryRouter>);await screen.findByRole('link',{name:'Монеты'});await userEvent.setup().click(screen.getByRole('button',{name:'Подтвердить'}));await waitFor(()=>expect(fetcher.mock.calls.some(([url,options])=>url==='/api/auctions/collections/7/review'&&options?.method==='PUT'&&JSON.parse(String(options.body)).status==='APPROVED')).toBe(true));await userEvent.setup().click(screen.getByRole('button',{name:'Экспонаты'}));await screen.findByText('Аукционов нет.')})
it('blocks bidding on the owners own auction',async()=>{mockApi(auction,1);render(<MemoryRouter initialEntries={['/auctions/collections/7']}><AuthProvider><Routes><Route path='/auctions/:kind/:id' element={<AuctionDetail/>}/></Routes></AuthProvider></MemoryRouter>);await screen.findByRole('heading',{name:'Монеты',level:1});expect(screen.getByRole('button',{name:'Сделать ставку'}).hasAttribute('disabled')).toBe(true)})

it('creates an item auction with dates and prices using the item endpoint',async()=>{
 const fetcher=mockApi();const close=vi.fn();render(<MemoryRouter><AuthProvider><AuctionCreate kind="items" id={12} close={close}/></AuthProvider></MemoryRouter>);
 const user=userEvent.setup();await user.type(screen.getByLabelText('Стартовая цена'),'100');await user.type(screen.getByLabelText('Минимальный шаг'),'10');
 const {fireEvent}=await import('@testing-library/react');fireEvent.change(screen.getByLabelText('Начало'),{target:{value:'2099-01-01T10:00'}});fireEvent.change(screen.getByLabelText('Окончание'),{target:{value:'2099-01-02T10:00'}});
 await user.click(screen.getByRole('button',{name:'Отправить на рассмотрение'}));await waitFor(()=>expect(close).toHaveBeenCalled());const call=fetcher.mock.calls.find(([url,options])=>url==='/api/auctions/items'&&options?.method==='POST');expect(call).toBeTruthy();expect(JSON.parse(String(call?.[1]?.body))).toMatchObject({itemId:12,startingPrice:'100',bidStep:'10'});
})

it('starts and ends approved auctions on time without a page reload',async()=>{
 vi.useFakeTimers();vi.setSystemTime(new Date('2030-01-01T10:00:00Z'));
 try {
  mockApi({...auction,status:'APPROVED',startsAt:'2030-01-01T10:00:02Z',endsAt:'2030-01-01T10:00:04Z'});
  render(<MemoryRouter initialEntries={['/auctions/collections/7']}><AuthProvider><Routes><Route path='/auctions/:kind/:id' element={<AuctionDetail/>}/></Routes></AuthProvider></MemoryRouter>);
  await act(async()=>{await vi.advanceTimersByTimeAsync(0)});
  expect(screen.getByRole('button',{name:'Сделать ставку'}).hasAttribute('disabled')).toBe(true);
  expect(screen.queryByText('Описание')).toBeNull();
  expect(screen.getByRole('link',{name:'Монеты'}).getAttribute('href')).toBe('/collections/4');
  await act(async()=>{await vi.advanceTimersByTimeAsync(2002)});
  expect(screen.getByRole('button',{name:'Сделать ставку'}).hasAttribute('disabled')).toBe(false);
  expect(screen.getByLabelText('Идут торги')).toBeTruthy();
  await act(async()=>{await vi.advanceTimersByTimeAsync(2000)});
  expect(screen.getByRole('button',{name:'Сделать ставку'}).hasAttribute('disabled')).toBe(true);
  expect(screen.queryByLabelText('Идут торги')).toBeNull();
 } finally {vi.useRealTimers()}
})
it('never starts pending, rejected or cancelled auctions merely because their start date passed',()=>{
 for(const status of ['PENDING','REJECTED','CANCELLED'])expect(effectiveAuctionStatus({...auction,status},Date.parse('2030-01-01'))).toBe(status);
})
