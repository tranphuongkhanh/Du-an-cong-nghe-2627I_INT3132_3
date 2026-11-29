import { Link } from 'react-router-dom'
import { ROUTES } from '../../constants/routes'

export default function AuthTabs({ active }: { active: 'login' | 'register' }) {
  return (
    <div className="auth-tabs" role="tablist" aria-label="Chọn hình thức tài khoản">
      <Link role="tab" aria-selected={active === 'login'} className={active === 'login' ? 'active' : ''} to={ROUTES.LOGIN}>Đăng nhập</Link>
      <Link role="tab" aria-selected={active === 'register'} className={active === 'register' ? 'active' : ''} to={ROUTES.REGISTER}>Đăng ký</Link>
    </div>
  )
}
