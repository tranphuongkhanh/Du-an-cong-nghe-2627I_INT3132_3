import { Link } from 'react-router-dom'
import BrandMark from '../BrandMark'
import { ROUTES } from '../../constants/routes'

type PatientPage = 'home' | 'appointments' | 'profiles' | 'medical' | 'notifications' | 'account'
const items: Array<{ label: string; icon: string; route: string; page: PatientPage }> = [
  { label: 'Tổng quan', icon: '⌂', route: ROUTES.PATIENT_HOME, page: 'home' },
  { label: 'Lịch khám', icon: '▦', route: ROUTES.PATIENT_APPOINTMENTS, page: 'appointments' },
  { label: 'Hồ sơ người thân', icon: '♙', route: ROUTES.PATIENT_PROFILES, page: 'profiles' },
  { label: 'Hồ sơ y tế', icon: '▤', route: ROUTES.PATIENT_MEDICAL, page: 'medical' },
  { label: 'Thông báo', icon: '◉', route: ROUTES.PATIENT_NOTIFICATIONS, page: 'notifications' },
  { label: 'Tài khoản', icon: '○', route: ROUTES.PATIENT_ACCOUNT, page: 'account' },
]

export default function PatientSidebar({ fullName, email, activePage }: { fullName: string; email: string; activePage: PatientPage }) {
  return <aside className="admin-sidebar patient-sidebar"><div className="admin-sidebar-brand"><BrandMark to={ROUTES.PATIENT_HOME} /><span className="admin-unit">CỔNG BỆNH NHÂN</span></div><nav className="admin-nav" aria-label="Điều hướng bệnh nhân"><div className="admin-nav-group"><span className="admin-nav-heading">CHĂM SÓC CỦA TÔI</span>{items.map((item) => <Link key={item.page} className={'admin-nav-item' + (activePage === item.page ? ' active' : '')} to={item.route} aria-current={activePage === item.page ? 'page' : undefined}><span className="patient-nav-icon" aria-hidden="true">{item.icon}</span><span>{item.label}</span></Link>)}</div><div className="patient-sidebar-note"><strong>Cần trợ giúp?</strong><span>Liên hệ quầy lễ tân để được hỗ trợ đổi hoặc hủy lịch.</span></div></nav><div className="admin-sidebar-user"><span className="admin-avatar">{fullName.trim().charAt(0).toLocaleUpperCase('vi')}</span><span className="admin-user-copy"><strong>{fullName}</strong><small>{email}</small></span></div></aside>
}
