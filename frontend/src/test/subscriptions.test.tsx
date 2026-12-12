import {render,screen,waitFor} from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import {MemoryRouter} from 'react-router-dom'
import {it,expect,vi} from 'vitest'
import {AuthProvider} from '../auth'
import {SubscribeButton,Subscriptions} from '../Subscriptions'
it('subscribes by profile ID and unsubscribes by subscription ID',async()=>{
 sessionStorage.setItem('mycollection.session','token');let following=false
 const mock=vi.fn(async(url:string,options?:RequestInit)=>{let data:unknown={};if(url==='/api/user/me')data={user:{id:1,username:'me'},profile:null};else if(url==='/api/users/9/profile')data={profileId:42,subscriberCount:following?1:0};else if(url==='/api/profile-subscriptions/73'){following=false}else if(url==='/api/profile-subscriptions'){if(options?.method==='POST'){expect(JSON.parse(options.body as string)).toEqual({profileId:42});following=true;data={id:73,profileId:42}}else data=following?[{id:73,profileId:42,userId:1}]:[]}return new Response(JSON.stringify(data))});vi.stubGlobal('fetch',mock)
 render(<MemoryRouter><AuthProvider><SubscribeButton userId={9}/></AuthProvider></MemoryRouter>)
 await waitFor(()=>expect(screen.getByRole('button',{name:'Подписаться'}).hasAttribute('disabled')).toBe(false))
 await userEvent.setup().click(screen.getByRole('button',{name:'Подписаться'}))
 await screen.findByText('1 подписчиков')
 await waitFor(()=>expect(screen.getByRole('button',{name:'Отписаться'}).hasAttribute('disabled')).toBe(false))
 await userEvent.setup().click(screen.getByRole('button',{name:'Отписаться'}))
 await screen.findByText('0 подписчиков')
})
it('shows target profile identity and searches by username',async()=>{
 sessionStorage.setItem('mycollection.session','token')
 vi.stubGlobal('fetch',vi.fn(async(url:string)=>new Response(JSON.stringify(url==='/api/user/me'?{user:{id:1,username:'me'},profile:null}:[{id:73,userId:1,profileId:42,profile:{userId:9,username:'coins',publicName:'Коллекционер',avatarUrl:'/avatar.jpg'}}]))))
 render(<MemoryRouter><AuthProvider><Subscriptions/></AuthProvider></MemoryRouter>)
 const link=await screen.findByRole('link',{name:/Коллекционер/});expect(link.getAttribute('href')).toBe('/users/9')
 await userEvent.setup().type(screen.getByRole('searchbox',{name:'Поиск по подпискам'}),'coins')
 expect(screen.getByRole('link',{name:/Коллекционер/})).toBeTruthy()
})
