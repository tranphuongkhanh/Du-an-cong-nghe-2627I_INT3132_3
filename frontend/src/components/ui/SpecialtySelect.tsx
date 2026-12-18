import { useEffect, useId, useRef, useState } from 'react'
import type { KeyboardEvent } from 'react'

interface SpecialtyOption {
  id: number
  name: string
  description: string | null
}

export default function SpecialtySelect({ options, value, onChange }: {
  options: SpecialtyOption[]
  value: string
  onChange: (value: string) => void
}) {
  const id = useId()
  const field = useRef<HTMLDivElement>(null)
  const [open, setOpen] = useState(false)
  const [activeIndex, setActiveIndex] = useState(-1)
  const [hoveredIndex, setHoveredIndex] = useState<number | null>(null)
  const selectedIndex = options.findIndex((option) => String(option.id) === value)
  const previewIndex = hoveredIndex ?? activeIndex
  const preview = options[previewIndex]

  function close() {
    setOpen(false)
    setHoveredIndex(null)
  }

  useEffect(() => {
    if (!open) return
    function dismissOutside(event: PointerEvent) {
      if (!field.current?.contains(event.target as Node)) close()
    }
    document.addEventListener('pointerdown', dismissOutside)
    return () => document.removeEventListener('pointerdown', dismissOutside)
  }, [open])

  useEffect(() => {
    if (open && activeIndex >= 0) {
      document.getElementById(`${id}-option-${activeIndex}`)?.scrollIntoView({ block: 'nearest' })
    }
  }, [activeIndex, id, open])

  function choose(option: SpecialtyOption) {
    const nextValue = String(option.id)
    if (nextValue !== value) onChange(nextValue)
    close()
  }

  function handleKeyDown(event: KeyboardEvent<HTMLElement>) {
    if (event.key === 'Escape' && open) {
      event.preventDefault()
      event.stopPropagation()
      close()
    } else if (open && (event.key === 'Enter' || event.key === ' ')) {
      event.preventDefault()
      const option = options[previewIndex]
      if (option) choose(option)
    } else if (['ArrowDown', 'ArrowUp', 'Home', 'End'].includes(event.key) && options.length) {
      event.preventDefault()
      const lastIndex = options.length - 1
      const start = open ? previewIndex : selectedIndex
      const nextIndex = event.key === 'Home' ? 0
        : event.key === 'End' ? lastIndex
        : event.key === 'ArrowUp' ? (start < 0 ? lastIndex : Math.max(0, start - 1))
        : Math.min(lastIndex, start + 1)
      setHoveredIndex(null)
      setActiveIndex(nextIndex)
      setOpen(true)
    }
  }

  return (
    <div
      className="specialty-select"
      ref={field}
      onBlur={(event) => { if (!event.currentTarget.contains(event.relatedTarget)) close() }}
    >
      <span id={`${id}-label`} className="specialty-select-label">Chuyên khoa</span>
      <button
        type="button"
        role="combobox"
        aria-labelledby={`${id}-label`}
        aria-expanded={open}
        aria-required="true"
        aria-controls={open ? `${id}-list` : undefined}
        aria-activedescendant={open && preview ? `${id}-option-${previewIndex}` : undefined}
        onClick={(event) => {
          event.currentTarget.focus()
          if (open) close()
          else {
            setActiveIndex(selectedIndex)
            setOpen(true)
          }
        }}
        onKeyDown={handleKeyDown}
      >
        {options[selectedIndex]?.name ?? 'Chọn chuyên khoa'}
        <span className="specialty-select-chevron" aria-hidden="true" />
      </button>
      {open && (
        <div className="specialty-select-menu" onPointerLeave={() => setHoveredIndex(null)}>
          <div className="specialty-select-options" id={`${id}-list`} role="listbox" aria-labelledby={`${id}-label`} tabIndex={-1} onKeyDown={handleKeyDown}>
            {options.map((option, index) => (
              <div
                key={option.id}
                id={`${id}-option-${index}`}
                role="option"
                aria-selected={index === selectedIndex}
                aria-describedby={index === previewIndex ? `${id}-tooltip` : undefined}
                className={index === previewIndex ? 'is-highlighted' : undefined}
                onPointerEnter={() => setHoveredIndex(index)}
                onMouseDown={(event) => event.preventDefault()}
                onClick={() => choose(option)}
              >
                {option.name}
              </div>
            ))}
          </div>
          {!options.length && <p className="specialty-select-empty">Chưa có chuyên khoa.</p>}
          {preview && (
            <div className="specialty-select-tooltip" id={`${id}-tooltip`} role="tooltip" onMouseDown={(event) => event.preventDefault()}>
              {preview.description?.trim() || 'Chưa có mô tả.'}
            </div>
          )}
        </div>
      )}
    </div>
  )
}
