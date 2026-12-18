import { useState } from 'react'
import type { FormEvent } from 'react'
import { Link } from 'react-router-dom'
import Field from '../components/ui/Field'
import ActionToast from '../components/ui/ActionToast'
import Spinner from '../components/ui/Spinner'
import { ROUTES } from '../constants/routes'
import { authService } from '../services/authService'
import { getErrorMessage } from '../utils/apiErrors'
import { isValidEmail } from '../utils/validation'

export default function ForgotPasswordPage() {
  const [email, setEmail] = useState('')
  const [error, setError] = useState('')
  const [notice, setNotice] = useState<{ kind: 'success' | 'error'; text: string } | null>(null)
  const [submitting, setSubmitting] = useState(false)

  async function submit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    if (!isValidEmail(email)) {
      setError('Nhập địa chỉ email hợp lệ.')
      return
    }
    setError('')
    setNotice(null)
    setSubmitting(true)
    try {
      const result = await authService.forgotPassword(email.trim())
      setNotice({ kind: 'success', text: result.message || 'Nếu email tồn tại, hướng dẫn đặt lại mật khẩu đã được gửi.' })
    } catch (requestError) {
      setNotice({ kind: 'error', text: getErrorMessage(requestError) })
    } finally {
      setSubmitting(false)
    }
  }

  return (
    <>
      <div className="card-topline"><Link className="back-link" to={ROUTES.LOGIN}>← Quay lại đăng nhập</Link><span className="quiet-number">HỖ TRỢ TÀI KHOẢN</span></div>
      <div className="card-heading">
        <span className="round-symbol" aria-hidden="true">↗</span>
        <h1>Đặt lại mật khẩu.</h1>
        <p>Nhập email đã đăng ký. Chúng tôi sẽ gửi hướng dẫn nếu tài khoản phù hợp.</p>
      </div>
      <ActionToast notice={notice} setNotice={setNotice} />
      <form className="auth-form" onSubmit={submit} noValidate>
        <Field id="forgot-email" label="Email đăng ký" value={email} onChange={setEmail} type="email" autoComplete="email" error={error} />
        <button className="primary-button" type="submit" disabled={submitting}>
          {submitting ? <><Spinner /> Đang gửi...</> : <>Gửi hướng dẫn <span aria-hidden="true">↗</span></>}
        </button>
      </form>
      <p className="card-footnote">Nhớ lại mật khẩu? <Link className="text-link" to={ROUTES.LOGIN}>Đăng nhập</Link></p>
    </>
  )
}
