import { render, screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { MemoryRouter } from 'react-router-dom'
import { expect, it, vi } from 'vitest'
import App from '../App'
import { AuthProvider } from '../auth'
it('loads collection rows and their exhibits without forum voting controls', async()=>{
 const entry={id:81,ownerId:9,name:'Монеты мира',description:'Моя коллекция',coverFilename:null,tags:[{id:1,name:'Монеты'}],images:[],likeCount:4}
 vi.stubGlobal('fetch',vi.fn(async(url:string)=>new Response(JSON.stringify(url==='/api/collections'?[entry]:url==='/api/collections/81'?entry:url==='/api/collections/81/items'?[{...entry,id:82,name:'Рубль 1924'}]:[]),{status:200})))
 render(<MemoryRouter initialEntries={['/collections']}><AuthProvider><App/></AuthProvider></MemoryRouter>)
 await screen.findByRole('heading',{name:'Монеты мира'})
 expect(screen.queryByRole('button',{name:'Поддержать'})).toBeNull()
 expect(screen.getByRole('button',{name:'Лайки: 4'}).hasAttribute('disabled')).toBe(true)
 await userEvent.setup().click(screen.getByRole('link',{name:'Подробнее'}))
 await screen.findByRole('heading',{name:'Рубль 1924'})
 expect(screen.getByRole('heading',{name:'Монеты мира'})).toBeTruthy()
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

