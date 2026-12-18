import { useEffect, useRef, useState } from 'react'
import type { FormEvent } from 'react'
import { Link, useLocation } from 'react-router-dom'
import Field from '../components/ui/Field'
import ActionToast from '../components/ui/ActionToast'
import Spinner from '../components/ui/Spinner'
import { ROUTES } from '../constants/routes'
import { authService } from '../services/authService'
import { getErrorMessage } from '../utils/apiErrors'
import { isValidEmail } from '../utils/validation'

export default function VerificationPage() {
  const location = useLocation()
  const query = new URLSearchParams(location.search)
  const token = query.get('token') || ''
  const emailQuery = query.get('email') || ''
  const [email, setEmail] = useState(emailQuery)
  const [notice, setNotice] = useState<{ kind: 'success' | 'error'; text: string } | null>(null)
  const [sending, setSending] = useState(false)
  const [verifying, setVerifying] = useState(Boolean(token))
  const [verified, setVerified] = useState(false)
  const [emailError, setEmailError] = useState('')
  const verificationStarted = useRef(false)

  useEffect(() => {
    if (!token || verificationStarted.current) return
    verificationStarted.current = true
    authService.verifyEmail(token)
      .then((result) => {
        setVerified(true)
        setNotice({ kind: 'success', text: result.message || 'Email đã được xác thực. Bạn có thể đăng nhập.' })
      })
      .catch((error: unknown) => setNotice({ kind: 'error', text: getErrorMessage(error) }))
      .finally(() => setVerifying(false))
  }, [token])

  async function resend(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    if (!isValidEmail(email)) {
      setEmailError('Nhập địa chỉ email hợp lệ.')
      return
    }
    setEmailError('')
    setNotice(null)
    setSending(true)
    try {
      const result = await authService.resendVerification(email.trim())
      setNotice({ kind: 'success', text: result.message || 'Nếu email cần xác thực, liên kết mới đã được gửi.' })
    } catch (error) {
      setNotice({ kind: 'error', text: getErrorMessage(error) })
    } finally {
      setSending(false)
    }
  }

  return (
    <>
      <div className="card-topline"><Link className="back-link" to={ROUTES.LOGIN}>← Đăng nhập</Link><span className="quiet-number">XÁC THỰC TÀI KHOẢN</span></div>
      <div className="card-heading">
        <span className={`round-symbol${verified ? ' symbol-success' : ''}`} aria-hidden="true">{verified ? '✓' : '✉'}</span>
        <h1>{token ? (verifying ? 'Đang xác thực...' : verified ? 'Email đã sẵn sàng.' : 'Kiểm tra email.') : 'Kiểm tra hộp thư.'}</h1>
        <p>{token ? (verifying ? 'Đang xác nhận liên kết bảo mật của bạn.' : verified ? 'Tài khoản đã được kích hoạt. Hãy đăng nhập để tiếp tục.' : 'Liên kết có thể đã hết hạn hoặc được sử dụng. Bạn có thể yêu cầu gửi liên kết mới.') : email ? <>Chúng tôi đã tạo tài khoản cho <strong>{email}</strong>. Hãy mở email xác thực để kích hoạt.</> : 'Nhập email đã đăng ký để yêu cầu gửi lại liên kết kích hoạt.'}</p>
      </div>
      <ActionToast notice={notice} setNotice={setNotice} />
      {!verified && (
        <form className="auth-form" onSubmit={resend} noValidate>
          <Field id="verify-email" label="Email đăng ký" value={email} onChange={setEmail} type="email" autoComplete="email" error={emailError} />
          <button className="secondary-button" type="submit" disabled={sending}>
            {sending ? <><Spinner dark /> Đang gửi...</> : 'Gửi lại email xác thực'}
          </button>
        </form>
      )}
      <p className="card-footnote">{verified ? <Link className="text-link" to={ROUTES.LOGIN}>Đến trang đăng nhập</Link> : <>Đã xác thực rồi? <Link className="text-link" to={ROUTES.LOGIN}>Đăng nhập</Link></>}</p>
    </>
  )
}
