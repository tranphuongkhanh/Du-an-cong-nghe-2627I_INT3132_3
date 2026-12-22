import { useEffect, useRef, useState, type FormEvent } from 'react'
import { doctorSelfService, type DoctorAppointment } from '../../services/doctorSelfService'
import { patientService, type TimeSlot } from '../../services/patientService'
import { clinicApiDate, clinicDateInputValue, formatClinicTime, formatVnd } from '../../utils/dates'
import { getErrorMessage } from '../../utils/apiErrors'

type Props = {
  token: string
  appointment: DoctorAppointment
  onClose: () => void
  onBooked: (result: DoctorAppointment) => void
}

export default function FollowUpDialog({ token, appointment, onClose, onBooked }: Props) {
  const dialog = useRef<HTMLDialogElement>(null)
  const today = clinicDateInputValue(new Date())
  const [date, setDate] = useState(today)
  const [slots, setSlots] = useState<TimeSlot[]>([])
  const [selected, setSelected] = useState('')
  const [loading, setLoading] = useState(true)
  const [saving, setSaving] = useState(false)
  const [error, setError] = useState('')
  const [refresh, setRefresh] = useState(0)

  useEffect(() => { dialog.current?.showModal() }, [])
  useEffect(() => {
    if (!date || date < today) return
    let active = true
    const day = clinicApiDate(date)
    setLoading(true)
    patientService.slots(token, appointment.doctorId, day, day)
      .then(result => {
        if (active) setSlots((result.data ?? []).filter(slot =>
          slot.status === 'AVAILABLE' && Date.parse(slot.startTime) > Date.now()))
      })
      .catch(reason => { if (active) setError(getErrorMessage(reason)) })
      .finally(() => { if (active) setLoading(false) })
    return () => { active = false }
  }, [token, appointment.doctorId, date, today, refresh])

  async function submit(event: FormEvent) {
    event.preventDefault()
    if (!selected || saving || loading) return
    setSaving(true)
    setError('')
    try {
      const result = await doctorSelfService.followUp(token, appointment.id, Number(selected))
      if (!result.data) throw new Error('Chưa nhận được thông tin lịch tái khám. Hãy kiểm tra danh sách lịch.')
      onBooked(result.data)
    } catch (reason) {
      setError(getErrorMessage(reason))
      setSelected('')
      setSlots([])
      setRefresh(value => value + 1)
      setSaving(false)
    }
  }

  return <dialog ref={dialog} className="confirmation-dialog" aria-labelledby="followup-title"
    onCancel={event => { if (saving) event.preventDefault() }} onClose={onClose}>
    <h2 id="followup-title">Đặt lịch tái khám</h2>
    <p>{appointment.patientName} · Hồ sơ #{appointment.profileId}</p>
    <p>{appointment.doctorName} · {appointment.serviceName} · {formatVnd(appointment.fee)}</p>
    <form className="doctor-form" onSubmit={submit}>
      <label>Ngày tái khám
        <input type="date" min={today} required disabled={saving} value={date} onChange={event => {
          setDate(event.target.value)
          setSelected('')
          setSlots([])
          setError('')
        }} />
      </label>
      {date && date >= today && (loading ? <p role="status">Đang tải khung giờ…</p> :
        slots.length ? <label>Khung giờ còn trống
          <select value={selected} required disabled={saving} onChange={event => setSelected(event.target.value)}>
            <option value="">Chọn giờ khám</option>
            {slots.map(slot => <option key={slot.id} value={slot.id}>
              {formatClinicTime(slot.startTime)} – {formatClinicTime(slot.endTime)}
            </option>)}
          </select>
        </label> : !error && <p>Không còn giờ trống trong ngày này. Hãy chọn ngày khác.</p>)}
      {error && <div className="doctor-error" role="alert">{error}</div>}
      <p>Thao tác này tạo lịch mới ở trạng thái chờ xác nhận. Vui lòng nhắc bệnh nhân thanh toán trước khi hết hạn giữ chỗ.</p>
      <div className="confirmation-actions">
        <button type="button" disabled={saving} onClick={onClose}>Đóng</button>
        <button className="confirmation-primary" disabled={loading || saving || !selected} type="submit">
          {saving ? 'Đang đặt…' : 'Xác nhận đặt lịch'}
        </button>
      </div>
    </form>
  </dialog>
}
