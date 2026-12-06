import { useState } from 'react'
import type { ReactNode } from 'react'
import { useNavigate } from 'react-router-dom'
import NoticeBox from '../components/ui/NoticeBox'
import Spinner from '../components/ui/Spinner'
import AdminSidebar from '../components/admin/AdminSidebar'
import { ROLE_LABELS } from '../constants/app'
import { ROUTES } from '../constants/routes'
import { useAuthSession } from '../hooks/useAuthSession'
import { getErrorMessage } from '../utils/apiErrors'
import '../styles/admin.css'
import '../styles/admin-workspace.css'

export default function AdminLayout({
  title, activePage, children,
}: {
  title: string
  activePage: 'dashboard' | 'appointments' | 'patients' | 'specialties' | 'services' | 'doctors' | 'schedules' | 'staff' | 'refunds' | 'config' | 'audit'
  children: ReactNode
}) {
  const { session, logout } = useAuthSession()
  const navigate = useNavigate()
  const [logoutError, setLogoutError] = useState('')
  const [signingOut, setSigningOut] = useState(false)

  if (!session) return null

  async function signOut() {
    setSigningOut(true)
    setLogoutError('')
    try {
      await logout()
      navigate(ROUTES.LOGIN, { replace: true })
    } catch (error) {
      setLogoutError(getErrorMessage(error))
    } finally {
      setSigningOut(false)
    }
  }

  return (
    <main className="admin-shell">
      <AdminSidebar fullName={session.user.fullName} email={session.user.email} activePage={activePage} />
      <section className="admin-main">
        <header className="admin-topbar">
          <div className="admin-breadcrumb"><span>Quản trị</span><span aria-hidden="true">/</span><strong>{title}</strong></div>
          <div className="admin-top-actions">
            <span className="admin-current-role"><span className="online-dot" /> {ROLE_LABELS[session.user.role] || session.user.role}</span>
            <button className="admin-logout" type="button" onClick={signOut} disabled={signingOut}>
              {signingOut ? <Spinner dark /> : <span aria-hidden="true">↗</span>} Đăng xuất
            </button>
          </div>
        </header>
        <div className="admin-content">
          <NoticeBox notice={logoutError ? { kind: 'error', text: logoutError } : null} />
          {children}
        </div>
      </section>
    </main>
  )
}
