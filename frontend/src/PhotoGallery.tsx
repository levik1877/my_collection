import { useEffect, useRef, useState } from 'react'
import { ChevronLeft, ChevronRight, X } from 'lucide-react'

export type Photo = { src: string; alt: string }
export function PhotoGallery({ photos, className = '', carousel = false }: { photos: Photo[]; className?: string; carousel?: boolean }) {
  const [index, setIndex] = useState(0)
  const [open, setOpen] = useState(false)
  const dialog = useRef<HTMLDialogElement>(null)
  const current = Math.min(index, Math.max(0, photos.length - 1))
  const photo = photos[current]
  const move = (step: number) => setIndex(value => (value + step + photos.length) % photos.length)
  useEffect(() => {
    if (!open) return
    const element = dialog.current
    if (!element) return
    const previous = document.body.style.overflow
    document.body.style.overflow = 'hidden'
    element.showModal()
    return () => { document.body.style.overflow = previous; if (element.open) element.close() }
  }, [open])
  if (!photo) return null
  const navigation = photos.length > 1 && <div className="gallery-navigation"><button type="button" aria-label="Предыдущее фото" onClick={() => move(-1)}><ChevronLeft/></button><span aria-live="polite">{current + 1} / {photos.length}</span><button type="button" aria-label="Следующее фото" onClick={() => move(1)}><ChevronRight/></button></div>
  return <div className={`photo-gallery ${className}`}>
    <button type="button" className="photo-open" aria-label={`Открыть фото: ${photo.alt}`} onClick={() => setOpen(true)}><img src={photo.src} alt={photo.alt} loading="lazy"/></button>
    {carousel && navigation}
    <dialog onClose={() => setOpen(false)} ref={dialog} className="photo-lightbox" aria-label="Просмотр фотографий" onClick={event => { if (event.target === event.currentTarget) dialog.current?.close() }} onKeyDown={event => { if (event.key === 'ArrowLeft' || event.key === 'ArrowRight') { event.preventDefault(); move(event.key === 'ArrowLeft' ? -1 : 1) } }}>
      <button type="button" autoFocus className="lightbox-close" aria-label="Закрыть фотографии" onClick={() => dialog.current?.close()}><X/></button>
      {open && <div className="lightbox-image"><img src={photo.src} alt={photo.alt}/></div>}
      {navigation}
    </dialog>
  </div>
}
