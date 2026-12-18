import { createContext, useContext, useEffect, useRef, useState } from 'react'
import type { ReactNode, FormEvent } from 'react'

interface ConfirmationOptions {
  title: string
  message?: string
  action: string
  danger?: boolean
  input?: { label: string; initialValue?: string }
}

type RequestConfirmation = (options: ConfirmationOptions) => Promise<string | null>
const ConfirmationContext = createContext<RequestConfirmation | null>(null)

export function ConfirmationProvider({ children }: { children: ReactNode }) {
  const [options, setOptions] = useState<ConfirmationOptions | null>(null)
  const pending = useRef<((value: string | null) => void) | null>(null)
  const dialog = useRef<HTMLDialogElement>(null)
  const initialFocus = useRef<HTMLButtonElement>(null)

  useEffect(() => {
    if (options && dialog.current) {
      dialog.current.showModal()
      initialFocus.current?.focus()
    }
  }, [options])

  function request(options: ConfirmationOptions) {
    if (pending.current) return Promise.resolve(null)
    return new Promise<string | null>((resolve) => {
      pending.current = resolve
      setOptions(options)
    })
  }

  function finish(value: string | null) {
    dialog.current?.close()
    const resolve = pending.current
    pending.current = null
    setOptions(null)
    resolve?.(value)
  }

  function submit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    finish(String(new FormData(event.currentTarget).get('reason') ?? ''))
  }

  return (
    <ConfirmationContext.Provider value={request}>
      {children}
      {options && (
        <dialog
          ref={dialog}
          className="confirmation-dialog"
          aria-labelledby="confirmation-title"
          aria-describedby={options.message ? 'confirmation-message' : undefined}
          onCancel={(event) => { event.preventDefault(); finish(null) }}
        >
          <form onSubmit={submit}>
            <h2 id="confirmation-title">{options.title}</h2>
            {options.message && <p id="confirmation-message">{options.message}</p>}
            {options.input && (
              <label>
                {options.input.label}
                <textarea name="reason" rows={3} defaultValue={options.input.initialValue} />
              </label>
            )}
            <div className="confirmation-actions">
              <button ref={initialFocus} type="button" onClick={() => finish(null)}>Quay lại</button>
              <button type="submit" className={options.danger ? 'confirmation-danger' : 'confirmation-primary'}>
                {options.action}
              </button>
            </div>
          </form>
        </dialog>
      )}
    </ConfirmationContext.Provider>
  )
}

export function useConfirmation() {
  const request = useContext(ConfirmationContext)
  if (!request) throw new Error('ConfirmationProvider is required')

  return {
    confirm: async (options: Omit<ConfirmationOptions, 'input'>) => (await request(options)) !== null,
    prompt: request,
  }
}
