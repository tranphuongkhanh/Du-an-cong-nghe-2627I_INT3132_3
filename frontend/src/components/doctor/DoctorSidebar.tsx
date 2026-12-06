import { Link } from 'react-router-dom'
import BrandMark from '../BrandMark'
import { ROUTES } from '../../constants/routes'

type Page = 'home' | 'appointments' | 'schedules' | 'profile'
const links: Array<{ title: string; icon: string; to: string; page: Page }> = [
  { title: 'Tổng quan', icon: '⌂', to: ROUTES.DOCTOR_HOME, page: 'home' },
  { title: 'Lịch khám', icon: '▦', to: ROUTES.DOCTOR_APPOINTMENTS, page: 'appointments' },
  { title: 'Lịch làm việc', icon: '◷', to: ROUTES.DOCTOR_SCHEDULES, page: 'schedules' },
  { title: 'Hồ sơ nghề nghiệp', icon: '▤', to: ROUTES.DOCTOR_PROFILE, page: 'profile' },
]

export default function DoctorSidebar({ fullName, email, activePage }: { fullName: string; email: string; activePage: Page }) {
  return <aside className="admin-sidebar doctor-sidebar"><div className="admin-sidebar-brand"><BrandMark to={ROUTES.DOCTOR_HOME} /><span className="admin-unit">KHÔNG GIAN BÁC SĨ</span></div><nav className="admin-nav" aria-label="Điều hướng bác sĩ"><div className="admin-nav-group"><span className="admin-nav-heading">CHĂM SÓC BỆNH NHÂN</span>{links.map((item) => <Link key={item.page} className={'admin-nav-item' + (activePage === item.page ? ' active' : '')} to={item.to} aria-current={activePage === item.page ? 'page' : undefined}><span className="doctor-nav-icon" aria-hidden="true">{item.icon}</span><span>{item.title}</span></Link>)}</div><div className="doctor-sidebar-note"><strong>Trong buổi khám</strong><span>Xem tiền sử, ghi nhận kết quả và lưu hướng dẫn điều trị vào hồ sơ bệnh nhân.</span></div></nav><div className="admin-sidebar-user"><span className="admin-avatar">{fullName.trim().charAt(0).toLocaleUpperCase('vi')}</span><span className="admin-user-copy"><strong>{fullName}</strong><small>{email}</small></span></div></aside>
}
