import {expect,it,vi} from 'vitest'
import {api} from '../api'
it('maps nested ProfileDto from ResponseEntity body',async()=>{
 const dto={id:1,owner:{id:7,username:'collector'},publicName:'Museum',description:'Coins',reputation:2,avatarFile:{id:11,uri:'avatar.png'},coverFile:{id:12,uri:'cover.jpg'},location:{id:9,country:{name:'Россия'},city:{name:'Москва'}}}
 vi.stubGlobal('fetch',vi.fn(async()=>new Response(JSON.stringify(dto),{status:200})))
 const account=await api.me('token');expect(account.user.id).toBe(7);expect(account.profile?.avatarFilename).toBe('avatar.png');expect(account.profile?.city).toBe('Москва');expect(account.user.email).toBe('')
 const profile=await api.updateProfile('token',{publicName:'Museum',description:'Coins',avatarFileId:null,coverFileId:null,locationId:null});expect(profile.coverFilename).toBe('cover.jpg')
})
it('handles missing profile without inventing account details',async()=>{
 vi.stubGlobal('fetch',vi.fn(async()=>new Response('{}',{status:404})))
 const account=await api.me('test.'+btoa(JSON.stringify({sub:'newuser'}))+'.test');expect(account.profile).toBeNull();expect(account.user.username).toBe('newuser');expect(account.user.id).toBeNull()
})
