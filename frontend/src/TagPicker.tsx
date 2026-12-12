import { useEffect, useId, useRef, useState } from 'react'
import { X, Plus } from 'lucide-react'
import { request } from './api'

export type Tag = { id: number; name: string; isDeleted?: boolean }
const normalized = (name: string) => name.trim().toLocaleLowerCase('ru')

export function TagPicker({ value, onChange, token, onBusy, generationType }: {
  generationType?: 'POST' | 'COMMUNITY' | 'COLLECTION' | 'ITEM';
  value: Tag[]; onChange: (tags: Tag[]) => void; token: string | null; onBusy: (busy: boolean) => void
}) {
  const [generating, setGenerating] = useState(false)
  const [generationError, setGenerationError] = useState('')
  const generated = useRef(new Set<string>())
  const generationController = useRef<AbortController | null>(null)
  const latest = useRef({value, onChange, onBusy})
  latest.current = {value, onChange, onBusy}
  useEffect(() => () => { generationController.current?.abort() }, [])
  function generationInput() {
    const form = input.current?.form
    if (!form || !generationType) return null
    const data = new FormData(form)
    return {type: generationType, title: String(data.get('title') ?? data.get('name') ?? '').trim(), description: String(data.get('description') ?? data.get('body') ?? '').trim()}
  }
  async function generate() {
    const body = generationInput()
    if (!token || !body || !body.title || pending.current || generationController.current) return
    const key = JSON.stringify(body)
    if (generated.current.has(key)) return
    const controller = new AbortController()
    generationController.current = controller
    setGenerating(true); setGenerationError(''); latest.current.onBusy(true)
    try {
      const tags = await request<Tag[]>('/tags/suggest', {method:'POST', token, body, signal:controller.signal, timeoutMs:60000})
      if (controller.signal.aborted || JSON.stringify(generationInput()) !== key) return
      generated.current.add(key)
      latest.current.onChange(Array.from(new Map([...latest.current.value, ...tags].map(tag => [normalized(tag.name), tag])).values()))
      setRetry(value => value + 1)
    } catch {
      if (!controller.signal.aborted) setGenerationError('Не удалось сгенерировать теги. Можно выбрать их вручную или повторить генерацию.')
    } finally {
      if (!controller.signal.aborted) { setGenerating(false); latest.current.onBusy(false) }
      if (generationController.current === controller) generationController.current = null
    }
  }
  const id = useId()
  const input = useRef<HTMLInputElement>(null)
  const pending = useRef(false)
  const [query, setQuery] = useState('')
  const [open, setOpen] = useState(false)
  const [results, setResults] = useState<Tag[]>([])
  const [loading, setLoading] = useState(true)
  const [creating, setCreating] = useState(false)
  const [error, setError] = useState('')
  const [searchError, setSearchError] = useState(false)
  const [retry, setRetry] = useState(0)
  const [active, setActive] = useState(0)
  const name = query.trim()
  useEffect(() => {
    const controller = new AbortController()
    setLoading(true); setError(''); setSearchError(false); setActive(0)
    const timer = setTimeout(() => {
      request<Tag[]>('/tags?name=' + encodeURIComponent(name), { signal: controller.signal, token: token || undefined })
        .then(tags => { if (!controller.signal.aborted) setResults(tags.filter(tag => !tag.isDeleted)) })
        .catch(() => { if (!controller.signal.aborted) { setSearchError(true); setError('Не удалось загрузить теги. Попробуйте ещё раз.') } })
        .finally(() => { if (!controller.signal.aborted) setLoading(false) })
    }, 250)
    return () => { clearTimeout(timer); controller.abort() }
  }, [name, token, retry])
  const options = results.filter(tag => !value.some(selected => selected.id === tag.id))
  const canCreate = !name.includes("#") && !!name && !loading && !searchError && ![...results, ...value].some(tag => normalized(tag.name) === normalized(name))
  const count = options.length + (canCreate ? 1 : 0)
  function select(tag: Tag) {
    if (!value.some(selected => selected.id === tag.id)) onChange([...value, tag])
    setQuery(''); if (name) setLoading(true); setOpen(false); input.current?.focus()
  }
  async function create() {
    if (!canCreate || !token || pending.current || generationController.current) return
    pending.current = true; setCreating(true); onBusy(true); setError('')
    try { select(await request<Tag>('/tags', { method: 'POST', token, body: { name } })) }
    catch (error) { setError(error instanceof Error ? error.message : 'Не удалось создать тег.') }
    finally { pending.current = false; setCreating(false); onBusy(false) }
  }
  return <div className="tag-picker" onBlur={event => { if (!event.currentTarget.contains(event.relatedTarget)) setOpen(false) }}>
    {generating && <p role="status" style={{color:'#218739'}}>Теги в процессе генерации…</p>}
    {generationError && <p role="alert">{generationError} <button type="button" className="text-link" onClick={() => void generate()}>Повторить</button></p>}
    <label className="field" htmlFor={id}><span>Теги</span></label>
    <div className="selected-tags">{value.map(tag => <span key={tag.id}>#{tag.name}<button type="button" disabled={creating} aria-label={'Убрать тег ' + tag.name} onClick={() => onChange(value.filter(selected => selected.id !== tag.id))}><X size={14}/></button></span>)}</div>
    <input id={id} ref={input} role="combobox" aria-autocomplete="list" aria-expanded={open} aria-controls={id + '-list'} aria-activedescendant={open && !loading && count ? id + '-option-' + Math.min(active, count - 1) : undefined} value={query} maxLength={255} disabled={creating} placeholder="Найти или создать тег" onFocus={() => { setOpen(true); void generate() }} onChange={event => { setQuery(event.target.value); if (event.target.value.trim() !== name) setLoading(true); setOpen(true); setActive(0) }} onKeyDown={event => {
      if (event.key === 'Escape') { event.preventDefault(); setOpen(false) }
      if (event.key === 'ArrowDown' || event.key === 'ArrowUp') { event.preventDefault(); setOpen(true); setActive(index => count ? (index + (event.key === 'ArrowDown' ? 1 : -1) + count) % count : 0) }
      if (event.key === 'Enter') { event.preventDefault(); if (open && !loading && !searchError && count) { const choice = options[Math.min(active, count - 1)]; if (choice) select(choice); else void create() } }
    }}/>
    {open && <div className="tag-dropdown">
      {loading ? <p role="status">Ищем теги…</p> : searchError ? <button type="button" className="text-link" onClick={() => setRetry(value => value + 1)}>Повторить поиск</button> : <>
        <div id={id + '-list'} role="listbox" aria-label="Доступные теги">
          {options.map((tag, index) => <button type="button" disabled={creating} role="option" aria-selected={active === index} id={id + '-option-' + index} key={tag.id} onMouseDown={event => event.preventDefault()} onClick={() => select(tag)}>#{tag.name}</button>)}
          {canCreate && <button type="button" role="option" aria-selected={active === options.length} id={id + '-option-' + options.length} disabled={creating} onMouseDown={event => event.preventDefault()} onClick={() => void create()}><Plus size={16}/>{creating ? 'Создаём…' : `Создать «${name}»`}</button>}
        </div>
        {!count && <p>Нет доступных тегов. Введите другое название.</p>}
      </>}
    </div>}
    {name.includes("#")&&<p className="field-error" role="alert">Название тега не должно содержать символ #.</p>}{error && <p className="field-error" role="alert">{error}</p>}
  </div>
}
