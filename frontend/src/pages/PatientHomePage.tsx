import { useEffect, useState } from 'react'
import { Link } from 'react-router-dom'
import NoticeBox from '../components/ui/NoticeBox'
import { PatientEmpty, PatientHeading, PatientStatus } from '../components/patient/PatientUi'
import PatientLayout from '../layouts/PatientLayout'
import { ROUTES } from '../constants/routes'
import { useAuthSession } from '../hooks/useAuthSession'
import { patientService } from '../services/patientService'
import type { Appointment, MedicalRecord, PatientProfile } from '../services/patientService'
import { formatClinicDateTime } from '../utils/dates'
import { getErrorMessage } from '../utils/apiErrors'

export default function PatientHomePage() {
  const { session } = useAuthSession()
  const token = session?.accessToken || ''
  const [appointments, setAppointments] = useState<Appointment[]>([])
  const [profiles, setProfiles] = useState<PatientProfile[]>([])
  const [records, setRecords] = useState<MedicalRecord[]>([])
  const [unread, setUnread] = useState(0)
  const [error, setError] = useState('')

  useEffect(() => {
    if (!token) return
    let active = true
    Promise.all([
      patientService.appointments(token), patientService.profiles(token),
      patientService.medicalRecords(token), patientService.unreadCount(token),
    ]).then(([appointmentsResult, profilesResult, recordsResult, unreadResult]) => {
      if (!active) return
      setAppointments(appointmentsResult.data || [])
      setProfiles(profilesResult.data || [])
      setRecords(recordsResult.data || [])
      setUnread(unreadResult.data || 0)
    }).catch((reason: unknown) => { if (active) setError(getErrorMessage(reason)) })
    return () => { active = false }
  }, [token])

  const now = Date.now()
  const upcoming = appointments.filter((item) => ['PENDING', 'CONFIRMED'].includes(item.status) && new Date(item.startTime).getTime() >= now)
    .sort((a, b) => a.startTime.localeCompare(b.startTime))
  const next = upcoming[0]

  return <PatientLayout title="Tổng quan" activePage="home">
    <PatientHeading title={`Xin chào, ${session?.user.fullName?.split(' ').slice(-1)[0] || 'bạn'}`} description="Sắp xếp lịch khám và theo dõi thông tin chăm sóc sức khỏe của bạn." action={<Link className="patient-primary" to={ROUTES.PATIENT_APPOINTMENTS}>＋ Đặt lịch khám</Link>} />
    <NoticeBox notice={error ? { kind: 'error', text: error } : null} />
    <div className="patient-metrics">
      <article><span>Hồ sơ bệnh nhân</span><strong>{profiles.length}</strong></article>
      <article><span>Lịch khám sắp tới</span><strong>{upcoming.length}</strong></article>
      <article><span>Hồ sơ y tế</span><strong>{records.length}</strong></article>
      <article><span>Thông báo chưa đọc</span><strong>{unread}</strong></article>
    </div>
    <div className="patient-grid">
      <section className="patient-card">
        <div className="patient-panel-head" style={{ padding: 0, marginBottom: 14 }}><div><h2>Lịch khám tiếp theo</h2><p>Lịch hẹn gần nhất của bạn</p></div><Link className="patient-soft-button" to={ROUTES.PATIENT_APPOINTMENTS}>Xem lịch</Link></div>
        {next ? <div className="patient-next-appointment"><div className="patient-next-date"><strong>{new Date(next.startTime).toLocaleDateString('vi-VN', { day: '2-digit' })}</strong><span>{new Date(next.startTime).toLocaleDateString('vi-VN', { month: 'short' })}</span></div><div className="patient-next-copy"><strong>{next.serviceName}</strong><span>{formatClinicDateTime(next.startTime)} · {next.doctorName}</span><small>Hồ sơ: {next.patientName}</small></div><PatientStatus value={next.status} /></div> : <PatientEmpty title="Chưa có lịch khám sắp tới" detail="Bạn có thể chọn bác sĩ và khung giờ phù hợp để đặt lịch." action={<Link className="patient-primary" to={ROUTES.PATIENT_APPOINTMENTS}>Tìm lịch khám</Link>} />}
      </section>
      <section className="patient-card">
        <h2>Truy cập nhanh</h2><p>Quản lý các thông tin thường dùng trong một nơi.</p>
        <div className="patient-shortcuts"><Link to={ROUTES.PATIENT_PROFILES}><span>♙</span><strong>Hồ sơ của tôi</strong><small>Cập nhật thông tin người khám</small></Link><Link to={ROUTES.PATIENT_MEDICAL}><span>▤</span><strong>Kết quả khám</strong><small>Chẩn đoán và đơn thuốc</small></Link><Link to={ROUTES.PATIENT_NOTIFICATIONS}><span>◉</span><strong>Thông báo</strong><small>{unread ? `${unread} tin chưa đọc` : 'Cập nhật lịch khám'}</small></Link></div>
      </section>
    </div>
    <section className="patient-card patient-home-records"><div className="patient-panel-head" style={{ padding: 0, marginBottom: 12 }}><div><h2>Hồ sơ y tế gần đây</h2><p>Kết quả khám mới nhất của các hồ sơ trong tài khoản</p></div><Link className="patient-soft-button" to={ROUTES.PATIENT_MEDICAL}>Mở hồ sơ y tế</Link></div>
      {records.length ? records.slice(0, 3).map((record) => <div className="patient-recent-record" key={record.id}><div><strong>{record.diagnosis || 'Kết quả khám'}</strong><span>{record.patientName} · {formatClinicDateTime(record.createdAt)}</span></div><span>{record.prescriptions?.length || 0} thuốc</span></div>) : <PatientEmpty title="Chưa có hồ sơ y tế" detail="Sau khi hoàn tất buổi khám, kết quả sẽ xuất hiện tại đây." />}
    </section>
  </PatientLayout>
}
