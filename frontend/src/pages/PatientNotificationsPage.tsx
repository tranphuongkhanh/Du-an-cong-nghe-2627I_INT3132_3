import { useEffect, useState } from 'react'
import NoticeBox from '../components/ui/NoticeBox'
import ActionToast from '../components/ui/ActionToast'
import { PatientEmpty, PatientHeading } from '../components/patient/PatientUi'
import PatientLayout from '../layouts/PatientLayout'
import { useAuthSession } from '../hooks/useAuthSession'
import { patientService } from '../services/patientService'
import type { PageData, PatientNotification } from '../services/patientService'
import { formatClinicDateTime } from '../utils/dates'
import { getErrorMessage } from '../utils/apiErrors'

export default function PatientNotificationsPage() {
  const { session } = useAuthSession()
  const token = session?.accessToken || ''
  const [page, setPage] = useState(0)
  const [data, setData] = useState<PageData<PatientNotification> | null>(null)
  const [unread, setUnread] = useState(0)
  const [unreadOnly, setUnreadOnly] = useState(false)
  const [loading, setLoading] = useState(true)
  const [savingId, setSavingId] = useState<number | null>(null)
  const [error, setError] = useState('')
  const [notice, setNotice] = useState<{ kind: 'success' | 'error'; text: string } | null>(null)
  const [refresh, setRefresh] = useState(0)

  useEffect(() => {
    if (!token) return
    let active = true
    setLoading(true); setError('')
    Promise.all([patientService.notifications(token, page, unreadOnly), patientService.unreadCount(token)])
      .then(([notifications, count]) => { if (active) { setData(notifications.data || null); setUnread(count.data || 0) } })
      .catch((reason: unknown) => { if (active) setError(getErrorMessage(reason)) })
      .finally(() => { if (active) setLoading(false) })
    return () => { active = false }
  }, [token, page, unreadOnly, refresh])

  async function markRead(item: PatientNotification) {
    if (item.read) return
    setSavingId(item.id)
    try { await patientService.markRead(token, item.id); setRefresh((value) => value + 1) }
    catch (reason) { setNotice({ kind: 'error', text: getErrorMessage(reason) }) }
    finally { setSavingId(null) }
  }
  async function markAll() {
    if (!unread) return
    setSavingId(-1)
    try { await patientService.markAllRead(token); setNotice({ kind: 'success', text: 'Đã đánh dấu tất cả thông báo là đã đọc.' }); setRefresh((value) => value + 1) }
    catch (reason) { setNotice({ kind: 'error', text: getErrorMessage(reason) }) }
    finally { setSavingId(null) }
  }

  return <PatientLayout title="Thông báo" activePage="notifications">
    <PatientHeading title="Thông báo" description="Cập nhật về lịch hẹn và hoạt động liên quan đến hồ sơ của bạn." action={<button className="patient-soft-button" disabled={!unread || savingId === -1} type="button" onClick={markAll}>{savingId === -1 ? 'Đang cập nhật…' : 'Đánh dấu tất cả đã đọc'}</button>} />
    <ActionToast notice={notice} setNotice={setNotice} /><NoticeBox notice={error ? { kind: 'error', text: error } : null} />
    <section className="patient-card patient-notification-panel"><div className="patient-panel-head"><div><h2>Hộp thư</h2><p>{unread} thông báo chưa đọc</p></div><label className="patient-toggle-filter"><input type="checkbox" checked={unreadOnly} onChange={(event) => { setUnreadOnly(event.target.checked); setPage(0) }} /> Chỉ xem chưa đọc</label></div>
      {loading ? <PatientEmpty title="Đang tải thông báo…" /> : data?.content.length ? data.content.map((item) => <article key={item.id} className={`patient-notice-card ${item.read ? '' : 'unread'}`}><span className="patient-notice-mark" aria-hidden="true" /><div className="patient-notice-content"><div className="patient-notice-title"><h3>{item.title}</h3>{!item.read && <span className="patient-badge">Mới</span>}</div><p>{item.content}</p><small>{formatClinicDateTime(item.createdAt || item.sentAt || '')}{item.appointmentId ? ` · Lịch hẹn #${item.appointmentId}` : ''}</small></div>{!item.read && <button className="patient-soft-button" type="button" disabled={savingId === item.id} onClick={() => markRead(item)}>{savingId === item.id ? 'Đang lưu…' : 'Đã đọc'}</button>}</article>) : <PatientEmpty title="Không có thông báo" detail={unreadOnly ? 'Bạn đã đọc hết thông báo.' : 'Thông báo mới về lịch hẹn sẽ xuất hiện tại đây.'} />}
      {data && data.totalPages > 1 && <div className="patient-pagination"><span>Trang {data.number + 1} / {data.totalPages}</span><div><button className="patient-soft-button" type="button" disabled={page <= 0} onClick={() => setPage((value) => Math.max(0, value - 1))}>Trước</button><button className="patient-soft-button" type="button" disabled={page + 1 >= data.totalPages} onClick={() => setPage((value) => value + 1)}>Sau</button></div></div>}
    </section>
  </PatientLayout>
}
