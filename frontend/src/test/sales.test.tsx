import {render,screen} from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import {MemoryRouter} from 'react-router-dom'
import {it,expect,vi} from 'vitest'
import App from '../App'
import {AuthProvider} from '../auth'
it('opens public ads without login and distinguishes equal IDs of different types',async()=>{
 const rows=[{id:1,type:'COLLECTION',objectId:8,name:'Коллекция марок',description:'Набор',price:1200,images:[]},{id:1,type:'ITEM',objectId:9,name:'Редкая марка',description:'Полное описание марки',price:500,images:[{id:2,filename:'stamp.jpg'}]}]
 const fetcher=vi.fn(async(url:string)=>{expect(url).toBe('/api/sales');return new Response(JSON.stringify(rows))});vi.stubGlobal('fetch',fetcher)
 render(<MemoryRouter initialEntries={['/market']}><AuthProvider><App/></AuthProvider></MemoryRouter>)
 await screen.findByRole('heading',{name:'Коллекция марок'})
 await userEvent.setup().click(screen.getByRole('link',{name:'Редкая марка'}))
 await screen.findByText('Полное описание марки')
 expect(screen.queryByRole('heading',{name:'Коллекция марок'})).toBeNull()
 expect(screen.getByRole('img',{name:'Редкая марка'}).getAttribute('src')).toBe('/api/media/stamp.jpg')
})
it('loads a public detail directly after refresh',async()=>{
 vi.stubGlobal('fetch',vi.fn(async()=>new Response(JSON.stringify([{id:2,type:'ITEM',objectId:4,name:'Монета',description:'Описание',price:10,images:[]}]))))
 render(<MemoryRouter initialEntries={['/market/items/2']}><AuthProvider><App/></AuthProvider></MemoryRouter>)
 expect(await screen.findByRole('heading',{name:'Монета'})).toBeTruthy()
})
