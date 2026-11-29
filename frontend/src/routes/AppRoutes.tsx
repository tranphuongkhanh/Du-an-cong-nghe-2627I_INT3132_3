import { Navigate, Route, Routes, useLocation } from 'react-router-dom'
import AuthLayout from '../layouts/AuthLayout'
import AuthenticatedPage from '../pages/AuthenticatedPage'
import AdminDashboardPage from '../pages/AdminDashboardPage'
import AdminSpecialtiesPage from '../pages/AdminSpecialtiesPage'
import AdminDoctorsPage from '../pages/AdminDoctorsPage'
import AdminStaffPage from '../pages/AdminStaffPage'
import ForgotPasswordPage from '../pages/ForgotPasswordPage'
import LoginPage from '../pages/LoginPage'
import RegisterPage from '../pages/RegisterPage'
import ResetPasswordPage from '../pages/ResetPasswordPage'
import VerificationPage from '../pages/VerificationPage'
import { ROUTES } from '../constants/routes'
import { useAuthSession } from '../hooks/useAuthSession'
import Spinner from '../components/ui/Spinner'

export default function AppRoutes() {
  const { session, ready } = useAuthSession()
  const location = useLocation()

  if (!ready) {
    return <main className="auth-page"><section className="auth-card auth-loading"><Spinner dark /><span>Đang kiểm tra phiên đăng nhập...</span></section></main>
  }

  if (session) {
    if (session.user.role === 'ADMIN') {
      if (location.pathname === ROUTES.ADMIN_SPECIALTIES) return <AdminSpecialtiesPage />
      if (location.pathname === ROUTES.ADMIN_DOCTORS) return <AdminDoctorsPage />
      if (location.pathname === ROUTES.ADMIN_STAFF) return <AdminStaffPage />
      return <AdminDashboardPage />
    }
    return <AuthLayout><AuthenticatedPage /></AuthLayout>
  }

  return (
    <Routes>
      <Route path={ROUTES.LOGIN} element={<AuthLayout><LoginPage /></AuthLayout>} />
      <Route path={ROUTES.REGISTER} element={<AuthLayout wide><RegisterPage /></AuthLayout>} />
      <Route path={ROUTES.FORGOT_PASSWORD} element={<AuthLayout><ForgotPasswordPage /></AuthLayout>} />
      <Route path={ROUTES.VERIFY_EMAIL} element={<AuthLayout><VerificationPage /></AuthLayout>} />
      <Route path={ROUTES.RESET_PASSWORD} element={<AuthLayout><ResetPasswordPage /></AuthLayout>} />
      <Route path="*" element={<Navigate replace to={ROUTES.LOGIN} />} />
    </Routes>
  )
}
