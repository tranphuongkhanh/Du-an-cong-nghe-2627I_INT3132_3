import { useConfirmation } from '../context/ConfirmationContext'
import SpecialtySelect from '../components/ui/SpecialtySelect'
import { useEffect, useState } from 'react'
import type { FormEvent } from 'react'
import { Link } from 'react-router-dom'
import ReceptionLayout from '../layouts/ReceptionLayout'
import NoticeBox from '../components/ui/NoticeBox'
import ActionToast from '../components/ui/ActionToast'
import Spinner from '../components/ui/Spinner'
import { WorkspaceStatus, clinicTodayInput, workspaceStatusLabel } from '../components/admin/AdminWorkspace'
import { useAuthSession } from '../hooks/useAuthSession'
import { ROUTES } from '../constants/routes'
import { receptionService } from '../services/receptionService'
import type { ReceptionAppointment, ReceptionDoctor, ReceptionPatient, ReceptionService as ClinicService, ReceptionSlot, ReceptionSpecialty } from '../services/receptionService'
import { formatClinicDateTime, formatVnd } from '../utils/dates'
import { getErrorMessage } from '../utils/apiErrors'

const statusOptions = ['PENDING', 'CONFIRMED', 'CHECKED_IN', 'IN_PROGRESS', 'COMPLETED', 'CANCELLED', 'NO_SHOW']
const datePart = (value: string) => new Intl.DateTimeFormat('en-CA', { timeZone: 'Asia/Ho_Chi_Minh', year: 'numeric', month: '2-digit', day: '2-digit' }).format(new Date(value))

export default function ReceptionAppointmentsPage() {
  const { confirm, prompt } = useConfirmation()
  const { session } = useAuthSession()
  const accessToken = session?.accessToken || ''
  const [appointments, setAppointments] = useState<ReceptionAppointment[]>([])
  const [doctors, setDoctors] = useState<ReceptionDoctor[]>([])
  const [specialties, setSpecialties] = useState<ReceptionSpecialty[]>([])
  const [services, setServices] = useState<ClinicService[]>([])
  const [filters, setFilters] = useState({ date: clinicTodayInput(), doctorId: '', specialtyId: '', status: '', q: '' })
  const [draft, setDraft] = useState({ ...filters })
  const [loading, setLoading] = useState(true)
  const [lookupsLoading, setLookupsLoading] = useState(true)
  const [error, setError] = useState('')
  const [lookupError, setLookupError] = useState('')
  const [notice, setNotice] = useState<{ kind: 'success' | 'error'; text: string } | null>(null)
  const [refreshKey, setRefreshKey] = useState(0)
  const [selected, setSelected] = useState<ReceptionAppointment | null>(null)
  const [mutating, setMutating] = useState(false)
  const [createOpen, setCreateOpen] = useState(false)
  const [patientQuery, setPatientQuery] = useState('')
  const [patientChoices, setPatientChoices] = useState<ReceptionPatient[]>([])
  const [patientSearchError, setPatientSearchError] = useState('')
  const [patient, setPatient] = useState<ReceptionPatient | null>(null)
  const [bookingSpecialty, setBookingSpecialty] = useState('')
  const [bookingDoctor, setBookingDoctor] = useState('')
  const [bookingService, setBookingService] = useState('')
  const [bookingDate, setBookingDate] = useState(clinicTodayInput())
  const [bookingSlot, setBookingSlot] = useState('')
  const [bookingReason, setBookingReason] = useState('')
  const [bookingSlots, setBookingSlots] = useState<ReceptionSlot[]>([])
  const [slotsLoading, setSlotsLoading] = useState(false)
  const [bookingError, setBookingError] = useState('')
  const [rescheduleMode, setRescheduleMode] = useState(false)
  const [rescheduleDate, setRescheduleDate] = useState(clinicTodayInput())
  const [rescheduleSlot, setRescheduleSlot] = useState('')
  const [rescheduleSlots, setRescheduleSlots] = useState<ReceptionSlot[]>([])
  const [absenceOpen, setAbsenceOpen] = useState(false)
  const [absenceDoctor, setAbsenceDoctor] = useState('')
  const [absenceDate, setAbsenceDate] = useState(clinicTodayInput())
  const [affected, setAffected] = useState<ReceptionAppointment[]>([])
  const [affectedLoading, setAffectedLoading] = useState(false)
  const [affectedError, setAffectedError] = useState('')
  const [reassignTarget, setReassignTarget] = useState<ReceptionAppointment | null>(null)
  const [reassignDoctor, setReassignDoctor] = useState('')
  const [reassignSlot, setReassignSlot] = useState('')
  const [reassignSlots, setReassignSlots] = useState<ReceptionSlot[]>([])

  useEffect(() => {
    if (!accessToken) return
    let current = true
    Promise.all([receptionService.listDoctors(accessToken), receptionService.listSpecialties(accessToken), receptionService.listServices(accessToken)])
      .then(([doctorResponse, specialtyResponse, serviceResponse]) => {
        if (!current) return
        setDoctors((doctorResponse.data?.content || []).filter((doctor) => doctor.active))
        setSpecialties((specialtyResponse.data || []).filter((specialty) => specialty.active))
        setServices((serviceResponse.data || []).filter((service) => service.active))
      }).catch((reason: unknown) => { if (current) setLookupError(getErrorMessage(reason)) })
      .finally(() => { if (current) setLookupsLoading(false) })
    return () => { current = false }
  }, [accessToken])

  useEffect(() => {
    if (!accessToken) return
    let current = true
    setLoading(true)
    setError('')
    receptionService.listAppointments(accessToken, filters).then((response) => {
      if (current) setAppointments(response.data || [])
    }).catch((reason: unknown) => { if (current) setError(getErrorMessage(reason)) })
      .finally(() => { if (current) setLoading(false) })
    return () => { current = false }
  }, [accessToken, filters, refreshKey])

  useEffect(() => {
    if (!accessToken || !createOpen || !bookingDoctor || !bookingDate) return
    let current = true
    setSlotsLoading(true)
    receptionService.listSlots(accessToken, Number(bookingDoctor), bookingDate, bookingDate)
      .then((response) => { if (current) setBookingSlots((response.data || []).filter((slot) => slot.status === 'AVAILABLE')) })
      .catch((reason: unknown) => { if (current) setBookingError(getErrorMessage(reason)) })
      .finally(() => { if (current) setSlotsLoading(false) })
    return () => { current = false }
  }, [accessToken, createOpen, bookingDoctor, bookingDate])

  useEffect(() => {
    if (!accessToken || !selected || !rescheduleMode || !rescheduleDate) return
    let current = true
    setSlotsLoading(true)
    receptionService.listSlots(accessToken, selected.doctorId, rescheduleDate, rescheduleDate)
      .then((response) => { if (current) setRescheduleSlots((response.data || []).filter((slot) => slot.status === 'AVAILABLE')) })
      .catch((reason: unknown) => { if (current) setNotice({ kind: 'error', text: getErrorMessage(reason) }) })
      .finally(() => { if (current) setSlotsLoading(false) })
    return () => { current = false }
  }, [accessToken, selected?.id, selected?.doctorId, rescheduleMode, rescheduleDate])

  useEffect(() => {
    if (!accessToken || !reassignTarget || !reassignDoctor) return
    let current = true
    setSlotsLoading(true)
    const targetDate = datePart(reassignTarget.startTime)
    receptionService.listSlots(accessToken, Number(reassignDoctor), targetDate, targetDate)
      .then((response) => { if (current) setReassignSlots((response.data || []).filter((slot) => slot.status === 'AVAILABLE')) })
      .catch((reason: unknown) => { if (current) setNotice({ kind: 'error', text: getErrorMessage(reason) }) })
      .finally(() => { if (current) setSlotsLoading(false) })
    return () => { current = false }
  }, [accessToken, reassignTarget?.id, reassignDoctor])

  async function applyFilters(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    setFilters({ ...draft, q: draft.q.trim() })
  }

  async function searchPatients() {
    setPatientSearchError('')
    try { const response = await receptionService.listPatients(accessToken, patientQuery); setPatientChoices(response.data || []) }
    catch (reason) { setPatientSearchError(getErrorMessage(reason)) }
  }

  function openCreate() {
    setPatient(null); setPatientChoices([]); setPatientQuery(''); setBookingError(''); setBookingSlot(''); setBookingReason('')
    setBookingSpecialty(''); setBookingDoctor(''); setBookingService(''); setBookingDate(clinicTodayInput()); setCreateOpen(true)
  }

  async function submitBooking(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    if (!patient || !bookingSlot || !bookingService) { setBookingError('Chọn hồ sơ bệnh nhân, dịch vụ và khung giờ.'); return }
    setMutating(true); setBookingError('')
    try {
      await receptionService.createAppointment(accessToken, { patientProfileId: patient.id, slotId: Number(bookingSlot), serviceId: Number(bookingService), reason: bookingReason.trim() })
      setCreateOpen(false); setNotice({ kind: 'success', text: 'Đã đặt lịch cho bệnh nhân.' }); setRefreshKey((value) => value + 1)
    } catch (reason) { setBookingError(getErrorMessage(reason)) }
    finally { setMutating(false) }
  }

  async function updateAppointment(action: (id: number) => Promise<{ data?: ReceptionAppointment }>, successText: string) {
    if (!selected) return
    setMutating(true); setNotice(null)
    try {
      const response = await action(selected.id)
      if (response.data) setSelected(response.data)
      setNotice({ kind: 'success', text: successText }); setRefreshKey((value) => value + 1)
      setRescheduleMode(false)
    } catch (reason) { setNotice({ kind: 'error', text: getErrorMessage(reason) }) }
    finally { setMutating(false) }
  }

  async function markSelectedNoShow() {
    if (!selected || !await confirm({
      title: 'Đánh dấu bệnh nhân vắng mặt?',
      message: selected.patientName,
      action: 'Đánh dấu vắng mặt',
      danger: true,
    })) return
    await updateAppointment((id) => receptionService.markNoShow(accessToken, id), 'Đã ghi nhận bệnh nhân vắng mặt.')
  }

  async function cancelSelected(reject = false) {
    if (!selected) return
    const reason = await prompt({
      title: reject ? 'Từ chối lịch hẹn?' : 'Hủy lịch hẹn?',
      action: reject ? 'Từ chối lịch' : 'Hủy lịch',
      input: { label: reject ? 'Lý do từ chối lịch' : 'Lý do hủy lịch (không bắt buộc)' },
      danger: true,
    })
    if (reason === null) return
    await updateAppointment((id) => reject ? receptionService.rejectAppointment(accessToken, id, reason) : receptionService.cancelAppointment(accessToken, id, reason), reject ? 'Đã từ chối lịch hẹn.' : 'Đã hủy lịch hẹn.')
  }

  async function loadAffected(event: FormEvent<HTMLFormElement>) {
    event.preventDefault(); setAffectedLoading(true); setAffectedError(''); setAffected([])
    try { const response = await receptionService.listAffected(accessToken, Number(absenceDoctor), absenceDate); setAffected(response.data || []) }
    catch (reason) { setAffectedError(getErrorMessage(reason)) }
    finally { setAffectedLoading(false) }
  }

  async function saveReassignment(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    if (!reassignTarget || !reassignDoctor || !reassignSlot) return
    setMutating(true); setNotice(null)
    try {
      await receptionService.reassignAppointment(accessToken, reassignTarget.id, Number(reassignDoctor), Number(reassignSlot))
      setNotice({ kind: 'success', text: 'Đã điều phối lịch và thông báo cho bệnh nhân.' })
      setReassignTarget(null)
      setAffected((current) => current.filter((item) => item.id !== reassignTarget.id))
      setRefreshKey((value) => value + 1)
    } catch (reason) { setNotice({ kind: 'error', text: getErrorMessage(reason) }) }
    finally { setMutating(false) }
  }

  const todayPending = appointments.filter((item) => item.status === 'PENDING').length
  const todayConfirmed = appointments.filter((item) => item.status === 'CONFIRMED').length
  const todayChecked = appointments.filter((item) => item.status === 'CHECKED_IN' || item.status === 'IN_PROGRESS').length
  const filteredServices = services.filter((service) => !bookingSpecialty || String(service.specialtyId) === bookingSpecialty)
  const filteredDoctors = doctors.filter((doctor) => !bookingSpecialty || String(doctor.specialtyId) === bookingSpecialty)
  const otherDoctors = doctors.filter((doctor) => !reassignTarget || doctor.id !== reassignTarget.doctorId)

  return <ReceptionLayout title="Lịch hẹn" activePage="appointments">
    <div className="reception-heading"><div><h1>Lịch hẹn</h1><p>Tiếp nhận, cập nhật và xử lý lịch khám tại quầy.</p></div><div className="reception-heading-actions"><button className="reception-secondary" type="button" onClick={() => setAbsenceOpen(true)}>Điều phối khi bác sĩ nghỉ</button><button className="reception-primary" type="button" onClick={openCreate} disabled={lookupsLoading}>＋ Đặt lịch hộ bệnh nhân</button></div></div>
    <ActionToast notice={notice} setNotice={setNotice} />{lookupError && <NoticeBox notice={{ kind: 'error', text: lookupError }} />}
    <div className="reception-queue-cards"><article><span>Chờ xử lý</span><strong>{loading ? '—' : todayPending}</strong></article><article><span>Đã xác nhận</span><strong>{loading ? '—' : todayConfirmed}</strong></article><article><span>Đang tại phòng khám</span><strong>{loading ? '—' : todayChecked}</strong></article></div>
    <section className="workspace-panel workspace-filter-panel"><form className="reception-toolbar" onSubmit={applyFilters}>
      <label><span>Ngày khám</span><input type="date" value={draft.date} onChange={(event) => setDraft((value) => ({ ...value, date: event.target.value }))} /></label>
      <label><span>Chuyên khoa</span><select value={draft.specialtyId} onChange={(event) => setDraft((value) => ({ ...value, specialtyId: event.target.value, doctorId: '' }))}><option value="">Tất cả chuyên khoa</option>{specialties.map((item) => <option key={item.id} value={item.id}>{item.name}</option>)}</select></label>
      <label><span>Bác sĩ</span><select value={draft.doctorId} onChange={(event) => setDraft((value) => ({ ...value, doctorId: event.target.value }))}><option value="">Tất cả bác sĩ</option>{doctors.filter((doctor) => !draft.specialtyId || String(doctor.specialtyId) === draft.specialtyId).map((item) => <option key={item.id} value={item.id}>{item.fullName}</option>)}</select></label>
      <label><span>Trạng thái</span><select value={draft.status} onChange={(event) => setDraft((value) => ({ ...value, status: event.target.value }))}><option value="">Tất cả trạng thái</option>{statusOptions.map((item) => <option value={item} key={item}>{workspaceStatusLabel(item)}</option>)}</select></label>
      <label className="reception-search"><span>Tìm bệnh nhân</span><input value={draft.q} onChange={(event) => setDraft((value) => ({ ...value, q: event.target.value }))} placeholder="Tên hoặc số điện thoại" /></label>
      <button className="reception-primary" type="submit">Lọc lịch</button>
    </form></section>
    <section className="workspace-panel workspace-table-panel"><div className="workspace-panel-heading"><div><h2>Danh sách lịch trong ngày</h2><p>{appointments.length} lịch hẹn</p></div><button className="workspace-quiet-button" type="button" onClick={() => setRefreshKey((value) => value + 1)}>Làm mới</button></div>
      {loading ? <div className="reception-page-state"><Spinner dark /> Đang tải lịch hẹn...</div> : error ? <div className="reception-page-state"><strong>Không thể tải lịch hẹn</strong><span>{error}</span><button className="reception-secondary" type="button" onClick={() => setRefreshKey((value) => value + 1)}>Thử lại</button></div> : appointments.length === 0 ? <div className="reception-empty"><strong>Chưa có lịch phù hợp</strong><span>Đổi bộ lọc hoặc đặt lịch mới cho bệnh nhân.</span></div> : <div className="workspace-table-scroll"><table className="reception-table"><thead><tr><th scope="col" className="table-row-number">STT</th><th>GIỜ KHÁM</th><th>BỆNH NHÂN</th><th>BÁC SĨ</th><th>DỊCH VỤ</th><th>CHI PHÍ</th><th>TRẠNG THÁI</th><th></th></tr></thead><tbody>{appointments.map((item, rowIndex) => <tr key={item.id}>
        <td className="table-row-number">{rowIndex + 1}</td><td><strong>{formatClinicDateTime(item.startTime)}</strong><small>Mã lịch #{item.id}</small></td><td><div className="reception-person"><span>{item.patientName.trim().charAt(0).toLocaleUpperCase('vi')}</span><span><strong>{item.patientName}</strong><small>Hồ sơ #{item.profileId}</small></span></div></td><td>{item.doctorName}</td><td>{item.serviceName}</td><td>{formatVnd(item.fee)}</td><td><WorkspaceStatus value={item.status} /></td><td><button className="reception-secondary" type="button" onClick={() => { setSelected(item); setRescheduleMode(false); setRescheduleDate(datePart(item.startTime)); setNotice(null) }}>Chi tiết</button></td>
      </tr>)}</tbody></table></div>}
    </section>

    {createOpen && <div className="team-modal-backdrop" role="presentation" onMouseDown={(event) => { if (event.target === event.currentTarget && !mutating) setCreateOpen(false) }}><section className="team-dialog workspace-dialog reception-dialog" role="dialog" aria-modal="true" aria-labelledby="reception-book-title">
      <div className="team-dialog-heading"><div><p className="team-dialog-kicker">TIẾP NHẬN TẠI QUẦY</p><h2 id="reception-book-title">Đặt lịch cho bệnh nhân</h2></div><button className="dialog-close" type="button" onClick={() => setCreateOpen(false)} disabled={mutating} aria-label="Đóng">×</button></div>
      {bookingError && <div className="reception-modal-notice"><NoticeBox notice={{ kind: 'error', text: bookingError }} /></div>}
      <form className="reception-form" onSubmit={submitBooking}>
        <label><span>Tìm hồ sơ bệnh nhân</span><div className="reception-inline-search"><input value={patientQuery} onChange={(event) => setPatientQuery(event.target.value)} placeholder="Tên, số điện thoại hoặc mã hồ sơ" /><button className="reception-secondary" type="button" onClick={() => void searchPatients()}>Tìm</button></div></label>
        {patientSearchError && <span className="field-error">{patientSearchError}</span>}
        {patient && <div className="reception-selected-patient"><span><strong>{patient.fullName}</strong> · Hồ sơ #{patient.id} · {patient.phone || 'Chưa có số điện thoại'}</span><button type="button" onClick={() => setPatient(null)}>Đổi hồ sơ</button></div>}
        {!patient && patientChoices.length > 0 && <div className="reception-patient-choices">{patientChoices.slice(0, 8).map((choice) => <button type="button" key={choice.id} onClick={() => { setPatient(choice); setPatientChoices([]) }}><span>{choice.fullName}</span><span>#{choice.id} · {choice.phone || 'Không có SĐT'}</span></button>)}</div>}
        {!patient && <div className="reception-patient-hint">Chưa có hồ sơ? <Link to={ROUTES.RECEPTION_PATIENTS} onClick={() => setCreateOpen(false)}>Tạo hồ sơ bệnh nhân</Link></div>}
        <div className="reception-form-grid"><SpecialtySelect options={specialties} value={bookingSpecialty} onChange={(value) => { setBookingSpecialty(value); setBookingDoctor(''); setBookingService(''); setBookingSlot('') }} /><label><span>Bác sĩ</span><select required value={bookingDoctor} onChange={(event) => { setBookingDoctor(event.target.value); setBookingSlot('') }} disabled={!bookingSpecialty}><option value="">Chọn bác sĩ</option>{filteredDoctors.map((item) => <option key={item.id} value={item.id}>{item.fullName}</option>)}</select></label></div>
        <div className="reception-form-grid"><label><span>Dịch vụ</span><select required value={bookingService} onChange={(event) => setBookingService(event.target.value)} disabled={!bookingSpecialty}><option value="">Chọn dịch vụ</option>{filteredServices.map((item) => <option key={item.id} value={item.id}>{item.name} · {formatVnd(item.price)}</option>)}</select></label><label><span>Ngày khám</span><input type="date" min={clinicTodayInput()} value={bookingDate} onChange={(event) => { setBookingDate(event.target.value); setBookingSlot('') }} required /></label></div>
        <label><span>Khung giờ còn trống</span>{slotsLoading ? <div className="reception-page-state"><Spinner dark /> Đang tải khung giờ...</div> : bookingSlots.length === 0 ? <div className="reception-empty reception-slot-empty"><strong>{bookingDoctor ? 'Không còn khung giờ trống' : 'Chọn chuyên khoa và bác sĩ trước'}</strong><span>Chọn ngày khám để tải giờ có thể đặt.</span></div> : <div className="reception-slot-grid">{bookingSlots.map((slot) => <button type="button" key={slot.id} className={'reception-slot' + (String(slot.id) === bookingSlot ? ' selected' : '')} onClick={() => setBookingSlot(String(slot.id))}>{formatClinicDateTime(slot.startTime).split(' ')[1]}</button>)}</div>}</label>
        <label><span>Lý do khám (không bắt buộc)</span><textarea value={bookingReason} onChange={(event) => setBookingReason(event.target.value)} maxLength={2000} /></label>
        {bookingSlot && <div className="reception-selected-patient"><span>Phí khám: <strong>{formatVnd(services.find((item) => String(item.id) === bookingService)?.price)}</strong></span></div>}
        <div className="team-dialog-actions"><button className="team-edit-button" type="button" onClick={() => setCreateOpen(false)} disabled={mutating}>Hủy</button><button className="team-create-button" type="submit" disabled={mutating || !patient || !bookingSlot || !bookingService}>{mutating ? <Spinner /> : 'Tạo lịch hẹn'}</button></div>
      </form>
    </section></div>}

    {selected && <div className="team-modal-backdrop" role="presentation" onMouseDown={(event) => { if (event.target === event.currentTarget && !mutating) { setSelected(null); setRescheduleMode(false) } }}><section className="team-dialog workspace-dialog reception-dialog" role="dialog" aria-modal="true" aria-labelledby="reception-detail-title">
      <div className="team-dialog-heading"><div><p className="team-dialog-kicker">CHI TIẾT LỊCH</p><h2 id="reception-detail-title">{selected.patientName}</h2></div><button className="dialog-close" type="button" onClick={() => { setSelected(null); setRescheduleMode(false) }} disabled={mutating} aria-label="Đóng">×</button></div>
      <dl className="workspace-detail-grid"><div><dt>Mã lịch / hồ sơ</dt><dd>#{selected.id} · #{selected.profileId}</dd></div><div><dt>Trạng thái</dt><dd><WorkspaceStatus value={selected.status} /></dd></div><div><dt>Bác sĩ</dt><dd>{selected.doctorName}</dd></div><div><dt>Dịch vụ</dt><dd>{selected.serviceName} · {formatVnd(selected.fee)}</dd></div><div><dt>Thời gian khám</dt><dd>{formatClinicDateTime(selected.startTime)} – {formatClinicDateTime(selected.endTime)}</dd></div><div><dt>Lý do khám</dt><dd>{selected.reason || 'Chưa cung cấp'}</dd></div></dl>
      {rescheduleMode ? <div className="reception-reschedule"><label><span>Ngày khám mới</span><input type="date" min={clinicTodayInput()} value={rescheduleDate} onChange={(event) => { setRescheduleDate(event.target.value); setRescheduleSlot('') }} /></label><p className="reception-note">Đổi lịch giữ nguyên bác sĩ. Muốn chuyển sang bác sĩ khác, dùng chức năng điều phối lịch.</p>{slotsLoading ? <div className="reception-page-state"><Spinner dark /> Đang tải giờ trống...</div> : rescheduleSlots.length === 0 ? <div className="reception-empty reception-slot-empty"><strong>Không có giờ trống ngày này</strong></div> : <div className="reception-slot-grid">{rescheduleSlots.map((slot) => <button type="button" key={slot.id} className={'reception-slot' + (String(slot.id) === rescheduleSlot ? ' selected' : '')} onClick={() => setRescheduleSlot(String(slot.id))}>{formatClinicDateTime(slot.startTime).split(' ')[1]}</button>)}</div>}<div className="reception-detail-actions"><button className="reception-secondary" type="button" onClick={() => setRescheduleMode(false)}>Quay lại</button><button className="reception-primary" type="button" disabled={!rescheduleSlot || mutating} onClick={() => void updateAppointment((id) => receptionService.rescheduleAppointment(accessToken, id, Number(rescheduleSlot)), 'Đã đổi khung giờ khám.')}>{mutating ? <Spinner /> : 'Xác nhận đổi lịch'}</button></div></div> : <div className="reception-detail-actions">
        {selected.status === 'PENDING' && <><button className="reception-primary" type="button" disabled={mutating} onClick={() => void updateAppointment((id) => receptionService.confirmAppointment(accessToken, id), 'Đã xác nhận lịch hẹn.')}>Xác nhận lịch</button><button className="reception-secondary reception-danger" type="button" disabled={mutating} onClick={() => void cancelSelected(true)}>Từ chối</button></>}
        {['PENDING', 'CONFIRMED'].includes(selected.status) && <><button className="reception-secondary" type="button" disabled={mutating} onClick={() => void updateAppointment((id) => receptionService.receiveCash(accessToken, id), 'Đã ghi nhận thanh toán tiền mặt.')}>Thu tiền mặt</button><button className="reception-secondary" type="button" disabled={mutating} onClick={() => { setRescheduleMode(true); setRescheduleSlot(''); setRescheduleDate(datePart(selected.startTime)) }}>Đổi lịch</button><button className="reception-secondary reception-danger" type="button" disabled={mutating} onClick={() => void cancelSelected()}>Hủy lịch</button></>}
        {selected.status === 'CONFIRMED' && <button className="reception-primary" type="button" disabled={mutating} onClick={() => void updateAppointment((id) => receptionService.checkIn(accessToken, id), 'Check-in thành công.')}>Check-in</button>}
        {['CONFIRMED', 'CHECKED_IN'].includes(selected.status) && <button className="reception-secondary reception-danger" type="button" disabled={mutating} onClick={() => void markSelectedNoShow()}>Vắng mặt</button>}
        {mutating && <Spinner dark />}
      </div>}
    </section></div>}

    {absenceOpen && <div className="team-modal-backdrop" role="presentation" onMouseDown={(event) => { if (event.target === event.currentTarget) { setAbsenceOpen(false); setReassignTarget(null) } }}><section className="team-dialog workspace-dialog reception-dialog" role="dialog" aria-modal="true" aria-labelledby="absence-title">
      <div className="team-dialog-heading"><div><p className="team-dialog-kicker">ĐIỀU PHỐI LỊCH</p><h2 id="absence-title">Bác sĩ nghỉ đột xuất</h2></div><button className="dialog-close" type="button" onClick={() => { setAbsenceOpen(false); setReassignTarget(null) }} aria-label="Đóng">×</button></div>
      <p className="reception-note">Tải các lịch đang chờ hoặc đã xác nhận trong ngày nghỉ, sau đó chọn lịch cần chuyển sang bác sĩ/khung giờ khác.</p>
      <form className="reception-toolbar" onSubmit={loadAffected}><label><span>Bác sĩ nghỉ</span><select value={absenceDoctor} onChange={(event) => setAbsenceDoctor(event.target.value)} required><option value="">Chọn bác sĩ</option>{doctors.map((item) => <option key={item.id} value={item.id}>{item.fullName}</option>)}</select></label><label><span>Ngày nghỉ</span><input type="date" min={clinicTodayInput()} value={absenceDate} onChange={(event) => setAbsenceDate(event.target.value)} required /></label><button className="reception-primary" type="submit" disabled={affectedLoading || !absenceDoctor}>{affectedLoading ? <Spinner /> : 'Tìm lịch bị ảnh hưởng'}</button></form>
      {affectedError && <div className="reception-modal-notice"><NoticeBox notice={{ kind: 'error', text: affectedError }} /></div>}
      {affectedLoading && <div className="reception-page-state"><Spinner dark /> Đang tải lịch bị ảnh hưởng...</div>}
      {!affectedLoading && affected.length > 0 && <div className="reception-affected-list">{affected.map((item) => <div className="reception-affected-row" key={item.id}><div><strong>{item.patientName} · {formatClinicDateTime(item.startTime)}</strong><p>{item.serviceName} · {workspaceStatusLabel(item.status)} · Lịch #{item.id}</p></div><button className="reception-secondary" type="button" onClick={() => { setReassignTarget(item); setReassignDoctor(''); setReassignSlot('') }}>Điều phối</button></div>)}</div>}
      {!affectedLoading && affected.length === 0 && !affectedError && <div className="reception-empty"><strong>Chưa có lịch bị ảnh hưởng</strong><span>Chọn bác sĩ và ngày nghỉ để tra cứu.</span></div>}
      {reassignTarget && <form className="reception-reassign-form reception-form" onSubmit={saveReassignment}><h3>Chuyển lịch #{reassignTarget.id}</h3><div className="reception-form-grid"><label><span>Bác sĩ thay thế</span><select value={reassignDoctor} onChange={(event) => { setReassignDoctor(event.target.value); setReassignSlot('') }} required><option value="">Chọn bác sĩ</option>{otherDoctors.map((item) => <option key={item.id} value={item.id}>{item.fullName} · {item.specialtyName}</option>)}</select></label><div><span className="reception-label">Khung giờ mới</span>{slotsLoading ? <Spinner dark /> : reassignSlots.length === 0 ? <small className="reception-note">Chọn bác sĩ để xem giờ trống.</small> : <select value={reassignSlot} onChange={(event) => setReassignSlot(event.target.value)} required><option value="">Chọn khung giờ</option>{reassignSlots.map((slot) => <option key={slot.id} value={slot.id}>{formatClinicDateTime(slot.startTime)}</option>)}</select>}</div></div><div className="team-dialog-actions"><button className="team-edit-button" type="button" onClick={() => setReassignTarget(null)}>Hủy</button><button className="team-create-button" type="submit" disabled={mutating || !reassignSlot}>{mutating ? <Spinner /> : 'Lưu điều phối'}</button></div></form>}
    </section></div>}
  </ReceptionLayout>
}
