import {useState} from 'react'
import {Moon,Sun} from 'lucide-react'
export function ThemeToggle(){
 const [dark,setDark]=useState(()=>document.documentElement.dataset.theme==='dark')
 function toggle(){const next=!dark;setDark(next);document.documentElement.dataset.theme=next?'dark':'light';try{localStorage.setItem('mycollection.theme',next?'dark':'light')}catch{}document.querySelector('meta[name="theme-color"]')?.setAttribute('content',next?'#171717':'#ffffff')}
 return <button type="button" className="icon-button theme-toggle" onClick={toggle} aria-label={dark?'Включить светлую тему':'Включить тёмную тему'} title={dark?'Светлая тема':'Тёмная тема'} aria-pressed={dark}>{dark?<Sun size={20}/>:<Moon size={20}/>}</button>
}
