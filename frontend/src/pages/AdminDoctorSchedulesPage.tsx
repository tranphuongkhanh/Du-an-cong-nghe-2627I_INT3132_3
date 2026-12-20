import { useEffect, useState } from 'react'
import type { FormEvent } from 'react'
import AdminLayout from '../layouts/AdminLayout'
import NoticeBox from '../components/ui/NoticeBox'
import ActionToast from '../components/ui/ActionToast'
import Spinner from '../components/ui/Spinner'
import { WorkspaceHeading, WorkspaceStatus, clinicDateTimeBound, clinicTodayInput } from '../components/admin/AdminWorkspace'
import { useAuthSession } from '../hooks/useAuthSession'
import { adminWorkspaceService } from '../services/adminWorkspaceService'
import type { AdminAppointment, DayOffResult } from '../services/adminWorkspaceService'
import { doctorService } from '../services/doctorService'
import type { Doctor } from '../services/doctorService'
import { formatClinicDateTime } from '../utils/dates'
import { getErrorMessage } from '../utils/apiErrors'

export default function AdminDoctorSchedulesPage() {
  const { session } = useAuthSession()
  const [doctors, setDoctors] = useState<Doctor[]>([])
  const [doctorId, setDoctorId] = useState('')
  const [workDate, setWorkDate] = useState(clinicTodayInput())
  const [note, setNote] = useState('')
  const [preview, setPreview] = useState<AdminAppointment[]>([])
  const [previewReady, setPreviewReady] = useState(false)
  const [result, setResult] = useState<DayOffResult | null>(null)
  const [loadingDoctors, setLoadingDoctors] = useState(true)
  const [previewing, setPreviewing] = useState(false)
  const [saving, setSaving] = useState(false)
  const [error, setError] = useState('')
  const [notice, setNotice] = useState<{ kind: 'success' | 'error'; text: string } | null>(null)
  const accessToken = session?.accessToken || ''

  useEffect(() => {
    if (!accessToken) return
    let current = true
    doctorService.list(accessToken, '', '', '', 0, 100)
      .then((response) => {
        if (!current) return
        const items = response.data?.content || []
        setDoctors(items)
        if (items.length) setDoctorId(String(items[0].id))
      }).catch((reason: unknown) => { if (current) setError(getErrorMessage(reason)) })
      .finally(() => { if (current) setLoadingDoctors(false) })
    return () => { current = false }
  }, [accessToken])

  async function loadPreview(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    if (!doctorId || !workDate) {
      setError('Chọn bác sĩ và ngày nghỉ.')
      return
    }
    setPreviewing(true)
    setError('')
    setNotice(null)
    setResult(null)
    setPreviewReady(false)
    try {
      const response = await adminWorkspaceService.listAppointments(accessToken, {
        doctorId,
        from: clinicDateTimeBound(workDate),
        to: clinicDateTimeBound(workDate, true),
        page: 0,
        size: 100,
      })
      setPreview(response.data?.content || [])
      setPreviewReady(true)
    } catch (reason) { setError(getErrorMessage(reason)) }
    finally { setPreviewing(false) }
  }

  async function confirmDayOff() {
    if (!doctorId || !workDate || !previewReady) return
    setSaving(true)
    setNotice(null)
    try {
      const response = await adminWorkspaceService.markDoctorDayOff(accessToken, Number(doctorId), workDate, note.trim())
      setResult(response.data || null)
      setPreview(response.data?.affectedAppointments || [])
      setPreviewReady(false)
      setNotice({ kind: 'success', text: 'Đã ghi nhận ngày nghỉ. Các lịch PENDING và CONFIRMED bị ảnh hưởng đã được thông báo.' })
    } catch (reason) { setNotice({ kind: 'error', text: getErrorMessage(reason) }) }
    finally { setSaving(false) }
  }

  const doctor = doctors.find((item) => String(item.id) === doctorId)
  const affectedCount = result?.affectedAppointments?.length ?? preview.filter((item) => ['PENDING', 'CONFIRMED'].includes(item.status)).length

  return <AdminLayout title="Lịch bác sĩ" activePage="schedules">
    <WorkspaceHeading title="Ngày nghỉ đột xuất" description="Xem lịch bị ảnh hưởng trước khi đóng khung giờ của bác sĩ." />
    <ActionToast notice={notice} setNotice={setNotice} />
    {error && <NoticeBox notice={{ kind: 'error', text: error }} />}
    <section className="workspace-panel workspace-schedule-form"><div className="workspace-panel-heading"><div><h2>Chọn bác sĩ và ngày nghỉ</h2><p>Hệ thống sẽ đóng slot trống trong ngày đã chọn.</p></div></div>
      {loadingDoctors ? <div className="workspace-state"><Spinner dark /><span>Đang tải danh sách bác sĩ...</span></div> : doctors.length === 0 ? <div className="workspace-empty"><strong>Chưa có bác sĩ để điều chỉnh</strong><span>Thêm bác sĩ trước khi ghi nhận ngày nghỉ.</span></div> : <form className="workspace-filters" onSubmit={loadPreview}>
        <label><span>Bác sĩ</span><select value={doctorId} onChange={(event) => { setDoctorId(event.target.value); setPreviewReady(false); setResult(null) }}>{doctors.map((item) => <option key={item.id} value={item.id}>{item.fullName} · {item.specialtyName}</option>)}</select></label>
        <label><span>Ngày nghỉ</span><input type="date" min={clinicTodayInput()} value={workDate} onChange={(event) => { setWorkDate(event.target.value); setPreviewReady(false); setResult(null) }} /></label>
        <label className="workspace-search-field"><span>Ghi chú</span><input value={note} onChange={(event) => setNote(event.target.value)} maxLength={255} placeholder="Lý do hoặc hướng xử lý" /></label>
        <button className="workspace-primary-button" type="submit" disabled={previewing}>{previewing ? <><Spinner /> Đang kiểm tra</> : 'Xem lịch ảnh hưởng'}</button>
      </form>}
      {doctor && <p className="workspace-callout">Bác sĩ đang chọn: <strong>{doctor.fullName}</strong>. Lịch đã check-in hoặc đang khám không bị thay đổi.</p>}
    </section>
    {(previewReady || result) && <section className="workspace-panel workspace-table-panel workspace-affected-panel">
      <div className="workspace-panel-heading"><div><h2>{result ? 'Ngày nghỉ đã được ghi nhận' : 'Lịch trong ngày đã chọn'}</h2><p>{affectedCount} lịch PENDING hoặc CONFIRMED sẽ bị ảnh hưởng</p></div>{result && <span className="workspace-status workspace-status-success"><i />Đã ghi nhận</span>}</div>
      {preview.length === 0 ? <div className="workspace-empty"><strong>Không có lịch hẹn trong ngày này</strong><span>Ngày nghỉ vẫn có thể ghi nhận để đóng các slot còn trống.</span></div> : <div className="workspace-table-scroll"><table className="workspace-table"><thead><tr><th scope="col" className="table-row-number">STT</th><th>Giờ khám</th><th>Bệnh nhân</th><th>Dịch vụ</th><th>Trạng thái</th><th>Ảnh hưởng</th></tr></thead><tbody>{preview.map((item, rowIndex) => {
        const willChange = ['PENDING', 'CONFIRMED'].includes(item.status)
        return <tr key={item.id}><td className="table-row-number">{rowIndex + 1}</td><td>{formatClinicDateTime(item.startTime)}<small className="workspace-cell-secondary">Lịch #{item.id}</small></td><td>{item.patientName}</td><td>{item.serviceName}</td><td><WorkspaceStatus value={item.status} /></td><td>{willChange ? <span className="workspace-impact">Sẽ được xử lý</span> : <span className="workspace-cell-secondary">Không đổi trạng thái</span>}</td></tr>
      })}</tbody></table></div>}
      {previewReady && <div className="workspace-confirm-row"><p>Tiếp tục sẽ ghi nhận ngày nghỉ và gửi thông báo cho bệnh nhân có lịch bị ảnh hưởng.</p><button className="workspace-primary-button" type="button" onClick={() => void confirmDayOff()} disabled={saving}>{saving ? <><Spinner /> Đang lưu</> : 'Xác nhận ngày nghỉ'}</button></div>}
      {result && <p className="workspace-result-note">Ngày nghỉ {result.schedule.workDate} đã được lưu{result.schedule.note ? ': ' + result.schedule.note : '.'}</p>}
    </section>}
  </AdminLayout>
}
