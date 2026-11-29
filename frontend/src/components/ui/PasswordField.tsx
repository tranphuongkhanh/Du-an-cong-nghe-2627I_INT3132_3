import Field from './Field'
import { usePasswordVisibility } from '../../hooks/usePasswordVisibility'

interface PasswordFieldProps {
  id: string
  label: string
  value: string
  onChange: (value: string) => void
  error?: string
  autoComplete: string
  hint?: string
}

function EyeIcon({ visible }: { visible: boolean }) {
  return visible ? (
    <svg aria-hidden="true" viewBox="0 0 24 24" fill="none">
      <path d="M3 3l18 18M10.6 10.7a2 2 0 002.7 2.7" stroke="currentColor" strokeWidth="1.7" strokeLinecap="round" />
      <path d="M9.9 5.2A10.7 10.7 0 0112 5c5.1 0 8.7 4.4 9.8 6.1a1.5 1.5 0 010 1.7 17 17 0 01-3.1 3.3M6.2 6.3a17.4 17.4 0 00-4 4.8 1.5 1.5 0 000 1.7C3.3 14.6 6.9 19 12 19c1 0 2-.2 2.9-.5" stroke="currentColor" strokeWidth="1.7" strokeLinecap="round" />
    </svg>
  ) : (
    <svg aria-hidden="true" viewBox="0 0 24 24" fill="none">
      <path d="M2.2 12s3.6-6.8 9.8-6.8S21.8 12 21.8 12 18.2 18.8 12 18.8 2.2 12 2.2 12z" stroke="currentColor" strokeWidth="1.7" />
      <circle cx="12" cy="12" r="3" stroke="currentColor" strokeWidth="1.7" />
    </svg>
  )
}

export default function PasswordField({ id, label, value, onChange, error, autoComplete, hint }: PasswordFieldProps) {
  const { visible, toggleVisibility } = usePasswordVisibility()

  return (
    <div className="password-field-wrap">
      <Field
        id={id}
        label={label}
        value={value}
        onChange={onChange}
        type={visible ? 'text' : 'password'}
        autoComplete={autoComplete}
        error={error}
        suffix={(
          <button className="icon-button password-toggle" type="button" onClick={toggleVisibility} aria-label={visible ? 'Ẩn mật khẩu' : 'Hiện mật khẩu'}>
            <EyeIcon visible={visible} />
          </button>
        )}
      />
      {hint && !error && <p className="field-hint">{hint}</p>}
    </div>
  )
}
