import { useConfirmation } from '../context/ConfirmationContext'
import SpecialtySelect from '../components/ui/SpecialtySelect'
import { useEffect, useMemo, useRef, useState } from 'react'
import { useLocation, useNavigate } from 'react-router-dom'
import type { BookingSuggestion } from '../services/aiChatService'
import type { FormEvent } from 'react'
import NoticeBox from '../components/ui/NoticeBox'
import ActionToast from '../components/ui/ActionToast'
import { PatientEmpty, PatientHeading, PatientStatus } from '../components/patient/PatientUi'
import PaymentDetails from '../components/patient/PaymentDetails'
import PatientLayout from '../layouts/PatientLayout'
import { useAuthSession } from '../hooks/useAuthSession'
import { patientService } from '../services/patientService'
import type { Appointment, BookingLookup, ClinicService, Doctor, Payment, PatientProfile, Specialty, TimeSlot } from '../services/patientService'
import { clinicApiDate as apiDate, clinicDateInputValue as ymd, formatClinicDateTime, formatVnd } from '../utils/dates'
import { getErrorMessage } from '../utils/apiErrors'

type BookingMode = 'new' | 'reschedule'
export default function PatientAppointmentsPage() {
  const location = useLocation()
  const navigate = useNavigate()
  const consumed = useRef('')
  const suggestedSlot = useRef<number | undefined>(undefined)
  const [slotRefresh, setSlotRefresh] = useState(0)
  const [suggestedDoctor, setSuggestedDoctor] = useState<number>()
  const [loadingSlots, setLoadingSlots] = useState(false)
  const { confirm } = useConfirmation()
  const { session } = useAuthSession()
  const token = session?.accessToken || ''
  const [appointments, setAppointments] = useState<Appointment[]>([])
  const [paymentId, setPaymentId] = useState<number | null>(null)
  const [payments, setPayments] = useState<Payment[]>([])
  const [now, setNow] = useState(Date.now)
  const [profiles, setProfiles] = useState<PatientProfile[]>([])
  const [specialties, setSpecialties] = useState<Specialty[]>([])
  const [doctors, setDoctors] = useState<Doctor[]>([])
  const [services, setServices] = useState<ClinicService[]>([])
  const [slots, setSlots] = useState<TimeSlot[]>([])
  const [statusFilter, setStatusFilter] = useState('')
  const [profileFilter, setProfileFilter] = useState('')
  const [mode, setMode] = useState<BookingMode>('new')
  const [bookingOpen, setBookingOpen] = useState(false)
  const [selectedAppointment, setSelectedAppointment] = useState<Appointment | null>(null)
  const [specialtyId, setSpecialtyId] = useState('')
  const [doctorId, setDoctorId] = useState('')
  const [profileId, setProfileId] = useState('')
  const [serviceId, setServiceId] = useState('')
  const [slotId, setSlotId] = useState('')
  const [visitDate, setVisitDate] = useState(ymd(new Date(Date.now() + 86400000)))
  const [reasonText, setReasonText] = useState('')
  const [loading, setLoading] = useState(true)
  const [saving, setSaving] = useState(false)
  const [payingId, setPayingId] = useState<number | null>(null)
  const [error, setError] = useState('')
  const [modalError, setModalError] = useState('')
  const [notice, setNotice] = useState<{ kind: 'success' | 'error'; text: string } | null>(null)
  const [refresh, setRefresh] = useState(0)
  const [reviewAppointment, setReviewAppointment] = useState<Appointment | null>(null)
  const [rating, setRating] = useState('5')
  const [reviewComment, setReviewComment] = useState('')

  useEffect(() => {
    if (!token) return
    let active = true
    setLoading(true); setError('')
    Promise.all([patientService.appointments(token), patientService.profiles(token), patientService.payments(token), patientService.specialties(token), patientService.services(token)])
      .then(([appt, prof, pay, specs, clinicServices]) => {
        if (!active) return
        setNow(Date.now())
        setAppointments(appt.data || []); setProfiles(prof.data || []); setPayments(pay.data || [])
        setSpecialties(specs.data || []); setServices(clinicServices.data || [])
      }).catch((reason: unknown) => { if (active) setError(getErrorMessage(reason)) })
      .finally(() => { if (active) setLoading(false) })
    return () => { active = false }
  }, [token, refresh])

  useEffect(() => {
    const refreshOnReturn = () => {
      if (document.hidden) return
      setNow(Date.now())
      setRefresh(value => value + 1)
    }
    document.addEventListener('visibilitychange', refreshOnReturn)
    return () => document.removeEventListener('visibilitychange', refreshOnReturn)
  }, [])

  const paidAppointmentIds = useMemo(() => new Set(payments
    .filter(payment => payment.status === 'PAID')
    .map(payment => payment.appointmentId)), [payments])
  const pendingHoldDeadlines = useMemo(() => new Map(appointments
    .filter(appointment => appointment.status === 'PENDING' && !paidAppointmentIds.has(appointment.id))
    .map(appointment => [appointment.id, Date.parse(appointment.holdExpiresAt ?? '')] as const)
    .filter(([, deadline]) => Number.isFinite(deadline))), [appointments, paidAppointmentIds])
  const hasExpiredHolds = Array.from(pendingHoldDeadlines.values()).some(deadline => deadline <= now)

  useEffect(() => {
    // Only the hold countdown needs a one-second tick. Otherwise wake at the next action cutoff.
    let next = Infinity
    for (const deadline of pendingHoldDeadlines.values()) {
      if (deadline > now) next = Math.min(next, now + 1000, deadline)
    }
    for (const item of appointments) {
      for (const value of [item.cancelUntil, item.rescheduleUntil]) {
        const cutoff = Date.parse(value ?? '')
        if (cutoff >= now) next = Math.min(next, cutoff + 1)
      }
    }
    if (!Number.isFinite(next)) return
    const delay = Math.min(86400000, Math.max(0, next - Date.now()))
    const timer = window.setTimeout(() => setNow(Date.now()), delay)
    return () => window.clearTimeout(timer)
  }, [appointments, pendingHoldDeadlines, now])

  useEffect(() => {
    if (!token || loading || !hasExpiredHolds) return
    let active = true
    let timer: number | undefined

    async function syncExpiredHolds() {
      try {
        const [appointmentsResult, paymentsResult] = await Promise.all([
          patientService.appointments(token), patientService.payments(token),
        ])
        if (!active) return
        setAppointments(appointmentsResult.data || [])
        setPayments(paymentsResult.data || [])
      } catch {
        // Keep the expired state visible and retry when the server is reachable.
      } finally {
        if (active) timer = window.setTimeout(syncExpiredHolds, 5000)
      }
    }

    void syncExpiredHolds()
    return () => {
      active = false
      window.clearTimeout(timer)
    }
  }, [token, refresh, loading, hasExpiredHolds])

  useEffect(() => {
    const suggestion: Partial<BookingSuggestion> | undefined = location.state?.aiBooking
    const lookup = location.state?.bookingLookup as BookingLookup | undefined
    if ((!suggestion && !lookup) || loading || error || consumed.current === location.key) return
    consumed.current = location.key
    navigate(location.pathname, { replace: true, state: null })
    const { profileId: profile, slotId: slot, startTime } = suggestion ?? {}
    const spec = lookup?.specialtyId ?? suggestion?.specialtyId
    const doctor = lookup?.doctorId ?? suggestion?.doctorId
    const valid = specialties.some(item => item.id === spec && item.active)
    const hasProfile = profiles.some(item => item.id === profile)
    setMode('new')
    setSelectedAppointment(null)
    setProfileId(hasProfile ? String(profile) : '')
    setSpecialtyId(valid ? String(spec) : '')
    setDoctorId(valid && doctor ? String(doctor) : '')
    setSuggestedDoctor(valid ? doctor : undefined)
    setServiceId('')
    setSlots([])
    setSlotId('')
    setReasonText('')
    const today = ymd(new Date())
    const date = startTime && Date.parse(startTime) > Date.now() ? ymd(new Date(startTime)) : today
    setVisitDate(lookup && lookup.visitDate >= today ? lookup.visitDate : date)
    suggestedSlot.current = valid ? slot : undefined
    setSlotRefresh(value => value + 1)
    setModalError(spec && !valid ? 'Chuyên khoa không còn hoạt động. Vui lòng chọn lại.'
      : profile && !hasProfile ? 'Hồ sơ không còn khả dụng. Vui lòng chọn người khám.' : '')
    setBookingOpen(true)
  }, [location, navigate, loading, error, specialties, profiles])

  useEffect(() => {
    if (!token) return
    let active = true
    patientService.doctors(token, specialtyId ? Number(specialtyId) : undefined)
      .then(async result => {
        if (!active) return
        const choices = result.data?.content ?? []
        setDoctors(choices)
        if (suggestedDoctor && !choices.some(item => item.id === suggestedDoctor)) {
          const { data } = await patientService.doctor(token, suggestedDoctor)
          if (!active) return
          if (data?.specialtyId !== Number(specialtyId)) throw new Error('Bác sĩ đã thay đổi chuyên khoa.')
          setDoctors([data, ...choices])
        }
      })
      .catch(() => {
        if (!active) return
        if (suggestedDoctor) {
          setDoctorId('')
          setModalError('Không tải được bác sĩ gợi ý. Vui lòng chọn lại.')
        } else setDoctors([])
      })
    return () => { active = false }
  }, [token, specialtyId, suggestedDoctor])

  // A suggested doctor may be outside the first page of results.
  const resolvingDoctor = !!suggestedDoctor && Number(doctorId) === suggestedDoctor
    && !doctors.some(item => item.id === suggestedDoctor && item.specialtyId === Number(specialtyId))
  useEffect(() => {
    if (!token || !doctorId || !visitDate || resolvingDoctor) {
      setSlots([]); setLoadingSlots(resolvingDoctor); return
    }
    let active = true
    setSlots([]); setSlotId(''); setLoadingSlots(true)
    patientService.slots(token, Number(doctorId), apiDate(visitDate), apiDate(visitDate))
      .then(result => {
        if (!active) return
        const choices = (result.data ?? []).filter(slot => slot.status === 'AVAILABLE')
        setSlots(choices)
        const wanted = suggestedSlot.current
        if (wanted) {
          suggestedSlot.current = undefined
          if (choices.some(slot => slot.id === wanted)) setSlotId(String(wanted))
          else setModalError('Giờ gợi ý đã hết chỗ. Hãy chọn giờ khác hoặc cập nhật lịch trong trợ lý.')
        }
      })
      .catch((reason: unknown) => { if (active) setModalError(getErrorMessage(reason)) })
      .finally(() => { if (active) setLoadingSlots(false) })
    return () => { active = false }
  }, [token, doctorId, visitDate, slotRefresh, resolvingDoctor])

  const visibleAppointments = useMemo(() => appointments.filter((item) => (!statusFilter || item.status === statusFilter) && (!profileFilter || item.profileId === Number(profileFilter))), [appointments, statusFilter, profileFilter])
  const doctorChoices = doctors.filter((doctor) => !specialtyId || doctor.specialtyId === Number(specialtyId))
  const serviceChoices = services.filter((service) => !specialtyId || service.specialtyId === Number(specialtyId))

  function openNewBooking() {
    suggestedSlot.current = undefined; setSuggestedDoctor(undefined)
    setMode('new'); setSelectedAppointment(null); setBookingOpen(true); setModalError('')
    setProfileId(profiles[0] ? String(profiles[0].id) : ''); setSpecialtyId(''); setDoctorId(''); setServiceId(''); setSlotId(''); setReasonText('')
    setVisitDate(ymd(new Date(Date.now() + 86400000)))
  }
  function openReschedule(appointment: Appointment) {
    suggestedSlot.current = undefined; setSuggestedDoctor(undefined)
    const doctor = doctors.find((item) => item.id === appointment.doctorId)
    setMode('reschedule'); setSelectedAppointment(appointment); setBookingOpen(true); setModalError('')
    setProfileId(String(appointment.profileId)); setSpecialtyId(doctor?.specialtyId ? String(doctor.specialtyId) : '')
    setDoctorId(String(appointment.doctorId)); setServiceId(String(appointment.serviceId)); setSlotId(''); setReasonText(appointment.reason || '')
    setVisitDate(ymd(new Date(Date.now() + 86400000)))
  }
  async function reload() { setRefresh((value) => value + 1) }

  async function submitBooking(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    if (mode === 'new' && !specialtyId) {
      setModalError('Vui lòng chọn chuyên khoa.')
      return
    }
    setSaving(true); setModalError('')
    try {
      if (mode === 'reschedule' && selectedAppointment) {
        await patientService.rescheduleAppointment(token, selectedAppointment.id, Number(slotId))
        setNotice({ kind: 'success', text: 'Đã gửi yêu cầu đổi khung giờ khám.' })
      } else {
        await patientService.createAppointment(token, { profileId: Number(profileId), slotId: Number(slotId), serviceId: Number(serviceId), reason: reasonText.trim() })
        setNotice({ kind: 'success', text: 'Đặt lịch thành công. Vui lòng thanh toán trong thời gian giữ chỗ để xác nhận lịch.' })
      }
      setBookingOpen(false); reload()
    } catch (reason) {
      setModalError(getErrorMessage(reason))
      if (mode === 'reschedule') void reload()
      setSlotRefresh(value => value + 1)
    }
    finally { setSaving(false) }
  }

  async function cancelAppointment(appointment: Appointment) {
    if (!await confirm({
      title: 'Hủy lịch khám?',
      message: `${appointment.serviceName} lúc ${formatClinicDateTime(appointment.startTime)}`,
      action: 'Hủy lịch',
      danger: true,
    })) return
    try { await patientService.cancelAppointment(token, appointment.id, 'Bệnh nhân yêu cầu hủy'); setNotice({ kind: 'success', text: 'Đã hủy lịch khám.' }); reload() }
    catch (reason) {
      setNotice({ kind: 'error', text: getErrorMessage(reason) })
      void reload()
    }
  }

  async function startPayment(appointment: Appointment) {
    const deadline = pendingHoldDeadlines.get(appointment.id)
    if (deadline !== undefined && deadline <= Date.now()) {
      setNow(Date.now())
      return
    }
    setPayingId(appointment.id)
    setNotice(null)
    try {
      const result = await patientService.createPayment(token, appointment.id)
      if (!result.data?.paymentUrl || !result.data.checkoutFields?.signature) {
        throw new Error('Cổng thanh toán chưa trả về thông tin thanh toán. Vui lòng thử lại sau.')
      }
      if (Date.parse(result.data.expiresAt) <= Date.now()) {
        setNow(Date.now())
        throw new Error('Lịch hẹn đã hết hạn giữ chỗ.')
      }

      document.getElementById('sepay-checkout-form')?.remove()
      const form = document.createElement('form')
      form.id = 'sepay-checkout-form'
      form.method = 'post'
      form.action = result.data.paymentUrl
      form.hidden = true
      for (const [name, value] of Object.entries(result.data.checkoutFields)) {
        const input = document.createElement('input')
        input.type = 'hidden'
        input.name = name
        input.value = value
        form.append(input)
      }
      document.body.append(form)
      form.submit()
    } catch (reason) {
      setNotice({ kind: 'error', text: getErrorMessage(reason) })
    } finally {
      setPayingId(null)
    }
  }

  async function submitReview(event: FormEvent<HTMLFormElement>) {
    event.preventDefault(); if (!reviewAppointment || reviewAppointment.reviewed || saving) return
    setSaving(true)
    try { await patientService.review(token, reviewAppointment.id, { rating: Number(rating), comment: reviewComment.trim() }); setAppointments(items => items.map(item => item.id === reviewAppointment.id ? { ...item, reviewed: true } : item)); setNotice({ kind: 'success', text: 'Cảm ơn bạn đã gửi đánh giá.' }); setReviewAppointment(null); setReviewComment('') }
    catch (reason) { setNotice({ kind: 'error', text: getErrorMessage(reason) }) }
    finally { setSaving(false) }
  }

  return <PatientLayout title="Lịch khám" activePage="appointments">
    <PatientHeading title="Lịch khám của tôi" description="Đặt lịch mới, theo dõi trạng thái và quản lý các buổi khám." action={<button className="patient-primary" type="button" onClick={openNewBooking}>＋ Đặt lịch khám</button>} />
    <ActionToast notice={notice} setNotice={setNotice} />
    <section className="patient-card patient-filter-card"><label>Lọc theo hồ sơ<select value={profileFilter} onChange={(event) => setProfileFilter(event.target.value)}><option value="">Tất cả hồ sơ</option>{profiles.map((profile) => <option key={profile.id} value={profile.id}>{profile.fullName}</option>)}</select></label><label>Trạng thái<select value={statusFilter} onChange={(event) => setStatusFilter(event.target.value)}><option value="">Tất cả trạng thái</option>{[['PENDING','Chờ xác nhận'],['CONFIRMED','Đã xác nhận'],['CHECKED_IN','Đã tiếp nhận'],['IN_PROGRESS','Đang khám'],['COMPLETED','Đã hoàn tất'],['CANCELLED','Đã hủy'],['NO_SHOW','Không đến khám']].map(([key, label]) => <option key={key} value={key}>{label}</option>)}</select></label><button className="patient-soft-button" type="button" onClick={reload}>Làm mới</button></section>
    <NoticeBox notice={error ? { kind: 'error', text: error } : null} />
    <section className="patient-card patient-table-card"><div className="patient-panel-head"><div><h2>Danh sách lịch hẹn</h2><p>{visibleAppointments.length} lịch hẹn</p></div></div>
      {loading ? <PatientEmpty title="Đang tải lịch khám…" /> : visibleAppointments.length ? <div className="patient-table-scroll"><table className="patient-table"><thead><tr><th scope="col" className="table-row-number">STT</th><th>Thời gian</th><th>Người khám</th><th>Bác sĩ & dịch vụ</th><th>Chi phí</th><th>Trạng thái</th><th>Thao tác</th></tr></thead><tbody>{visibleAppointments.slice().sort((a,b) => b.startTime.localeCompare(a.startTime)).map((appointment, rowIndex) => {
        const paid = paidAppointmentIds.has(appointment.id)
        const deadline = pendingHoldDeadlines.get(appointment.id)
        const secondsLeft = deadline === undefined ? undefined : Math.max(0, Math.ceil((deadline - now) / 1000))
        const holdExpired = secondsLeft === 0
        const manageable = !holdExpired && ['PENDING','CONFIRMED'].includes(appointment.status)
        const cancelUntil = appointment.cancelUntil
        const rescheduleUntil = appointment.rescheduleUntil
        return <tr key={appointment.id}><td className="table-row-number">{rowIndex + 1}</td><td><strong>{formatClinicDateTime(appointment.startTime)}</strong><small>Mã lịch khám #{appointment.id}</small></td><td>{appointment.patientName}</td><td><strong>{appointment.doctorName}</strong><small>{appointment.serviceName}</small></td><td>{formatVnd(appointment.fee)}</td><td>
          <PatientStatus value={appointment.status} />
          {(holdExpired || appointment.paymentTimedOut) ? <small className="patient-hold-expired">Hết hạn giữ chỗ</small>
            : secondsLeft !== undefined && appointment.holdExpiresAt ? <>
              <small className="patient-hold-deadline">Thanh toán trước <time dateTime={appointment.holdExpiresAt}>{formatClinicDateTime(appointment.holdExpiresAt)}</time></small>
              <small className="patient-hold-countdown" role="timer">Còn {Math.floor(secondsLeft / 60)}:{String(secondsLeft % 60).padStart(2, '0')}</small>
            </> : appointment.status === 'PENDING' && <small>{paid ? 'Đã thanh toán' : 'Chưa thanh toán'}</small>}
        </td><td><div className="patient-actions">
          {appointment.status === 'PENDING' && !paid && <button className="patient-soft-button patient-payment-button" type="button" disabled={payingId !== null || holdExpired} onClick={() => startPayment(appointment)}>{!holdExpired && payingId === appointment.id ? 'Đang kết nối…' : 'Thanh toán'}</button>}
          {manageable && rescheduleUntil && now <= Date.parse(rescheduleUntil) &&
            <button className="patient-soft-button" type="button" title={'Hạn đổi lịch ' + formatClinicDateTime(rescheduleUntil)}
              onClick={() => openReschedule(appointment)}>Đổi lịch</button>}
          {manageable && cancelUntil && now <= Date.parse(cancelUntil) &&
            <button className="patient-soft-button patient-danger" type="button" title={'Hạn hủy lịch ' + formatClinicDateTime(cancelUntil)}
              onClick={() => cancelAppointment(appointment)}>Hủy</button>}
          {appointment.status === 'COMPLETED' && <span className="patient-review-action" title={appointment.reviewed ? 'Đã đánh giá' : undefined} tabIndex={appointment.reviewed ? 0 : undefined}>
            <button className="patient-soft-button" type="button" disabled={appointment.reviewed} onClick={() => { setReviewAppointment(appointment); setRating('5'); setReviewComment('') }}>Đánh giá</button>
            {appointment.reviewed && <span className="patient-review-tooltip" role="tooltip">Đã đánh giá</span>}
          </span>}
        </div></td></tr>
      })}</tbody></table></div> : <PatientEmpty title="Chưa có lịch hẹn phù hợp" detail="Chọn đặt lịch khám để tìm bác sĩ và khung giờ còn trống." />}
    </section>
    {paymentId !== null && <PaymentDetails token={token} id={paymentId} onClose={() => setPaymentId(null)} />}
    <section className="patient-card patient-table-card"><div className="patient-panel-head"><div><h2>Lịch sử thanh toán</h2><p>Chọn mã giao dịch để xem chi tiết.</p></div></div>{payments.length ? <div className="patient-table-scroll"><table className="patient-table"><thead><tr><th scope="col" className="table-row-number">STT</th><th>Mã giao dịch</th><th>Mã lịch khám</th><th>Ngày tạo</th><th>Số tiền</th><th>Hình thức</th><th>Trạng thái</th></tr></thead><tbody>{payments.map((payment, rowIndex) => <tr key={payment.id}><td className="table-row-number">{rowIndex + 1}</td><td><button className="patient-soft-button" type="button" aria-label={'Chi tiết giao dịch ' + (payment.txnRef || payment.id)} onClick={() => setPaymentId(payment.id)}>#{payment.txnRef || payment.id}</button></td><td>#{payment.appointmentId}</td><td>{formatClinicDateTime(payment.createdAt)}</td><td>{formatVnd(payment.amount)}</td><td>{payment.method || payment.gateway || '—'}</td><td><PatientStatus value={payment.status} /></td></tr>)}</tbody></table></div> : <PatientEmpty title="Chưa có giao dịch thanh toán" detail="Lịch sử sẽ được cập nhật sau khi bạn thanh toán lịch khám." />}</section>

    {bookingOpen && <div className="patient-modal-backdrop" role="presentation" onMouseDown={(event) => { if (event.target === event.currentTarget) setBookingOpen(false) }}><section className="patient-modal" role="dialog" aria-modal="true" aria-labelledby="booking-title"><div className="patient-modal-head"><div><h2 id="booking-title">{mode === 'new' ? 'Đặt lịch khám' : 'Đổi khung giờ khám'}</h2><p>{mode === 'new' ? 'Chọn người khám, dịch vụ và thời gian phù hợp.' : `Chọn khung giờ mới cùng bác sĩ ${selectedAppointment?.doctorName}.`}</p></div><button type="button" className="patient-modal-close" onClick={() => setBookingOpen(false)} aria-label="Đóng">×</button></div><NoticeBox notice={modalError ? { kind: 'error', text: modalError } : null} />
      <form className="patient-form" onSubmit={submitBooking}><div className="patient-form-grid">
        <label>Hồ sơ người khám<select required value={profileId} onChange={(event) => setProfileId(event.target.value)}><option value="">Chọn người khám</option>{profiles.map((profile) => <option key={profile.id} value={profile.id}>{profile.fullName}</option>)}</select></label>
        {mode === 'new' ? <>
          <SpecialtySelect options={specialties} value={specialtyId} onChange={(value) => { setSpecialtyId(value); setDoctorId(''); setServiceId(''); setSuggestedDoctor(undefined); suggestedSlot.current = undefined }} />
          <label>Bác sĩ<select required value={doctorId} onChange={(event) => { suggestedSlot.current = undefined; setDoctorId(event.target.value); setModalError('') }}><option value="">Chọn bác sĩ</option>{doctorChoices.map((item) => <option key={item.id} value={item.id}>{item.fullName}{item.specialtyName ? ` · ${item.specialtyName}` : ''}</option>)}</select></label>
          <label>Dịch vụ khám<select required value={serviceId} onChange={(event) => setServiceId(event.target.value)}><option value="">Chọn dịch vụ</option>{serviceChoices.map((item) => <option key={item.id} value={item.id}>{item.name} · {formatVnd(item.price)}</option>)}</select></label>
        </> : <label>Bác sĩ<input readOnly value={selectedAppointment?.doctorName || ''} /></label>}
        <label>Ngày khám<input required type="date" min={ymd(new Date())} value={visitDate} onChange={(event) => { suggestedSlot.current = undefined; setVisitDate(event.target.value); setModalError('') }} /></label>
      </div>
      <div className="patient-slot-picker"><span>Khung giờ còn trống</span>{loadingSlots ? <span>Đang tải giờ khám…</span> : slots.length ? <div className="patient-slot-list">{slots.map((slot) => <label key={slot.id} className={slotId === String(slot.id) ? 'selected' : ''}><input type="radio" name="slotId" required value={slot.id} checked={slotId === String(slot.id)} onChange={(event) => setSlotId(event.target.value)} /><span>{new Date(slot.startTime).toLocaleTimeString('vi-VN', { hour: '2-digit', minute: '2-digit', timeZone: 'Asia/Ho_Chi_Minh' })} – {new Date(slot.endTime).toLocaleTimeString('vi-VN', { hour: '2-digit', minute: '2-digit', timeZone: 'Asia/Ho_Chi_Minh' })}</span></label>)}</div> : <div className="patient-slot-empty">{doctorId ? 'Không có khung giờ trống trong ngày đã chọn.' : 'Chọn bác sĩ để xem khung giờ.'}</div>}</div>
      {mode === 'new' && <label>Lý do khám<textarea maxLength={2000} rows={3} value={reasonText} onChange={(event) => setReasonText(event.target.value)} placeholder="Mô tả ngắn triệu chứng hoặc nhu cầu khám (không bắt buộc)" /></label>}
      {mode === 'reschedule' && <p className="patient-info-callout">Bạn chỉ có thể đổi sang khung giờ khác của cùng bác sĩ. Yêu cầu đổi lịch cần trước giờ hẹn ít nhất theo quy định của phòng khám.</p>}
      <div className="patient-modal-actions"><button type="button" className="patient-soft-button" onClick={() => setBookingOpen(false)}>Đóng</button><button className="patient-primary" disabled={saving || loadingSlots || !slots.length || !slotId} type="submit">{saving ? 'Đang lưu…' : mode === 'new' ? 'Xác nhận đặt lịch' : 'Xác nhận đổi lịch'}</button></div></form></section></div>}

    {reviewAppointment && <div className="patient-modal-backdrop"><section className="patient-modal patient-review-modal" role="dialog" aria-modal="true" aria-labelledby="review-title"><div className="patient-modal-head"><div><h2 id="review-title">Đánh giá buổi khám</h2><p>{reviewAppointment.doctorName} · {reviewAppointment.serviceName}</p></div><button type="button" className="patient-modal-close" onClick={() => setReviewAppointment(null)} aria-label="Đóng">×</button></div><form className="patient-form" onSubmit={submitReview}><fieldset className="patient-rating"><legend>Mức độ hài lòng</legend>
        <div className="patient-rating-stars">{['Rất tệ', 'Không hài lòng', 'Bình thường', 'Hài lòng', 'Tuyệt vời'].map((label, index) => {
          const value = String(index + 1)
          return <label key={value} title={value + ' sao – ' + label}>
            <input type="radio" name="rating" value={value} checked={rating === value} onChange={() => setRating(value)} aria-label={value + ' sao – ' + label}/>
            <span aria-hidden="true" className={Number(rating) >= index + 1 ? 'is-selected' : ''}>★</span>
          </label>
        })}</div>
        <p>{rating} sao – {['Rất tệ', 'Không hài lòng', 'Bình thường', 'Hài lòng', 'Tuyệt vời'][Number(rating) - 1]}</p>
      </fieldset><label>Nhận xét<textarea rows={4} maxLength={1000} value={reviewComment} onChange={(event) => setReviewComment(event.target.value)} placeholder="Chia sẻ trải nghiệm của bạn" /></label><div className="patient-modal-actions"><button className="patient-soft-button" type="button" onClick={() => setReviewAppointment(null)}>Đóng</button><button className="patient-primary" disabled={saving || reviewAppointment.reviewed} title={reviewAppointment.reviewed ? 'Đã đánh giá' : undefined}>{saving ? 'Đang gửi…' : 'Gửi đánh giá'}</button></div></form></section></div>}
  </PatientLayout>
}
