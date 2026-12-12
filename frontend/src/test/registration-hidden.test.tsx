import {render,screen} from '@testing-library/react'
import {MemoryRouter} from 'react-router-dom'
import {it,expect} from 'vitest'
import App from '../App'
import {AuthProvider} from '../auth'
it('keeps login available and hides registration links',()=>{render(<MemoryRouter initialEntries={['/login']}><AuthProvider><App/></AuthProvider></MemoryRouter>);expect(screen.getByRole('button',{name:'Войти'})).toBeTruthy();expect(screen.queryByRole('link',{name:'Регистрация'})).toBeNull();expect(screen.queryByRole('link',{name:'Зарегистрироваться'})).toBeNull();expect(document.querySelector('a[href="/register"]')).toBeNull()})
it('preserves the registration page but comments out its submit button',()=>{render(<MemoryRouter initialEntries={['/register']}><AuthProvider><App/></AuthProvider></MemoryRouter>);expect(screen.getByRole('heading',{name:'Регистрация'})).toBeTruthy();expect(screen.queryByRole('button',{name:'Продолжить'})).toBeNull()})
