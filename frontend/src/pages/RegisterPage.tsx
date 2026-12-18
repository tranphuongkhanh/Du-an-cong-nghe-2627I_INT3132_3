import { useState } from 'react'
import type { FormEvent } from 'react'
import { Link, useNavigate } from 'react-router-dom'
import AuthTabs from '../components/auth/AuthTabs'
import Field from '../components/ui/Field'
import ActionToast from '../components/ui/ActionToast'
import PasswordField from '../components/ui/PasswordField'
import Spinner from '../components/ui/Spinner'
import { ROUTES } from '../constants/routes'
import { authService } from '../services/authService'
import { getErrorMessage, getFieldErrors } from '../utils/apiErrors'
import { isValidEmail, isValidPassword, isValidVietnamesePhone } from '../utils/validation'

export default function RegisterPage() {
  const navigate = useNavigate()
  const [fullName, setFullName] = useState('')
  const [email, setEmail] = useState('')
  const [phone, setPhone] = useState('')
  const [password, setPassword] = useState('')
  const [confirmPassword, setConfirmPassword] = useState('')
  const [errors, setErrors] = useState<Record<string, string>>({})
  const [notice, setNotice] = useState<{ kind: 'success' | 'error'; text: string } | null>(null)
  const [submitting, setSubmitting] = useState(false)

  async function submit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    const nextErrors: Record<string, string> = {}
    if (!fullName.trim()) nextErrors.fullName = 'Nhập họ và tên của bạn.'
    else if (fullName.trim().length > 150) nextErrors.fullName = 'Họ và tên tối đa 150 ký tự.'
    if (!isValidEmail(email)) nextErrors.email = 'Nhập địa chỉ email hợp lệ.'
    if (!isValidVietnamesePhone(phone)) nextErrors.phone = 'Số điện thoại gồm 9 đến 12 chữ số và bắt đầu bằng 0.'
    if (!isValidPassword(password)) nextErrors.password = 'Mật khẩu cần có ít nhất 6 ký tự.'
    if (confirmPassword !== password) nextErrors.confirmPassword = 'Mật khẩu nhập lại chưa khớp.'
    setErrors(nextErrors)
    setNotice(null)
    if (Object.keys(nextErrors).length) return

    setSubmitting(true)
    try {
      await authService.register({ email: email.trim(), phone: phone.trim(), fullName: fullName.trim(), password })
      navigate(ROUTES.LOGIN, { replace: true, state: { registrationComplete: true } })
    } catch (error) {
      setNotice({ kind: 'error', text: getErrorMessage(error) })
      setErrors((current) => ({ ...current, ...getFieldErrors(error) }))
    } finally {
      setSubmitting(false)
    }
  }

  return (
    <>
      <div className="card-heading compact-heading">
        <h1>Tạo tài khoản mới.</h1>
      </div>
      <AuthTabs active="register" />
      <ActionToast notice={notice} setNotice={setNotice} />
      <form className="auth-form register-form" onSubmit={submit} noValidate>
        <Field id="fullName" label="Họ và tên" value={fullName} onChange={setFullName} autoComplete="name" error={errors.fullName} />
        <div className="field-grid">
          <Field id="email" label="Email" value={email} onChange={setEmail} type="email" autoComplete="email" error={errors.email} />
          <Field id="phone" label="Số điện thoại" value={phone} onChange={setPhone} type="tel" autoComplete="tel" error={errors.phone} />
        </div>
        <div className="field-grid">
          <PasswordField id="new-password" label="Mật khẩu" value={password} onChange={setPassword} autoComplete="new-password" error={errors.password} hint="Tối thiểu 6 ký tự." />
          <PasswordField id="confirm-password" label="Nhập lại mật khẩu" value={confirmPassword} onChange={setConfirmPassword} autoComplete="new-password" error={errors.confirmPassword} />
        </div>
        <button className="primary-button" type="submit" disabled={submitting}>
          {submitting ? <><Spinner /> Đang tạo tài khoản...</> : <>Tạo tài khoản <span aria-hidden="true">↗</span></>}
        </button>
      </form>
      <p className="card-footnote">Đã có tài khoản? <Link className="text-link" to={ROUTES.LOGIN}>Đăng nhập</Link></p>
    </>
  )
}
