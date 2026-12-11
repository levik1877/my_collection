import { CollectionsPage } from '../CollectionPages'
import { render, screen, waitFor } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { MemoryRouter } from 'react-router-dom'
import { expect, it, vi } from 'vitest'
import App from '../App'
import { AuthProvider } from '../auth'

it.each(['collection', 'item'])('selects and creates tags, then saves IDs for %s', async kind => {
 sessionStorage.setItem('mycollection.session', 'token')
 const entry = {id:81,ownerId:9,collectionId:44,name:'Монета',description:'',visibility:'PUBLIC',tags:[{id:1,name:'Старый'}],images:[],likeCount:0}
 const mock = vi.fn(async (url:string, options?:RequestInit) => {
   let data:unknown = []
   if(url === '/api/user/me') data = {user:{id:9,username:'test'},profile:null}
   else if(url === '/api/users/9/profile') data = {userId:9,username:'test',publicName:'Коллекционер'}
   else if(url === '/api/items/81') data = entry
   else if(url.startsWith('/api/tags?')) data = decodeURIComponent(url).includes('Новый') ? [] : [{id:2,name:'Монеты'}]
   else if(url === '/api/tags') { expect(JSON.parse(options?.body as string)).toEqual({name:'Новый'}); data = {id:3,name:'Новый'} }
   else if(options?.method === 'POST' || options?.method === 'PATCH') data = entry
   return new Response(JSON.stringify(data),{status:200})
 })
 vi.stubGlobal('fetch', mock)
 render(<MemoryRouter initialEntries={[kind === 'item' ? '/collections/44/items/81' : '/collections']}><AuthProvider>{kind === 'item' ? <App/> : <CollectionsPage ownerId={9}/>}</AuthProvider></MemoryRouter>)
 const user = userEvent.setup()
 await user.click(await screen.findByRole('button',{name:kind === 'item' ? 'Редактировать экспонат' : 'Добавить коллекцию'}))
 if(kind === 'collection') await user.type(screen.getByLabelText('Название'), 'Моя коллекция')
 const search = screen.getByRole('combobox',{name:'Теги'})
 await user.click(search)
 await user.click(await screen.findByRole('option',{name:'#Монеты'}))
 expect(screen.getByRole('button',{name:'Убрать тег Монеты'})).toBeTruthy()
 await user.type(search,'Новый')
 await user.click(await screen.findByRole('option',{name:'Создать «Новый»'}))
 await screen.findByRole('button',{name:'Убрать тег Новый'})
 await user.click(screen.getByRole('button',{name:'Убрать тег Монеты'}))
 await user.click(screen.getByRole('button',{name:'Сохранить'}))
 await waitFor(() => {
   const saved = mock.mock.calls.find(([url,options]) => url === (kind === 'item' ? '/api/items/81' : '/api/collections') && options?.method === (kind === 'item' ? 'PATCH' : 'POST'))
   expect(saved).toBeTruthy()
   expect(JSON.parse(saved![1]!.body as string).tagIds).toEqual(kind === 'item' ? [1,3] : [3])
 })
 expect(mock.mock.calls.filter(([url]) => url === '/api/tags')).toHaveLength(1)
})

it('does not offer duplicate creation and retains the query after a creation error', async () => {
 sessionStorage.setItem('mycollection.session','token')
 vi.stubGlobal('fetch',vi.fn(async (url:string) => {
   if(url === '/api/user/me') return new Response(JSON.stringify({user:{id:9,username:'test'},profile:null}))
   if(url === '/api/tags') return new Response('{}',{status:500})
   return new Response(JSON.stringify(url.startsWith('/api/tags?') && !decodeURIComponent(url).includes('Другой') ? [{id:2,name:'Монеты'}] : []))
 }))
 render(<MemoryRouter initialEntries={['/collections']}><AuthProvider><CollectionsPage ownerId={9}/></AuthProvider></MemoryRouter>)
 const user = userEvent.setup()
 await user.click(await screen.findByRole('button',{name:'Добавить коллекцию'}))
 const search = screen.getByRole('combobox',{name:'Теги'})
 await user.type(search,'монеты')
 await screen.findByRole('option',{name:'#Монеты'})
 await user.type(search,' ')
 expect(screen.getByRole('option',{name:'#Монеты'})).toBeTruthy()
 expect(screen.queryByRole('option',{name:/Создать/})).toBeNull()
 await user.keyboard('{Enter}')
 await screen.findByRole('button',{name:'Убрать тег Монеты'})
 await user.type(search,'Другой')
 await user.click(await screen.findByRole('option',{name:'Создать «Другой»'}))
 await screen.findByRole('alert')
 expect((search as HTMLInputElement).value).toBe('Другой')
 expect(screen.queryByRole('button',{name:'Убрать тег Другой'})).toBeNull()
 expect(screen.getByRole('button',{name:'Сохранить'}).hasAttribute('disabled')).toBe(false)
})
