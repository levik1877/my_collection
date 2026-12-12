import {useState} from 'react'
import {act, fireEvent, render, screen} from '@testing-library/react'
import {it, expect, vi} from 'vitest'
import {TagPicker, type Tag} from '../TagPicker'
function Form({type}:{type:'POST'|'COMMUNITY'|'COLLECTION'|'ITEM'}) {
 const [tags,setTags]=useState<Tag[]>([{id:1,name:'Ручной'}]); const [busy,setBusy]=useState(false)
 return <form><input name="name" aria-label="Название" defaultValue="Монеты"/><textarea name="description" defaultValue="Серебро"/><TagPicker generationType={type} value={tags} onChange={setTags} token="token" onBusy={setBusy}/><button disabled={busy}>Сохранить</button></form>
}
it.each(['POST','COMMUNITY','COLLECTION','ITEM'] as const)('generates on focus and preserves manual tags for %s', async type => {
 let finish!:(value:Response)=>void
 const fetch=vi.fn((url:string,init?:RequestInit)=> {
  if(url==='/api/tags/suggest') {expect(JSON.parse(String(init?.body))).toEqual({type,title:'Монеты',description:'Серебро'});return new Promise<Response>(resolve=>{finish=resolve})}
  return Promise.resolve(new Response('[]'))
 })
 vi.stubGlobal('fetch',fetch); render(<Form type={type}/>);
 fireEvent.focus(screen.getByRole('combobox'))
 expect(screen.getByText('Теги в процессе генерации…')).toBeTruthy()
 expect((screen.getByText('Сохранить') as HTMLButtonElement).disabled).toBe(true)
 await act(async()=>finish(new Response(JSON.stringify([{id:2,name:'Монеты'}]))))
 expect(screen.getByText('#Ручной')).toBeTruthy(); expect(screen.getByText('#Монеты')).toBeTruthy()
 fireEvent.blur(screen.getByRole('combobox'));fireEvent.focus(screen.getByRole('combobox'))
 expect(fetch.mock.calls.filter(([url])=>url==='/api/tags/suggest')).toHaveLength(1)
})
it('ignores a stale response and releases save after failure', async()=>{
 let finish!:(value:Response)=>void
 vi.stubGlobal('fetch',vi.fn((url:string)=>url==='/api/tags/suggest'?new Promise<Response>(resolve=>{finish=resolve}):Promise.resolve(new Response('[]'))))
 render(<Form type="POST"/>);fireEvent.focus(screen.getByRole('combobox'))
 fireEvent.change(screen.getByLabelText('Название'),{target:{value:'Марки'}})
 await act(async()=>finish(new Response('[{"id":2,"name":"Монеты"}]')))
 expect(screen.queryByText('#Монеты')).toBeNull()
 fireEvent.blur(screen.getByRole('combobox'));fireEvent.focus(screen.getByRole('combobox'))
 await act(async()=>finish(new Response('{}',{status:503})))
 expect(screen.getByText(/Не удалось сгенерировать теги/)).toBeTruthy()
 expect((screen.getByText('Сохранить') as HTMLButtonElement).disabled).toBe(false)
})
