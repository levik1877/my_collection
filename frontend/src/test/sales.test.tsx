import {render,screen} from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import {MemoryRouter} from 'react-router-dom'
import {it,expect,vi} from 'vitest'
import App from '../App'
import {AuthProvider} from '../auth'
const rows=[{id:1,type:'COLLECTION',objectId:8,name:'Коллекция марок',description:'Набор',price:1200,images:[],tags:[{id:1,name:'Марки'}]},{id:1,type:'ITEM',objectId:9,name:'Редкая марка',description:'Полное описание марки',price:500,images:[{id:2,filename:'stamp.jpg'}],tags:[{id:1,name:'Марки'}]}]
function mockApi(){
 const fetcher=vi.fn(async(url:string)=>new Response(JSON.stringify(url.startsWith('/api/sales')?rows:url==='/api/tags'?[{id:1,name:'Марки'}]:url==='/api/items/9'?{id:9,collectionId:8,ownerId:3,visibility:'PUBLIC',name:'Редкая марка',description:'Полное описание марки',images:[{id:2,filename:'stamp.jpg'}],tags:[],likeCount:0}:url==='/api/users/3/profile'?{username:'collector'}:[])))
 vi.stubGlobal('fetch',fetcher);return fetcher
}
it('links public ads to object IDs and opens the existing exhibit page',async()=>{
 mockApi()
 render(<MemoryRouter initialEntries={['/market']}><AuthProvider><App/></AuthProvider></MemoryRouter>)
 await screen.findByRole('heading',{name:'Коллекция марок'})
 expect(screen.getByRole('link',{name:'Коллекция марок'}).getAttribute('href')).toBe('/collections/8')
 expect(screen.getByRole('link',{name:'Редкая марка'}).getAttribute('href')).toBe('/items/9')
 await userEvent.setup().click(screen.getByRole('link',{name:'Редкая марка'}))
 await screen.findByText('Полное описание марки')
 expect(screen.queryByRole('heading',{name:'Коллекция марок'})).toBeNull()
 expect(screen.getByRole('img',{name:'Редкая марка'}).getAttribute('src')).toBe('/api/media/stamp.jpg')
 expect(screen.getByRole('link',{name:'К коллекции'}).getAttribute('href')).toBe('/collections/8')
})
it('redirects an old sale URL to the existing exhibit page',async()=>{
 const fetcher=mockApi()
 render(<MemoryRouter initialEntries={['/market/items/1']}><AuthProvider><App/></AuthProvider></MemoryRouter>)
 expect(await screen.findByRole('heading',{name:'Редкая марка'})).toBeTruthy()
 expect(fetcher.mock.calls.some(([url])=>url==='/api/items/9')).toBe(true)
})
it('filters the market by tag and preserves the product type filter',async()=>{
 const fetcher=mockApi()
 render(<MemoryRouter initialEntries={['/market']}><AuthProvider><App/></AuthProvider></MemoryRouter>)
 const actor=userEvent.setup()
 await actor.click(await screen.findByRole('button',{name:'#Марки'}))
 await screen.findByRole('heading',{name:'Редкая марка'})
 await actor.click(screen.getByRole('button',{name:'Экспонаты'}))
 expect(screen.queryByRole('heading',{name:'Коллекция марок'})).toBeNull()
 expect(fetcher.mock.calls.some(([url])=>url==='/api/sales?tagId=1')).toBe(true)
})
