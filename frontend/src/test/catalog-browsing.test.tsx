import {render,screen,waitFor} from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import {MemoryRouter} from 'react-router-dom'
import {it,expect,vi} from 'vitest'
import App from '../App'
import {AuthProvider} from '../auth'
const json=(value:unknown,status=200)=>new Response(JSON.stringify(value),{status})
const page=(content:unknown[],hasNext=false)=>({content,page:0,size:20,hasNext})
const tags=[{id:1,name:'Монеты'},{id:2,name:'Марки'}]
function show(path:string){render(<MemoryRouter initialEntries={[path]}><AuthProvider><App/></AuthProvider></MemoryRouter>)}
it('searches all public profiles and restarts pagination for a new search',async()=>{
 const first={userId:1,username:'one',publicName:'Первый',description:'',avatarUrl:null}
 const second={...first,userId:2,username:'two',publicName:'Второй'}
 const fetcher=vi.fn(async(url:string)=>json(url.includes('search=two')?page([second]):url.includes('page=1')?page([second]):page([first],true)))
 vi.stubGlobal('fetch',fetcher);show('/collectors');const actor=userEvent.setup()
 await screen.findByRole('heading',{name:'Первый'})
 await actor.click(screen.getByRole('button',{name:'Загрузить ещё'}))
 await screen.findByRole('heading',{name:'Второй'})
 await actor.type(screen.getByRole('searchbox',{name:'Поиск коллекционеров'}),'two')
 await waitFor(()=>expect(fetcher.mock.calls.some(([url])=>url==='/api/users/profiles?size=20&search=two&page=0')).toBe(true))
 await waitFor(()=>expect(screen.queryByRole('heading',{name:'Первый'})).toBeNull())
 expect(screen.getByRole('link',{name:'Второй'}).getAttribute('href')).toBe('/users/2')
 expect(fetcher.mock.calls.some(([url])=>url.includes('search=two&page=1'))).toBe(false)
})
it('keeps API failure distinct from an empty collectors list and supports retry',async()=>{
 let fail=true
 vi.stubGlobal('fetch',vi.fn(async()=>fail?json({},404):json(page([]))))
 show('/collectors')
 await screen.findByRole('alert')
 expect(screen.queryByText('Профилей пока нет.')).toBeNull()
 fail=false;await userEvent.setup().click(screen.getByRole('button',{name:'Повторить'}))
 await screen.findByText('Профилей пока нет.')
})
it('filters communities with all API tags and excludes personal blogs',async()=>{
 const communities=[{id:1,name:'Нумизматы',type:'PUBLIC',tags:[tags[0]]},{id:2,name:'Филателисты',type:'PUBLIC',tags:[tags[1]]},{id:3,name:'Личный блог',type:'PERSONAL',tags}]
 const fetcher=vi.fn(async(url:string)=>json(url==='/api/tags'?tags:communities))
 vi.stubGlobal('fetch',fetcher);show('/communities');const actor=userEvent.setup()
 await screen.findByRole('heading',{name:'Нумизматы'})
 expect(screen.queryByText('Личный блог')).toBeNull()
 await actor.click(await screen.findByRole('button',{name:'#Монеты'}))
 await screen.findByRole('heading',{name:'Нумизматы'})
 expect(screen.queryByRole('heading',{name:'Филателисты'})).toBeNull()
 expect(fetcher.mock.calls.some(([url])=>url==='/api/communities?tagId=1')).toBe(true)
 await actor.click(screen.getByRole('button',{name:'#Монеты'}))
 await screen.findByRole('heading',{name:'Филателисты'})
})
it('requests tag-filtered posts starting from page zero after loading more',async()=>{
 const post={id:1,title:'Монета',body:'Описание',author:{id:1,username:'collector'},community:{id:1,name:'Сообщество'},createdAt:'2026-12-01',tags:[tags[0]]}
 const fetcher=vi.fn(async(url:string)=>json(url==='/api/tags'?tags:url.includes('tagId=1')?page([post]):url.includes('page=1')?page([{...post,id:2,title:'Ещё монета'}]):page([post],true)))
 vi.stubGlobal('fetch',fetcher);show('/');const actor=userEvent.setup()
 await screen.findByRole('heading',{name:'Монета'})
 await actor.click(screen.getByRole('button',{name:'Загрузить ещё'}))
 await screen.findByRole('heading',{name:'Ещё монета'})
 await actor.click(screen.getByRole('button',{name:'#Монеты'}))
 await screen.findByRole('heading',{name:'Монета'})
 expect(fetcher.mock.calls.some(([url])=>url.includes('tagId=1&page=0'))).toBe(true)
 expect(fetcher.mock.calls.some(([url])=>url.includes('tagId=1&page=1'))).toBe(false)
})
it('loads auction cards from the current API and filters by tag',async()=>{
 const lot={id:4,itemId:82,startingPrice:1000,currentPrice:1000,bidStep:100,bids:[],status:'APPROVED',startsAt:'2099-12-10T12:00:00Z',endsAt:'2099-12-12T12:00:00Z'}
 const fetcher=vi.fn(async(url:string)=>json(url==='/api/tags'?tags:url==='/api/auctions/items'?[lot]:url==='/api/items/82'?{id:82,ownerId:3,name:'Аукционная монета',images:[],tags:[tags[0]]}:[]))
 vi.stubGlobal('fetch',fetcher);show('/auctions')
 await screen.findByRole('heading',{name:'Аукционная монета'})
 expect(screen.getByRole('link',{name:'Аукционная монета'}).getAttribute('href')).toBe('/auctions/items/4')
 await userEvent.setup().click(screen.getByRole('button',{name:'#Марки'}))
 await screen.findByText('Аукционов нет.')
 expect(fetcher.mock.calls.some(([url])=>url==='/api/auctions/items')).toBe(true)
})
