import { useConfirmation } from '../context/ConfirmationContext'
import { useEffect, useState } from 'react'
import ReceptionLayout from '../layouts/ReceptionLayout'
import ActionToast from '../components/ui/ActionToast'
import Spinner from '../components/ui/Spinner'
import { WorkspaceStatus, clinicTodayInput } from '../components/admin/AdminWorkspace'
import { useAuthSession } from '../hooks/useAuthSession'
import { receptionService } from '../services/receptionService'
import type { ReceptionAppointment, ReceptionDoctor } from '../services/receptionService'
import { formatClinicDateTime } from '../utils/dates'
import { getErrorMessage } from '../utils/apiErrors'

export default function ReceptionQueuePage() {
  const { confirm } = useConfirmation()
  const { session } = useAuthSession()
  const accessToken = session?.accessToken || ''
  const [doctors, setDoctors] = useState<ReceptionDoctor[]>([])
  const [doctorId, setDoctorId] = useState('')
  const [date, setDate] = useState(clinicTodayInput())
  const [queue, setQueue] = useState<ReceptionAppointment[]>([])
  const [loadingDoctors, setLoadingDoctors] = useState(true)
  const [loadingQueue, setLoadingQueue] = useState(false)
  const [error, setError] = useState('')
  const [notice, setNotice] = useState<{ kind: 'success' | 'error'; text: string } | null>(null)
  const [refreshKey, setRefreshKey] = useState(0)
  const [updatingId, setUpdatingId] = useState<number | null>(null)

  useEffect(() => {
    if (!accessToken) return
    let current = true
    receptionService.listDoctors(accessToken).then((response) => {
      if (!current) return
      const items = (response.data?.content || []).filter((doctor) => doctor.active)
      setDoctors(items)
      if (items.length) setDoctorId(String(items[0].id))
    }).catch((reason: unknown) => { if (current) setError(getErrorMessage(reason)) })
      .finally(() => { if (current) setLoadingDoctors(false) })
    return () => { current = false }
  }, [accessToken])

  useEffect(() => {
    if (!accessToken || !doctorId || !date) return
    let current = true
    setLoadingQueue(true)
    setError('')
    receptionService.listQueue(accessToken, doctorId, date).then((response) => {
      if (current) setQueue(response.data || [])
    }).catch((reason: unknown) => { if (current) setError(getErrorMessage(reason)) })
      .finally(() => { if (current) setLoadingQueue(false) })
    return () => { current = false }
  }, [accessToken, doctorId, date, refreshKey])

  async function markNoShow(appointment: ReceptionAppointment) {
    if (!await confirm({
      title: `Đánh dấu ${appointment.patientName} vắng mặt?`,
      action: 'Đánh dấu vắng mặt',
      danger: true,
    })) return
    setUpdatingId(appointment.id)
    try {
      await receptionService.markNoShow(accessToken, appointment.id)
      setNotice({ kind: 'success', text: 'Đã ghi nhận bệnh nhân vắng mặt.' })
      setRefreshKey((value) => value + 1)
    } catch (reason) { setNotice({ kind: 'error', text: getErrorMessage(reason) }) }
    finally { setUpdatingId(null) }
  }

  const inProgress = queue.filter((item) => item.status === 'IN_PROGRESS').length
  const waiting = queue.filter((item) => item.status === 'CHECKED_IN').length

  return <ReceptionLayout title="Hàng chờ" activePage="queue">
    <div className="reception-heading"><div><h1>Hàng chờ khám</h1><p>Theo dõi bệnh nhân đã check-in theo bác sĩ và ngày khám.</p></div></div>
    <ActionToast notice={notice} setNotice={setNotice} />
    <section className="workspace-panel workspace-filter-panel"><div className="reception-toolbar"><label><span>Bác sĩ</span><select value={doctorId} onChange={(event) => setDoctorId(event.target.value)} disabled={loadingDoctors}><option value="">Chọn bác sĩ</option>{doctors.map((doctor) => <option key={doctor.id} value={doctor.id}>{doctor.fullName} · {doctor.specialtyName}</option>)}</select></label><label><span>Ngày khám</span><input type="date" value={date} onChange={(event) => setDate(event.target.value)} /></label><button className="reception-secondary" type="button" onClick={() => setRefreshKey((value) => value + 1)} disabled={!doctorId}>Làm mới hàng chờ</button></div></section>
    <div className="reception-queue-cards"><article><span>Đang chờ bác sĩ</span><strong>{loadingQueue ? '—' : waiting}</strong></article><article><span>Đang khám</span><strong>{loadingQueue ? '—' : inProgress}</strong></article><article><span>Bác sĩ</span><strong className="reception-queue-ticket">{doctors.find((item) => String(item.id) === doctorId)?.fullName || '—'}</strong></article></div>
    <section className="workspace-panel workspace-table-panel"><div className="workspace-panel-heading"><div><h2>Thứ tự tiếp đón</h2><p>{queue.length} bệnh nhân trong hàng chờ</p></div></div>
      {loadingQueue || loadingDoctors ? <div className="reception-page-state"><Spinner dark /> Đang tải hàng chờ...</div> : error ? <div className="reception-page-state"><strong>Không thể tải hàng chờ</strong><span>{error}</span></div> : !doctorId ? <div className="reception-empty"><strong>Chọn bác sĩ để xem hàng chờ</strong><span>Hàng chờ được phân theo bác sĩ và ngày khám.</span></div> : queue.length === 0 ? <div className="reception-empty"><strong>Chưa có bệnh nhân trong hàng chờ</strong><span>Bệnh nhân sẽ xuất hiện sau khi lễ tân check-in.</span></div> : <div className="workspace-table-scroll"><table className="reception-table"><thead><tr><th scope="col" className="table-row-number">STT</th><th>SỐ THỨ TỰ</th><th>BỆNH NHÂN</th><th>GIỜ HẸN</th><th>DỊCH VỤ</th><th>TRẠNG THÁI</th><th></th></tr></thead><tbody>{queue.map((item, index) => <tr key={item.id}><td className="table-row-number">{index + 1}</td><td><strong className="reception-queue-ticket">{item.queueNumber ? String(item.queueNumber).padStart(2, '0') : String(index + 1).padStart(2, '0')}</strong><small>Lịch #{item.id}</small></td><td><strong>{item.patientName}</strong><small>Hồ sơ #{item.profileId}</small></td><td>{formatClinicDateTime(item.startTime)}</td><td>{item.serviceName}</td><td><WorkspaceStatus value={item.status} /></td><td>{item.status === 'CHECKED_IN' && <button className="reception-secondary reception-danger" type="button" disabled={updatingId === item.id} onClick={() => void markNoShow(item)}>{updatingId === item.id ? <Spinner dark /> : 'Vắng mặt'}</button>}</td></tr>)}</tbody></table></div>}
    </section>
  </ReceptionLayout>
}
