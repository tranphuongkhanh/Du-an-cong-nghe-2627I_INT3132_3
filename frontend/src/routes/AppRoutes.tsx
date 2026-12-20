import { lazy, Suspense } from 'react'
import { matchPath, Navigate, Route, Routes, useLocation } from 'react-router-dom'
import AuthLayout from '../layouts/AuthLayout'
import AuthenticatedPage from '../pages/AuthenticatedPage'
import AdminDashboardPage from '../pages/AdminDashboardPage'
import AdminAppointmentsPage from '../pages/AdminAppointmentsPage'
import AdminPatientsPage from '../pages/AdminPatientsPage'
import AdminSpecialtiesPage from '../pages/AdminSpecialtiesPage'
import AdminServicesPage from '../pages/AdminServicesPage'
import AdminDoctorsPage from '../pages/AdminDoctorsPage'
import AdminDoctorSchedulesPage from '../pages/AdminDoctorSchedulesPage'
import AdminStaffPage from '../pages/AdminStaffPage'
import AdminRefundsPage from '../pages/AdminRefundsPage'
import AdminConfigPage from '../pages/AdminConfigPage'
import AdminAuditLogsPage from '../pages/AdminAuditLogsPage'
import ReceptionAppointmentsPage from '../pages/ReceptionAppointmentsPage'
import ReceptionQueuePage from '../pages/ReceptionQueuePage'
import ReceptionPatientsPage from '../pages/ReceptionPatientsPage'
import PatientHomePage from '../pages/PatientHomePage'
import PatientAppointmentsPage from '../pages/PatientAppointmentsPage'
import PatientProfilesPage from '../pages/PatientProfilesPage'
import PatientMedicalRecordsPage from '../pages/PatientMedicalRecordsPage'
import PatientNotificationsPage from '../pages/PatientNotificationsPage'
import PatientAccountPage from '../pages/PatientAccountPage'
import DoctorHomePage from '../pages/DoctorHomePage'
import DoctorAppointmentsPage from '../pages/DoctorAppointmentsPage'
import DoctorSchedulesPage from '../pages/DoctorSchedulesPage'
import DoctorProfilePage from '../pages/DoctorProfilePage'
import ForgotPasswordPage from '../pages/ForgotPasswordPage'
import LoginPage from '../pages/LoginPage'
import RegisterPage from '../pages/RegisterPage'
import ResetPasswordPage from '../pages/ResetPasswordPage'
import VerificationPage from '../pages/VerificationPage'
import { ROUTES } from '../constants/routes'
import { useAuthSession } from '../hooks/useAuthSession'
import Spinner from '../components/ui/Spinner'

const PublicCatalogPage = lazy(() => import('../pages/PublicCatalogPage'))

export default function AppRoutes() {
  const { session, ready } = useAuthSession()
  const location = useLocation()

  if (!ready) {
    return <main className="auth-page"><section className="auth-card auth-loading"><Spinner dark /><span>Đang kiểm tra phiên đăng nhập...</span></section></main>
  }

  const publicDoctorPath = `${ROUTES.PUBLIC_DOCTORS}/:id`
  if ((!session && location.pathname === ROUTES.PUBLIC_HOME) ||
      [ROUTES.PUBLIC_SPECIALTIES, ROUTES.PUBLIC_DOCTORS, publicDoctorPath].some(path => matchPath(path, location.pathname))) {
    return <Suspense fallback={<main className="auth-page"><section className="auth-card auth-loading"><Spinner dark /><span>Đang tải trang...</span></section></main>}>
      <PublicCatalogPage />
    </Suspense>
  }

  if (session) {
    if (session.user.role === 'ADMIN') {
      if (location.pathname === ROUTES.ADMIN_APPOINTMENTS) return <AdminAppointmentsPage />
      if (location.pathname === ROUTES.ADMIN_PATIENTS) return <AdminPatientsPage />
      if (location.pathname === ROUTES.ADMIN_SPECIALTIES) return <AdminSpecialtiesPage />
      if (location.pathname === ROUTES.ADMIN_SERVICES) return <AdminServicesPage />
      if (location.pathname === ROUTES.ADMIN_DOCTORS) return <AdminDoctorsPage />
      if (location.pathname === ROUTES.ADMIN_DOCTOR_SCHEDULES) return <AdminDoctorSchedulesPage />
      if (location.pathname === ROUTES.ADMIN_STAFF) return <AdminStaffPage />
      if (location.pathname === ROUTES.ADMIN_REFUNDS) return <AdminRefundsPage />
      if (location.pathname === ROUTES.ADMIN_CONFIG) return <AdminConfigPage />
      if (location.pathname === ROUTES.ADMIN_AUDIT_LOGS) return <AdminAuditLogsPage />
      return <AdminDashboardPage />
    }
    if (session.user.role === 'RECEPTIONIST') {
      if (location.pathname === ROUTES.RECEPTION_QUEUE) return <ReceptionQueuePage />
      if (location.pathname === ROUTES.RECEPTION_PATIENTS) return <ReceptionPatientsPage />
      return <ReceptionAppointmentsPage />
    }
    if (session.user.role === 'PATIENT') {
      if (location.pathname === ROUTES.PAYMENT_RETURN) return <Navigate replace to={ROUTES.PATIENT_APPOINTMENTS} />
      if (location.pathname === ROUTES.PATIENT_APPOINTMENTS) return <PatientAppointmentsPage />
      if (location.pathname === ROUTES.PATIENT_PROFILES) return <PatientProfilesPage />
      if (location.pathname === ROUTES.PATIENT_MEDICAL) return <PatientMedicalRecordsPage />
      if (location.pathname === ROUTES.PATIENT_NOTIFICATIONS) return <PatientNotificationsPage />
      if (location.pathname === ROUTES.PATIENT_ACCOUNT) return <PatientAccountPage />
      return <PatientHomePage />
    }
    if (session.user.role === 'DOCTOR') {
      if (location.pathname === ROUTES.DOCTOR_APPOINTMENTS) return <DoctorAppointmentsPage />
      if (location.pathname === ROUTES.DOCTOR_SCHEDULES) return <DoctorSchedulesPage />
      if (location.pathname === ROUTES.DOCTOR_PROFILE) return <DoctorProfilePage />
      return <DoctorHomePage />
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
