import { useEffect, useRef, useState } from 'react'
import type { FormEvent, ReactNode } from 'react'
import AdminLayout from '../layouts/AdminLayout'
import MetricCard from '../components/admin/MetricCard'
import StatusBadge from '../components/admin/StatusBadge'
import NoticeBox from '../components/ui/NoticeBox'
import Spinner from '../components/ui/Spinner'
import { APPOINTMENT_STATUS_LABELS } from '../constants/appointments'
import { useAuthSession } from '../hooks/useAuthSession'
import { adminDashboardService } from '../services/adminDashboardService'
import type { AdminAppointment, AdminDashboardData } from '../services/adminDashboardService'
import { currentMonthRange, formatClinicDate, formatClinicDateTime, formatVnd } from '../utils/dates'
import { getErrorMessage } from '../utils/apiErrors'

type DateRange = { from: string; to: string }

function MetricIcon({ kind }: { kind: 'appointments' | 'cancelled' | 'noshow' | 'revenue' }) {
  const paths: Record<typeof kind, ReactNode> = {
    appointments: <><rect x="3" y="5" width="18" height="16" rx="2" /><path d="M7 3v4M17 3v4M3 10h18M7 14h3M7 17h6" /></>,
    cancelled: <><circle cx="12" cy="12" r="9" /><path d="M8.5 8.5l7 7M15.5 8.5l-7 7" /></>,
    noshow: <><circle cx="12" cy="12" r="9" /><path d="M12 7v5l3 2M8 2.8l-2 2M16 2.8l2 2" /></>,
    revenue: <><path d="M4 7h16v13H4zM7 7V5a2 2 0 012-2h8v4" /><path d="M14 13h6M16.5 11.5v3" /></>,
  }
  return <svg aria-hidden="true" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="1.7" strokeLinecap="round" strokeLinejoin="round">{paths[kind]}</svg>
}

function ArrowIcon() {
  return <svg aria-hidden="true" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="1.7" strokeLinecap="round" strokeLinejoin="round"><path d="M5 12h14M13 6l6 6-6 6" /></svg>
}

function formatCount(value: number): string {
  return new Intl.NumberFormat('vi-VN').format(value)
}

function formatPercent(value: number): string {
  return `${new Intl.NumberFormat('vi-VN', { maximumFractionDigits: 1 }).format(value)}%`
}

function useDashboardData(accessToken: string, range: DateRange, refreshKey: number) {
  const [dashboard, setDashboard] = useState<AdminDashboardData | null>(null)
  const [appointments, setAppointments] = useState<AdminAppointment[]>([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const requestNumber = useRef(0)

  useEffect(() => {
    let active = true
    const currentRequest = ++requestNumber.current
    setLoading(true)
    setError('')

    Promise.all([
      adminDashboardService.getSummary(accessToken, range.from, range.to),
      adminDashboardService.getRecentAppointments(accessToken, range.from, range.to),
    ])
      .then(([summaryResponse, appointmentResponse]) => {
        if (!active || currentRequest !== requestNumber.current) return
        if (!summaryResponse.data || !appointmentResponse.data) throw new Error('Dữ liệu dashboard chưa đầy đủ.')
        setDashboard(summaryResponse.data)
        setAppointments(appointmentResponse.data.content || [])
      })
      .catch((requestError: unknown) => {
        if (active && currentRequest === requestNumber.current) setError(getErrorMessage(requestError))
      })
      .finally(() => {
        if (active && currentRequest === requestNumber.current) setLoading(false)
      })

    return () => { active = false }
  }, [accessToken, range.from, range.to, refreshKey])

  return { dashboard, appointments, loading, error }
}

export default function AdminDashboardPage() {
  const { session } = useAuthSession()
  const initialRange = currentMonthRange()
  const [range, setRange] = useState<DateRange>(initialRange)
  const [draftRange, setDraftRange] = useState<DateRange>(initialRange)
  const [rangeError, setRangeError] = useState('')
  const [refreshKey, setRefreshKey] = useState(0)
  const { dashboard, appointments, loading, error } = useDashboardData(session?.accessToken || '', range, refreshKey)

  if (!session) return null

  const summary = dashboard?.summary
  const statusRows = dashboard?.appointmentsByStatus || []
  const specialties = (dashboard?.appointmentsBySpecialty || []).slice().sort((first, second) => second.count - first.count).slice(0, 5)
  const maxSpecialtyCount = Math.max(1, ...specialties.map((specialty) => specialty.count))
  const maxStatusCount = Math.max(1, ...statusRows.map((status) => status.count))

  function applyRange(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    if (!draftRange.from || !draftRange.to || draftRange.from > draftRange.to) {
      setRangeError('Ngày bắt đầu phải trước hoặc bằng ngày kết thúc.')
      return
    }
    setRangeError('')
    setRange(draftRange)
  }

  return (
    <AdminLayout title="Tổng quan" activePage="dashboard">
          <div className="dashboard-heading">
            <div>
              <h1>Tổng quan</h1>
              <p className="dashboard-subtitle">Tình hình hoạt động của phòng khám trong khoảng thời gian đã chọn.</p>
            </div>
            <form className="date-filter" onSubmit={applyRange}>
              <label><span>Từ ngày</span><input type="date" value={draftRange.from} onChange={(event) => setDraftRange((current) => ({ ...current, from: event.target.value }))} /></label>
              <span className="date-separator" aria-hidden="true">—</span>
              <label><span>Đến ngày</span><input type="date" value={draftRange.to} onChange={(event) => setDraftRange((current) => ({ ...current, to: event.target.value }))} /></label>
              <button className="filter-button" type="submit" aria-label="Áp dụng khoảng ngày"><ArrowIcon /></button>
            </form>
          </div>
          {rangeError && <div className="admin-inline-error" role="alert">{rangeError}</div>}
          <NoticeBox notice={error ? { kind: 'error', text: error } : null} />

          <div className="metric-grid">
            <MetricCard label="Tổng lịch hẹn" value={formatCount(summary?.totalAppointments || 0)} detail={`${formatClinicDate(range.from)} — ${formatClinicDate(range.to)}`} icon={<MetricIcon kind="appointments" />} loading={loading && !dashboard} />
            <MetricCard label="Tỷ lệ hủy lịch" value={formatPercent(summary?.cancellationRate || 0)} detail={`${formatCount(summary?.cancelledAppointments || 0)} lịch đã hủy`} icon={<MetricIcon kind="cancelled" />} tone="rose" loading={loading && !dashboard} />
            <MetricCard label="Tỷ lệ vắng mặt" value={formatPercent(summary?.noShowRate || 0)} detail={`${formatCount(summary?.noShowAppointments || 0)} lượt vắng mặt`} icon={<MetricIcon kind="noshow" />} tone="gold" loading={loading && !dashboard} />
            <MetricCard label="Doanh thu thực nhận" value={formatVnd(dashboard?.revenue.net)} detail="Sau khi trừ các khoản hoàn tiền" icon={<MetricIcon kind="revenue" />} tone="blue" loading={loading && !dashboard} />
          </div>

          <div className="dashboard-panels">
            <section className="dashboard-panel status-panel">
              <div className="panel-heading">
                <div><h2>Lịch hẹn theo trạng thái</h2><p>Phân bổ trên toàn bộ lịch trong kỳ</p></div>
                <span className="panel-total">{formatCount(summary?.totalAppointments || 0)} <small>lịch</small></span>
              </div>
              {loading && !dashboard ? <div className="panel-loading">Đang tải số liệu...</div> : statusRows.length ? (
                <div className="status-list">
                  {statusRows.map((row) => (
                    <div className="status-row" key={row.status}>
                      <div className="status-label"><span className={`status-dot status-dot-${row.status.toLowerCase()}`} /><span>{APPOINTMENT_STATUS_LABELS[row.status] || row.status}</span><strong>{formatCount(row.count)}</strong></div>
                      <div className="status-track"><span className={`status-fill status-fill-${row.status.toLowerCase()}`} style={{ width: `${Math.min((row.count / maxStatusCount) * 100, 100)}%` }} /></div>
                    </div>
                  ))}
                </div>
              ) : <div className="empty-panel">Chưa có lịch hẹn trong khoảng ngày này.</div>}
            </section>

            <section className="dashboard-panel specialty-panel" id="specialties">
              <div className="panel-heading">
                <div><h2>Lịch hẹn theo chuyên khoa</h2><p>Các chuyên khoa có nhiều lượt khám</p></div>
                <span className="panel-mark" aria-hidden="true">✳</span>
              </div>
              {loading && !dashboard ? <div className="panel-loading">Đang tải số liệu...</div> : specialties.length ? (
                <div className="specialty-list">
                  {specialties.map((item, index) => (
                    <div className="specialty-row" key={item.specialtyId}>
                      <div className="specialty-name"><span className={`specialty-index specialty-index-${index + 1}`}>{String(index + 1).padStart(2, '0')}</span><span>{item.specialtyName}</span><strong>{formatCount(item.count)}</strong></div>
                      <div className="specialty-track"><span style={{ width: `${Math.max((item.count / maxSpecialtyCount) * 100, 3)}%` }} /></div>
                    </div>
                  ))}
                </div>
              ) : <div className="empty-panel">Chưa có dữ liệu chuyên khoa trong kỳ.</div>}
            </section>
          </div>

          <div className="lower-panels">
            <section className="dashboard-panel revenue-panel" id="revenue">
              <div className="panel-heading">
                <div><h2>Doanh thu trong kỳ</h2><p>{formatClinicDate(range.from)} — {formatClinicDate(range.to)}</p></div>
                <span className="revenue-glyph" aria-hidden="true">₫</span>
              </div>
              <div className="revenue-net"><span>Thực nhận</span><strong>{formatVnd(dashboard?.revenue.net)}</strong></div>
              <div className="revenue-breakdown">
                <div><span><i className="revenue-key revenue-key-gross" /> Tổng thanh toán</span><strong>{formatVnd(dashboard?.revenue.gross)}</strong></div>
                <div><span><i className="revenue-key revenue-key-refund" /> Đã hoàn tiền</span><strong>{formatVnd(dashboard?.revenue.refunded)}</strong></div>
              </div>
              {loading && !dashboard && <div className="revenue-loading">Đang cập nhật doanh thu...</div>}
            </section>

            <section className="dashboard-panel recent-panel" id="recent-appointments">
              <div className="panel-heading recent-heading">
                <div><h2>Lịch hẹn gần đây</h2><p>Sắp xếp theo thời gian khám mới nhất</p></div>
                <button className="refresh-button" type="button" onClick={() => setRefreshKey((key) => key + 1)} disabled={loading} aria-label="Làm mới dashboard">
                  {loading ? <Spinner dark /> : <span aria-hidden="true">↻</span>}
                </button>
              </div>
              {loading && !appointments.length ? <div className="panel-loading">Đang tải lịch hẹn...</div> : appointments.length ? (
                <div className="table-wrap">
                  <table className="recent-table">
                    <thead><tr><th scope="col" className="table-row-number">STT</th><th>Bệnh nhân</th><th>Bác sĩ / dịch vụ</th><th>Thời gian khám</th><th>Trạng thái</th><th>Phí khám</th></tr></thead>
                    <tbody>
                      {appointments.map((appointment, rowIndex) => <AppointmentRow rowNumber={rowIndex + 1} appointment={appointment} key={appointment.id} />)}
                    </tbody>
                  </table>
                </div>
              ) : <div className="empty-panel">Không có lịch hẹn nào trong kỳ đã chọn.</div>}
            </section>
          </div>
    </AdminLayout>
  )
}

function AppointmentRow({ appointment, rowNumber }: { appointment: AdminAppointment; rowNumber: number }) {
  return (
    <tr>
      <td className="table-row-number">{rowNumber}</td>
      <td><strong className="patient-name">{appointment.patientName}</strong><small>Mã lịch #{appointment.id}</small></td>
      <td><strong>{appointment.doctorName}</strong><small>{appointment.serviceName}</small></td>
      <td><strong>{formatClinicDateTime(appointment.startTime)}</strong></td>
      <td><StatusBadge status={appointment.status} /></td>
      <td className="fee-cell">{formatVnd(appointment.fee)}</td>
    </tr>
  )
}
