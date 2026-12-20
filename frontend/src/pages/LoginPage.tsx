import { useState } from 'react'
import type { FormEvent } from 'react'
import { Link, useLocation, useNavigate } from 'react-router-dom'
import AuthTabs from '../components/auth/AuthTabs'
import Field from '../components/ui/Field'
import ActionToast from '../components/ui/ActionToast'
import PasswordField from '../components/ui/PasswordField'
import Spinner from '../components/ui/Spinner'
import { ROUTES } from '../constants/routes'
import { useAuthSession } from '../hooks/useAuthSession'
import type { BookingLookup } from '../services/patientService'
import { getErrorMessage, getFieldErrors } from '../utils/apiErrors'

export default function LoginPage() {
  const { login } = useAuthSession()
  const navigate = useNavigate()
  const location = useLocation()
  const bookingLookup = location.state?.bookingLookup as BookingLookup | undefined
  const [identifier, setIdentifier] = useState('')
  const [password, setPassword] = useState('')
  const [errors, setErrors] = useState<Record<string, string>>({})
  const [notice, setNotice] = useState<{ kind: 'success' | 'error'; text: string } | null>(() => {
    const state = location.state as { registrationComplete?: boolean } | null
    return state?.registrationComplete ? { kind: 'success', text: 'Tài khoản đã được tạo. Bạn có thể đăng nhập ngay.' } : null
  })
  const [submitting, setSubmitting] = useState(false)
  const [requiresVerification, setRequiresVerification] = useState(false)

  async function submit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    const nextErrors: Record<string, string> = {}
    if (!identifier.trim()) nextErrors.identifier = 'Nhập email hoặc số điện thoại của bạn.'
    if (!password) nextErrors.password = 'Nhập mật khẩu để tiếp tục.'
    setErrors(nextErrors)
    setNotice(null)
    setRequiresVerification(false)
    if (Object.keys(nextErrors).length) return

    setSubmitting(true)
    try {
      const account = await login(identifier.trim(), password)
      if (account.user.role === 'PATIENT' && bookingLookup) {
        navigate(ROUTES.PATIENT_APPOINTMENTS, { replace: true, state: { bookingLookup } })
      } else {
        navigate(account.user.role === 'ADMIN' ? ROUTES.ADMIN_DASHBOARD : ROUTES.LOGIN, { replace: true })
      }
    } catch (error) {
      const message = getErrorMessage(error)
      setNotice({ kind: 'error', text: message })
      if (message.toLocaleLowerCase('vi').includes('chưa được kích hoạt')) {
        setRequiresVerification(true)
        setErrors((current) => ({ ...current, verificationEmail: identifier.includes('@') ? identifier.trim() : '' }))
      }
      setErrors((current) => ({ ...current, ...getFieldErrors(error) }))
    } finally {
      setSubmitting(false)
    }
  }

  return (
    <>
      <div className="card-heading">
        <h1>Rất vui được gặp lại.</h1>
      </div>
      <AuthTabs active="login" />
      <ActionToast notice={notice} setNotice={setNotice} />
      <form className="auth-form" onSubmit={submit} noValidate>
        <Field id="identifier" label="Email hoặc số điện thoại" value={identifier} onChange={setIdentifier} autoComplete="username" error={errors.identifier} />
        <div className="password-row">
          <PasswordField id="password" label="Mật khẩu" value={password} onChange={setPassword} autoComplete="current-password" error={errors.password} />
          <Link className="text-link forgot-link" to={ROUTES.FORGOT_PASSWORD}>Quên mật khẩu?</Link>
        </div>
        {requiresVerification && <Link className="resend-inline" to={errors.verificationEmail ? `${ROUTES.VERIFY_EMAIL}?email=${encodeURIComponent(errors.verificationEmail)}` : ROUTES.VERIFY_EMAIL}>Gửi lại email xác thực</Link>}
        <button className="primary-button" type="submit" disabled={submitting}>
          {submitting ? <><Spinner /> Đang đăng nhập...</> : <>Đăng nhập <span aria-hidden="true">↗</span></>}
        </button>
      </form>
      <p className="card-footnote">Chưa có tài khoản? <Link className="text-link" to={ROUTES.REGISTER}>Tạo tài khoản</Link></p>
    </>
  )
}
