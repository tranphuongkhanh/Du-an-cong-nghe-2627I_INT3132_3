import { useState } from 'react'
import type { FormEvent } from 'react'
import { Link, useLocation, useNavigate } from 'react-router-dom'
import PasswordField from '../components/ui/PasswordField'
import ActionToast from '../components/ui/ActionToast'
import Spinner from '../components/ui/Spinner'
import { ROUTES } from '../constants/routes'
import { authService } from '../services/authService'
import { getErrorMessage } from '../utils/apiErrors'
import { isValidPassword } from '../utils/validation'

export default function ResetPasswordPage() {
  const location = useLocation()
  const navigate = useNavigate()
  const token = new URLSearchParams(location.search).get('token') || ''
  const [password, setPassword] = useState('')
  const [confirmPassword, setConfirmPassword] = useState('')
  const [errors, setErrors] = useState<Record<string, string>>({})
  const [notice, setNotice] = useState<{ kind: 'success' | 'error'; text: string } | null>(null)
  const [submitting, setSubmitting] = useState(false)

  async function submit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    const nextErrors: Record<string, string> = {}
    if (!isValidPassword(password)) nextErrors.password = 'Mật khẩu cần có ít nhất 6 ký tự.'
    if (password !== confirmPassword) nextErrors.confirmPassword = 'Mật khẩu nhập lại chưa khớp.'
    setErrors(nextErrors)
    if (!token) {
      setNotice({ kind: 'error', text: 'Liên kết đặt lại mật khẩu không hợp lệ hoặc thiếu mã xác nhận.' })
      return
    }
    setNotice(null)
    if (Object.keys(nextErrors).length) return
    setSubmitting(true)
    try {
      const result = await authService.resetPassword(token, password)
      setNotice({ kind: 'success', text: result.message || 'Mật khẩu đã được cập nhật. Hãy đăng nhập lại.' })
      window.setTimeout(() => navigate(ROUTES.LOGIN, { replace: true }), 1800)
    } catch (error) {
      setNotice({ kind: 'error', text: getErrorMessage(error) })
    } finally {
      setSubmitting(false)
    }
  }

  return (
    <>
      <div className="card-topline"><Link className="back-link" to={ROUTES.LOGIN}>← Quay lại đăng nhập</Link><span className="quiet-number">ĐẶT LẠI MẬT KHẨU</span></div>
      <div className="card-heading">
        <h1>Tạo mật khẩu mới.</h1>
        <p>Chọn mật khẩu mới để bảo vệ tài khoản của bạn.</p>
      </div>
      <ActionToast notice={notice} setNotice={setNotice} />
      <form className="auth-form" onSubmit={submit} noValidate>
        <PasswordField id="reset-password" label="Mật khẩu mới" value={password} onChange={setPassword} autoComplete="new-password" error={errors.password} hint="Tối thiểu 6 ký tự." />
        <PasswordField id="reset-password-confirm" label="Nhập lại mật khẩu mới" value={confirmPassword} onChange={setConfirmPassword} autoComplete="new-password" error={errors.confirmPassword} />
        <button className="primary-button" type="submit" disabled={submitting || !token}>
          {submitting ? <><Spinner /> Đang cập nhật...</> : <>Cập nhật mật khẩu <span aria-hidden="true">↗</span></>}
        </button>
      </form>
    </>
  )
}
