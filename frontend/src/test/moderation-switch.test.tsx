import {render,screen} from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import {MemoryRouter} from 'react-router-dom'
import {it,expect,vi} from 'vitest'
import {SalesPage} from '../SalesPages'
import {AuthProvider} from '../auth'
it('switches moderation request types without rendering the previous type',async()=>{
 sessionStorage.setItem('mycollection.session','x.'+btoa(JSON.stringify({roles:['ROLE_MODERATOR']}))+'.x')
 vi.stubGlobal('fetch',vi.fn(async(url:string)=>new Response(JSON.stringify(url==='/api/user/me'?{user:{id:1,username:'mod'},profile:null}:url==='/api/requests/collections'?[{id:1,status:'PENDING',salesCollection:{id:2,price:100,collection:{id:3,name:'Коллекция тест',description:''}}}]:[{id:4,status:'PENDING',salesItem:{id:5,price:200,item:{id:6,name:'Экспонат тест',description:''}}}]))))
 render(<MemoryRouter><AuthProvider><SalesPage moderation/></AuthProvider></MemoryRouter>)
 await screen.findByRole('heading',{name:'Коллекция тест'})
 await userEvent.setup().click(screen.getByRole('button',{name:'Экспонаты'}))
 await screen.findByRole('heading',{name:'Экспонат тест'})
 expect(screen.queryByRole('heading',{name:'Коллекция тест'})).toBeNull()
 await userEvent.setup().click(screen.getByRole('button',{name:'Коллекции'}))
 await screen.findByRole('heading',{name:'Коллекция тест'})
})
