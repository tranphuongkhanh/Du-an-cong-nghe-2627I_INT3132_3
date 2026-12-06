import { useState } from 'react'
import type { ReactNode } from 'react'
import { useNavigate } from 'react-router-dom'
import NoticeBox from '../components/ui/NoticeBox'
import Spinner from '../components/ui/Spinner'
import DoctorSidebar from '../components/doctor/DoctorSidebar'
import { ROLE_LABELS } from '../constants/app'
import { ROUTES } from '../constants/routes'
import { useAuthSession } from '../hooks/useAuthSession'
import { getErrorMessage } from '../utils/apiErrors'
import '../styles/admin.css'
import '../styles/admin-workspace.css'
import '../styles/doctor.css'

type DoctorPage = 'home' | 'appointments' | 'schedules' | 'profile'
export default function DoctorLayout({ title, activePage, children }: { title: string; activePage: DoctorPage; children: ReactNode }) {
  const { session, logout } = useAuthSession()
  const navigate = useNavigate()
  const [error, setError] = useState('')
  const [busy, setBusy] = useState(false)
  if (!session) return null
  async function signOut() {
    setBusy(true); setError('')
    try { await logout(); navigate(ROUTES.LOGIN, { replace: true }) }
    catch (reason) { setError(getErrorMessage(reason)) }
    finally { setBusy(false) }
  }
  return <main className="admin-shell"><DoctorSidebar fullName={session.user.fullName} email={session.user.email} activePage={activePage} /><section className="admin-main"><header className="admin-topbar"><div className="admin-breadcrumb"><span>Bác sĩ</span><span aria-hidden="true">/</span><strong>{title}</strong></div><div className="admin-top-actions"><span className="admin-current-role"><span className="online-dot" />{ROLE_LABELS.DOCTOR}</span><button className="admin-logout" type="button" onClick={signOut} disabled={busy}>{busy ? <Spinner dark /> : <span aria-hidden="true">↗</span>} Đăng xuất</button></div></header><div className="admin-content"><NoticeBox notice={error ? { kind: 'error', text: error } : null} />{children}</div></section></main>
}
