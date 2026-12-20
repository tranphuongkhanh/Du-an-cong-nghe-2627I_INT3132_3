import { useEffect, useState } from 'react'
import type { FormEvent } from 'react'
import AdminLayout from '../layouts/AdminLayout'
import NoticeBox from '../components/ui/NoticeBox'
import { WorkspaceHeading, WorkspaceLoading, WorkspacePagination, WorkspaceStatus, clinicDateTimeBound, clinicTodayInput, workspaceStatusLabel } from '../components/admin/AdminWorkspace'
import { useAuthSession } from '../hooks/useAuthSession'
import { adminWorkspaceService } from '../services/adminWorkspaceService'
import type { AdminAppointment } from '../services/adminWorkspaceService'
import { doctorService } from '../services/doctorService'
import type { Doctor } from '../services/doctorService'
import { specialtyService } from '../services/specialtyService'
import type { Specialty } from '../services/specialtyService'
import { formatClinicDateTime, formatVnd } from '../utils/dates'
import { getErrorMessage } from '../utils/apiErrors'

const statuses = ['PENDING', 'CONFIRMED', 'CHECKED_IN', 'IN_PROGRESS', 'COMPLETED', 'CANCELLED', 'NO_SHOW']

export default function AdminAppointmentsPage() {
  const { session } = useAuthSession()
  const [appointments, setAppointments] = useState<AdminAppointment[]>([])
  const [doctors, setDoctors] = useState<Doctor[]>([])
  const [specialties, setSpecialties] = useState<Specialty[]>([])
  const [fromDraft, setFromDraft] = useState(clinicTodayInput())
  const [toDraft, setToDraft] = useState(clinicTodayInput())
  const [doctorDraft, setDoctorDraft] = useState('')
  const [specialtyDraft, setSpecialtyDraft] = useState('')
  const [statusDraft, setStatusDraft] = useState('')
  const [filters, setFilters] = useState({ from: clinicTodayInput(), to: clinicTodayInput(), doctorId: '', specialtyId: '', status: '' })
  const [page, setPage] = useState(0)
  const [totalPages, setTotalPages] = useState(0)
  const [totalElements, setTotalElements] = useState(0)
  const [selected, setSelected] = useState<AdminAppointment | null>(null)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [lookupError, setLookupError] = useState('')
  const [refreshKey, setRefreshKey] = useState(0)
  const accessToken = session?.accessToken || ''

  useEffect(() => {
    if (!accessToken) return
    let current = true
    Promise.all([
      doctorService.list(accessToken, '', '', '', 0, 100),
      specialtyService.list(accessToken, '', ''),
    ]).then(([doctorResponse, specialtyResponse]) => {
      if (!current) return
      setDoctors(doctorResponse.data?.content || [])
      setSpecialties(specialtyResponse.data || [])
    }).catch((reason: unknown) => { if (current) setLookupError(getErrorMessage(reason)) })
    return () => { current = false }
  }, [accessToken])

  useEffect(() => {
    if (!accessToken) return
    let current = true
    setLoading(true)
    setError('')
    adminWorkspaceService.listAppointments(accessToken, {
      doctorId: filters.doctorId,
      specialtyId: filters.specialtyId,
      status: filters.status,
      from: clinicDateTimeBound(filters.from),
      to: clinicDateTimeBound(filters.to, true),
      page,
      size: 20,
    }).then((response) => {
      if (!current) return
      setAppointments(response.data?.content || [])
      setTotalPages(response.data?.totalPages || 0)
      setTotalElements(response.data?.totalElements || 0)
    }).catch((reason: unknown) => { if (current) setError(getErrorMessage(reason)) })
      .finally(() => { if (current) setLoading(false) })
    return () => { current = false }
  }, [accessToken, filters, page, refreshKey])

  function applyFilters(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    if (fromDraft && toDraft && fromDraft > toDraft) {
      setError('Ngày bắt đầu phải trước hoặc bằng ngày kết thúc.')
      return
    }
    setPage(0)
    setFilters({ from: fromDraft, to: toDraft, doctorId: doctorDraft, specialtyId: specialtyDraft, status: statusDraft })
  }

  return (
    <AdminLayout title="Lịch hẹn" activePage="appointments">
      <WorkspaceHeading title="Lịch hẹn toàn viện" description="Tra cứu lịch khám theo thời gian, bác sĩ và trạng thái." />
      <section className="workspace-panel workspace-filter-panel">
        <form className="workspace-filters" onSubmit={applyFilters}>
          <label><span>Từ ngày</span><input type="date" value={fromDraft} onChange={(event) => setFromDraft(event.target.value)} /></label>
          <label><span>Đến ngày</span><input type="date" value={toDraft} onChange={(event) => setToDraft(event.target.value)} /></label>
          <label><span>Chuyên khoa</span><select value={specialtyDraft} onChange={(event) => setSpecialtyDraft(event.target.value)}><option value="">Tất cả chuyên khoa</option>{specialties.map((specialty) => <option key={specialty.id} value={specialty.id}>{specialty.name}</option>)}</select></label>
          <label><span>Bác sĩ</span><select value={doctorDraft} onChange={(event) => setDoctorDraft(event.target.value)}><option value="">Tất cả bác sĩ</option>{doctors.map((doctor) => <option key={doctor.id} value={doctor.id}>{doctor.fullName}</option>)}</select></label>
          <label><span>Trạng thái</span><select value={statusDraft} onChange={(event) => setStatusDraft(event.target.value)}><option value="">Tất cả trạng thái</option>{statuses.map((status) => <option key={status} value={status}>{workspaceStatusLabel(status)}</option>)}</select></label>
          <button className="workspace-primary-button" type="submit">Lọc lịch</button>
        </form>
      </section>
      {lookupError && <NoticeBox notice={{ kind: 'error', text: lookupError }} />}
      <section className="workspace-panel workspace-table-panel">
        <div className="workspace-panel-heading"><div><h2>Danh sách lịch hẹn</h2><p>{totalElements.toLocaleString('vi-VN')} lịch phù hợp</p></div><button className="workspace-quiet-button" type="button" onClick={() => setRefreshKey((value) => value + 1)}>Làm mới</button></div>
        <WorkspaceLoading error={error} loading={loading} onRetry={() => setRefreshKey((value) => value + 1)} />
        {!loading && !error && appointments.length === 0 && <div className="workspace-empty"><strong>Chưa có lịch hẹn phù hợp</strong><span>Thử thay đổi khoảng ngày hoặc bộ lọc.</span></div>}
        {!loading && !error && appointments.length > 0 && <div className="workspace-table-scroll"><table className="workspace-table"><thead><tr><th scope="col" className="table-row-number">STT</th><th>Giờ khám</th><th>Bệnh nhân</th><th>Bác sĩ</th><th>Dịch vụ</th><th>Phí khám</th><th>Trạng thái</th></tr></thead><tbody>
          {appointments.map((item, rowIndex) => <tr key={item.id} className="workspace-row-clickable" onClick={() => setSelected(item)} onKeyDown={(event) => { if (event.key === 'Enter') setSelected(item) }} tabIndex={0}>
            <td className="table-row-number">{page * 20 + rowIndex + 1}</td><td><strong>{formatClinicDateTime(item.startTime)}</strong><small>Mã lịch #{item.id}</small></td><td><strong>{item.patientName}</strong><small>Mã hồ sơ #{item.profileId}</small></td><td>{item.doctorName}</td><td>{item.serviceName}</td><td className="workspace-amount">{formatVnd(item.fee)}</td><td><WorkspaceStatus value={item.status} /></td>
          </tr>)}
        </tbody></table></div>}
        {!loading && !error && <WorkspacePagination page={page} totalPages={totalPages} onPage={setPage} />}
      </section>
      {selected && <div className="team-modal-backdrop" role="presentation" onMouseDown={(event) => { if (event.target === event.currentTarget) setSelected(null) }}><section className="team-dialog workspace-dialog" role="dialog" aria-modal="true" aria-labelledby="appointment-detail-title">
        <div className="team-dialog-heading"><div><p className="team-dialog-kicker">CHI TIẾT LỊCH HẸN</p><h2 id="appointment-detail-title">Lịch hẹn #{selected.id}</h2></div><button className="dialog-close" type="button" onClick={() => setSelected(null)} aria-label="Đóng">×</button></div>
        <dl className="workspace-detail-grid"><div><dt>Bệnh nhân</dt><dd>{selected.patientName}</dd></div><div><dt>Mã hồ sơ</dt><dd>#{selected.profileId}</dd></div><div><dt>Bác sĩ</dt><dd>{selected.doctorName}</dd></div><div><dt>Dịch vụ</dt><dd>{selected.serviceName}</dd></div><div><dt>Thời gian</dt><dd>{formatClinicDateTime(selected.startTime)} – {formatClinicDateTime(selected.endTime)}</dd></div><div><dt>Chi phí</dt><dd>{formatVnd(selected.fee)}</dd></div><div><dt>Trạng thái</dt><dd><WorkspaceStatus value={selected.status} /></dd></div><div><dt>Lý do khám</dt><dd>{selected.reason || 'Chưa cung cấp'}</dd></div></dl>
        <div className="team-dialog-actions"><button className="team-edit-button" type="button" onClick={() => setSelected(null)}>Đóng</button></div>
      </section></div>}
    </AdminLayout>
  )
}
