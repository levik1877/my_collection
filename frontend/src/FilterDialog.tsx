import { useId, useRef, type ReactNode } from 'react'
import { Filter } from 'lucide-react'

export function FilterDialog({ children }: { children: ReactNode }) {
  const dialog = useRef<HTMLDialogElement>(null)
  const titleId = useId()
  return <>
    <button type="button" className="button filter-button" aria-label="Открыть фильтры" title="Фильтры" aria-haspopup="dialog" onClick={() => dialog.current?.showModal()}><Filter size={20} color="var(--text-3)" strokeWidth={2} aria-hidden="true"/></button>
    <dialog ref={dialog} className="report-dialog" aria-labelledby={titleId}>
      <h2 id={titleId}>Фильтры</h2>
      <div className="catalog-editor">{children}</div>
      <button type="button" className="button primary" onClick={() => dialog.current?.close()}>Готово</button>
    </dialog>
  </>
}
