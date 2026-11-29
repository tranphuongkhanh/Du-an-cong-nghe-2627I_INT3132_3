import { Link } from 'react-router-dom'
import type { ReactNode } from 'react'
import BrandMark from '../BrandMark'
import { ROUTES } from '../../constants/routes'

type IconName = 'overview' | 'calendar' | 'people' | 'doctor' | 'catalog' | 'settings' | 'activity'

const managementItems: Array<{ label: string; icon: IconName; target?: string; route?: string }> = [
  { label: 'Lịch hẹn gần đây', icon: 'calendar', target: '#recent-appointments' },
  { label: 'Bác sĩ', icon: 'doctor', route: ROUTES.ADMIN_DOCTORS },
  { label: 'Nhân viên', icon: 'people', route: ROUTES.ADMIN_STAFF },
  { label: 'Bệnh nhân', icon: 'people' },
  { label: 'Chuyên khoa', icon: 'catalog', route: ROUTES.ADMIN_SPECIALTIES },
  { label: 'Doanh thu', icon: 'activity', target: '#revenue' },
]

const systemItems: Array<{ label: string; icon: IconName }> = [
  { label: 'Cấu hình', icon: 'settings' },
  { label: 'Nhật ký hoạt động', icon: 'activity' },
]

function NavIcon({ name }: { name: IconName }) {
  const common = { fill: 'none', stroke: 'currentColor', strokeWidth: 1.7, strokeLinecap: 'round' as const, strokeLinejoin: 'round' as const }
  const paths: Record<IconName, ReactNode> = {
    overview: <><rect x="3.5" y="3.5" width="7" height="7" rx="1.5" /><rect x="13.5" y="3.5" width="7" height="7" rx="1.5" /><rect x="3.5" y="13.5" width="7" height="7" rx="1.5" /><rect x="13.5" y="13.5" width="7" height="7" rx="1.5" /></>,
    calendar: <><rect x="3" y="5" width="18" height="16" rx="2" /><path d="M7 3v4M17 3v4M3 10h18M7 14h3M7 17h6" /></>,
    people: <><circle cx="9" cy="8" r="3" /><path d="M3.5 20v-1.5a5.5 5.5 0 0111 0V20zM16 5.5a3 3 0 010 5.8M17 14a4 4 0 013.5 4v2h-4" /></>,
    doctor: <><path d="M8 4h8M10 4v4a2 2 0 004 0V4M7 8v2a5 5 0 0010 0V8M12 15v2a4 4 0 004 4h1" /><circle cx="19" cy="21" r="1" /></>,
    catalog: <><rect x="4" y="4" width="16" height="16" rx="2" /><path d="M8 9h8M8 13h8M8 17h4" /></>,
    settings: <><circle cx="12" cy="12" r="3" /><path d="M19.4 15a1.7 1.7 0 00.3 1.9l.1.1-1.8 1.8-.1-.1a1.7 1.7 0 00-1.9-.3 1.7 1.7 0 00-1 1.5v.2h-2.6v-.2a1.7 1.7 0 00-1-1.5 1.7 1.7 0 00-1.9.3l-.1.1-1.8-1.8.1-.1A1.7 1.7 0 008 15a1.7 1.7 0 00-1.5-1H6.3v-2.6h.2A1.7 1.7 0 008 10a1.7 1.7 0 00-.3-1.9l-.1-.1 1.8-1.8.1.1a1.7 1.7 0 001.9.3 1.7 1.7 0 001-1.5v-.2H15v.2a1.7 1.7 0 001 1.5 1.7 1.7 0 001.9-.3l.1-.1 1.8 1.8-.1.1a1.7 1.7 0 00-.3 1.9 1.7 1.7 0 001.5 1h.2v2.6h-.2a1.7 1.7 0 00-1.5 1z" /></>,
    activity: <><path d="M3 12h4l2.5-6 4.5 12 2.5-6H21" /></>,
  }

  return <svg aria-hidden="true" viewBox="0 0 24 24" {...common}>{paths[name]}</svg>
}

function DisabledNavItem({ label, icon }: { label: string; icon: IconName }) {
  return (
    <button className="admin-nav-item admin-nav-disabled" type="button" disabled title="Mục này chưa được triển khai">
      <NavIcon name={icon} /><span>{label}</span>
    </button>
  )
}

function SectionNavItem({ label, icon, target }: { label: string; icon: IconName; target: string }) {
  return <Link className="admin-nav-item" to={`${ROUTES.ADMIN_DASHBOARD}${target}`}><NavIcon name={icon} /><span>{label}</span></Link>
}

function RouteNavItem({ label, icon, route, active }: { label: string; icon: IconName; route: string; active: boolean }) {
  return <Link className={`admin-nav-item${active ? ' active' : ''}`} to={route} aria-current={active ? 'page' : undefined}><NavIcon name={icon} /><span>{label}</span></Link>
}

export default function AdminSidebar({ fullName, email, activePage }: { fullName: string; email: string; activePage: 'dashboard' | 'specialties' | 'doctors' | 'staff' }) {
  return (
    <aside className="admin-sidebar">
      <div className="admin-sidebar-brand"><BrandMark to={ROUTES.ADMIN_DASHBOARD} /><span className="admin-unit">HỆ THỐNG QUẢN TRỊ</span></div>
      <nav className="admin-nav" aria-label="Điều hướng quản trị">
        <div className="admin-nav-group">
          <span className="admin-nav-heading">KHÔNG GIAN LÀM VIỆC</span>
          <RouteNavItem label="Tổng quan" icon="overview" route={ROUTES.ADMIN_DASHBOARD} active={activePage === 'dashboard'} />
        </div>
        <div className="admin-nav-group">
          <span className="admin-nav-heading">QUẢN LÝ</span>
          {managementItems.map((item) => item.route
            ? <RouteNavItem key={item.label} label={item.label} icon={item.icon} route={item.route} active={item.route === ROUTES.ADMIN_SPECIALTIES ? activePage === 'specialties' : item.route === ROUTES.ADMIN_DOCTORS ? activePage === 'doctors' : activePage === 'staff'} />
            : item.target
              ? <SectionNavItem key={item.label} label={item.label} icon={item.icon} target={item.target} />
              : <DisabledNavItem key={item.label} label={item.label} icon={item.icon} />)}
        </div>
        <div className="admin-nav-group">
          <span className="admin-nav-heading">HỆ THỐNG</span>
          {systemItems.map((item) => <DisabledNavItem key={item.label} {...item} />)}
        </div>
      </nav>
      <div className="admin-sidebar-user">
        <span className="admin-avatar">{fullName.trim().charAt(0).toLocaleUpperCase('vi')}</span>
        <span className="admin-user-copy"><strong>{fullName}</strong><small>{email}</small></span>
        <span className="admin-user-menu" aria-hidden="true">···</span>
      </div>
    </aside>
  )
}
