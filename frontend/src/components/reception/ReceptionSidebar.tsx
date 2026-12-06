import { Link } from 'react-router-dom'
import BrandMark from '../BrandMark'
import { ROUTES } from '../../constants/routes'

type ReceptionPage = 'appointments' | 'queue' | 'patients'

const links: Array<{ label: string; icon: string; route: string; page: ReceptionPage }> = [
  { label: 'Lịch hẹn', icon: '▦', route: ROUTES.RECEPTION_APPOINTMENTS, page: 'appointments' },
  { label: 'Hàng chờ', icon: '≡', route: ROUTES.RECEPTION_QUEUE, page: 'queue' },
  { label: 'Bệnh nhân', icon: '♙', route: ROUTES.RECEPTION_PATIENTS, page: 'patients' },
]

export default function ReceptionSidebar({ fullName, email, activePage }: { fullName: string; email: string; activePage: ReceptionPage }) {
  return <aside className="admin-sidebar"><div className="admin-sidebar-brand"><BrandMark to={ROUTES.RECEPTION_APPOINTMENTS} /><span className="admin-unit">KHU VỰC LỄ TÂN</span></div><nav className="admin-nav" aria-label="Điều hướng lễ tân"><div className="admin-nav-group"><span className="admin-nav-heading">QUẦY TIẾP ĐÓN</span>{links.map((link) => <Link key={link.page} className={'admin-nav-item' + (activePage === link.page ? ' active' : '')} to={link.route} aria-current={activePage === link.page ? 'page' : undefined}><span className="reception-nav-icon" aria-hidden="true">{link.icon}</span><span>{link.label}</span></Link>)}</div><div className="admin-nav-group"><span className="admin-nav-heading">HƯỚNG DẪN</span><div className="reception-sidebar-note">Tìm hồ sơ trước khi tạo hồ sơ mới để tránh trùng thông tin bệnh nhân.</div></div></nav><div className="admin-sidebar-user"><span className="admin-avatar">{fullName.trim().charAt(0).toLocaleUpperCase('vi')}</span><span className="admin-user-copy"><strong>{fullName}</strong><small>{email}</small></span></div></aside>
}
