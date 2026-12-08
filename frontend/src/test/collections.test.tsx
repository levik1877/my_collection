import { render, screen, within, fireEvent } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { MemoryRouter } from 'react-router-dom'
import { expect, it, vi } from 'vitest'
import App from '../App'
import { AuthProvider } from '../auth'
it('loads collection rows and their exhibits without forum voting controls', async()=>{
 const entry={id:81,ownerId:9,name:'Монеты мира',description:'Моя коллекция',coverFilename:null,tags:[{id:1,name:'Монеты'}],images:[],likeCount:4}
 vi.stubGlobal('fetch',vi.fn(async(url:string)=>new Response(JSON.stringify(url==='/api/collections'?[entry]:url==='/api/users/9/profile'?{username:'collector',publicName:'Коллекционер'}:url==='/api/collections/81'?entry:url==='/api/collections/81/items'?[{...entry,id:82,name:'Рубль 1924'}]:[]),{status:200})))
 render(<MemoryRouter initialEntries={['/collections']}><AuthProvider><App/></AuthProvider></MemoryRouter>)
 await screen.findByRole('heading',{name:'Монеты мира'})
 expect(screen.queryByRole('button',{name:'Поддержать'})).toBeNull()
 expect(screen.getByRole('button',{name:'Лайки: 4'}).hasAttribute('disabled')).toBe(true)
 await userEvent.setup().click(screen.getByRole('link',{name:'Монеты мира'}))
 await screen.findByRole('heading',{name:'Рубль 1924'})
 expect(screen.getByRole('heading',{name:'Монеты мира'})).toBeTruthy()
})

it('opens an exhibit from a direct link and navigates its photos in the lightbox', async () => {
 const entry = { id:82, ownerId:9, collectionId:81, name:'Рубль 1924', description:'Подробное описание монеты', tags:[{id:1,name:'Монеты'}], images:[{id:11,filename:'front.jpg'},{id:12,filename:'back.jpg'}], likeCount:3 }
 vi.stubGlobal('fetch', vi.fn(async (url:string) => { expect(url).toBe('/api/items/82'); return new Response(JSON.stringify(entry), {status:200}) }))
 Object.defineProperty(HTMLDialogElement.prototype, 'showModal', {configurable:true,value:function(this:HTMLDialogElement) { this.setAttribute('open','') }})
 Object.defineProperty(HTMLDialogElement.prototype, 'close', {configurable:true,value:function(this:HTMLDialogElement) { this.removeAttribute('open'); this.dispatchEvent(new Event('close')) }})
 render(<MemoryRouter initialEntries={['/collections/81/items/82']}><AuthProvider><App/></AuthProvider></MemoryRouter>)
 await screen.findByRole('heading', {name:'Рубль 1924'})
 expect(screen.getByText('Подробное описание монеты')).toBeTruthy()
 const actor = userEvent.setup()
 await actor.click(screen.getByRole('button', {name:'Следующее фото'}))
 expect(screen.getByRole('img', {name:'Рубль 1924'}).getAttribute('src')).toBe('/api/media/back.jpg')
 await actor.click(screen.getByRole('button', {name:'Открыть фото: Рубль 1924'}))
 const modal = screen.getByRole('dialog', {name:'Просмотр фотографий'})
 expect(document.body.style.overflow).toBe('hidden')
 fireEvent.keyDown(modal, {key:'ArrowRight'})
 expect(within(modal).getByRole('img').getAttribute('src')).toBe('/api/media/front.jpg')
 await actor.click(within(modal).getByRole('button', {name:'Закрыть фотографии'}))
 expect(screen.queryByRole('dialog')).toBeNull()
 expect(document.body.style.overflow).toBe('')
 vi.restoreAllMocks()
})

it('shows a missing exhibit without inventing its data', async () => {
 vi.stubGlobal('fetch', vi.fn(async () => new Response('{}', {status:404})))
 render(<MemoryRouter initialEntries={['/collections/81/items/999']}><AuthProvider><App/></AuthProvider></MemoryRouter>)
 expect(await screen.findByText('Экспонат не найден или недоступен.')).toBeTruthy()
 expect(screen.getByRole('link',{name:'К коллекции'}).getAttribute('href')).toBe('/collections/81')
})
it('posts and removes authenticated likes using the server count',async()=>{
 const token='test-token';sessionStorage.setItem('mycollection.session',token)
 const entry={id:81,ownerId:9,name:'Монеты',description:'',tags:[],images:[],likeCount:4}
 const mock=vi.fn(async(url:string,options?:RequestInit)=>new Response(JSON.stringify(url==='/api/user/me'?{user:{id:9,username:'test'},profile:null}:url==='/api/collections'?[entry]:url==='/api/collections/81/like'?{id:81,likeCount:options?.method==='POST'?5:4}:[]),{status:200}))
 vi.stubGlobal('fetch',mock)
 render(<MemoryRouter initialEntries={['/collections']}><AuthProvider><App/></AuthProvider></MemoryRouter>)
 const actor=userEvent.setup();await screen.findByRole('heading',{name:'Монеты'})
 await actor.click(screen.getByRole('button',{name:'Лайки: 4'}))
 expect((await screen.findByRole('button',{name:'Лайки: 5'})).getAttribute('aria-pressed')).toBe('true')
 await actor.click(screen.getByRole('button',{name:'Лайки: 5'}))
 await screen.findByRole('button',{name:'Лайки: 4'})
 expect(mock.mock.calls.filter(c=>c[0].endsWith('/like')).map(c=>c[1]?.method)).toEqual(['POST','DELETE'])
})

it('scrolls all exhibit previews with the wheel without trapping page scroll at the end',async()=>{
 const entry={id:81,ownerId:9,name:'Коллекция',description:'',tags:[],images:[],likeCount:0}
 vi.stubGlobal('fetch',vi.fn(async(url:string)=>new Response(JSON.stringify(url==='/api/collections'?[entry]:Array.from({length:5},(_,i)=>({...entry,id:i+1,name:'Экспонат '+i}))))))
 render(<MemoryRouter initialEntries={['/collections']}><AuthProvider><App/></AuthProvider></MemoryRouter>)
 await screen.findByRole('link',{name:'Экспонат 4'})
 const rail=screen.getByRole('region',{name:'Экспонаты коллекции'})
 Object.defineProperty(rail,'scrollWidth',{value:500});Object.defineProperty(rail,'clientWidth',{value:200})
 const wheel=new WheelEvent('wheel',{deltaY:80,bubbles:true,cancelable:true})
 fireEvent(rail,wheel);expect(rail.scrollLeft).toBe(80);expect(wheel.defaultPrevented).toBe(true)
 rail.scrollLeft=300
 const edge=new WheelEvent('wheel',{deltaY:80,bubbles:true,cancelable:true})
 fireEvent(rail,edge);expect(edge.defaultPrevented).toBe(false)
})
it('filters collections by all API tags, combines search and resets selection',async()=>{
 const tags=[{id:1,name:'Монеты'},{id:2,name:'Марки'},{id:3,name:'Камни'}]
 const entries=tags.slice(0,2).map((tag,i)=>({id:i+81,ownerId:9,name:i?'Почтовые марки':'Монеты мира',description:'',tags:[tag],images:[],likeCount:0}))
 vi.stubGlobal('fetch',vi.fn(async(url:string)=>new Response(JSON.stringify(url==='/api/tags'?tags:url==='/api/collections'?entries:[]))))
 render(<MemoryRouter initialEntries={['/collections']}><AuthProvider><App/></AuthProvider></MemoryRouter>)
 await screen.findByRole('heading',{name:'Монеты мира'})
 const rail=within(screen.getByRole('complementary',{name:'Фильтр по тегам'}))
 const coins=await rail.findByRole('button',{name:'#Монеты'})
 const actor=userEvent.setup()
 await actor.click(coins)
 expect(coins.getAttribute('aria-pressed')).toBe('true')
 expect(screen.queryByRole('heading',{name:'Почтовые марки'})).toBeNull()
 await actor.click(rail.getByRole('button',{name:'#Камни'}))
 expect(screen.getByText('По выбранным условиям коллекций нет.')).toBeTruthy()
 await actor.click(rail.getByRole('button',{name:'Все теги'}))
 expect(screen.getByRole('heading',{name:'Почтовые марки'})).toBeTruthy()
 await actor.type(screen.getByRole('textbox',{name:'Поиск коллекций'}),'мира')
 await actor.click(rail.getByRole('button',{name:'#Марки'}))
 expect(screen.getByText('По выбранным условиям коллекций нет.')).toBeTruthy()
 await actor.click(rail.getByRole('button',{name:'#Марки'}))
 expect(screen.getByRole('heading',{name:'Монеты мира'})).toBeTruthy()
 expect(screen.queryByRole('heading',{name:'Почтовые марки'})).toBeNull()
})
