import { useState } from 'react'
import ActionToast from '../components/ui/ActionToast'
import Spinner from '../components/ui/Spinner'
import { ROLE_LABELS } from '../constants/app'
import { useAuthSession } from '../hooks/useAuthSession'
import { getErrorMessage } from '../utils/apiErrors'

export default function AuthenticatedPage() {
  const { session, logout } = useAuthSession()
  const [notice, setNotice] = useState<{ kind: 'success' | 'error'; text: string } | null>(null)
  const [signingOut, setSigningOut] = useState(false)

  if (!session) return null

  async function signOut() {
    setSigningOut(true)
    setNotice(null)
    try {
      await logout()
    } catch (error) {
      setNotice({ kind: 'error', text: getErrorMessage(error) })
    } finally {
      setSigningOut(false)
    }
  }

  const roleLabel = ROLE_LABELS[session.user.role] || session.user.role
  return (
    <>
      <div className="card-topline"><span className="eyebrow"><span className="eyebrow-mark" /> PHIÊN ĐĂNG NHẬP</span><span className="quiet-number">ĐÃ KẾT NỐI</span></div>
      <div className="card-heading">
        <span className="round-symbol symbol-success" aria-hidden="true">✓</span>
        <h1>Xin chào, {session.user.fullName}.</h1>
        <p>Bạn đã đăng nhập với vai trò {roleLabel}. Phiên hiện tại đã sẵn sàng.</p>
      </div>
      <ActionToast notice={notice} setNotice={setNotice} />
      <div className="session-summary"><span>{session.user.email}</span><span>{roleLabel}</span></div>
      <button className="secondary-button" type="button" onClick={signOut} disabled={signingOut}>
        {signingOut ? <><Spinner dark /> Đang đăng xuất...</> : 'Đăng xuất khỏi phiên này'}
      </button>
      <p className="card-footnote">Khu vực làm việc theo vai trò sẽ được mở khi các trang tương ứng sẵn sàng.</p>
    </>
  )
}
