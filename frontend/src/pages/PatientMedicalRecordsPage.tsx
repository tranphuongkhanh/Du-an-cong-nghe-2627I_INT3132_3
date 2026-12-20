import { useEffect, useMemo, useState } from 'react'
import NoticeBox from '../components/ui/NoticeBox'
import ActionToast from '../components/ui/ActionToast'
import { PatientEmpty, PatientHeading, downloadBlob } from '../components/patient/PatientUi'
import PatientLayout from '../layouts/PatientLayout'
import { useAuthSession } from '../hooks/useAuthSession'
import { patientService } from '../services/patientService'
import type { MedicalRecord, PatientProfile } from '../services/patientService'
import { formatClinicDate, formatClinicDateTime } from '../utils/dates'
import { getErrorMessage } from '../utils/apiErrors'

export default function PatientMedicalRecordsPage() {
  const { session } = useAuthSession()
  const token = session?.accessToken || ''
  const [profiles, setProfiles] = useState<PatientProfile[]>([])
  const [records, setRecords] = useState<MedicalRecord[]>([])
  const [profileFilter, setProfileFilter] = useState('')
  const [expanded, setExpanded] = useState<number | null>(null)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [notice, setNotice] = useState<{ kind: 'success' | 'error'; text: string } | null>(null)
  const [downloading, setDownloading] = useState('')

  useEffect(() => {
    if (!token) return
    let active = true
    Promise.all([patientService.profiles(token), patientService.medicalRecords(token)])
      .then(([profileResult, recordResult]) => { if (active) { setProfiles(profileResult.data || []); setRecords(recordResult.data || []) } })
      .catch((reason: unknown) => { if (active) setError(getErrorMessage(reason)) })
      .finally(() => { if (active) setLoading(false) })
    return () => { active = false }
  }, [token])

  const filtered = useMemo(() => records.filter((record) => !profileFilter || record.patientProfileId === Number(profileFilter)), [records, profileFilter])
  async function downloadRecord(path: string, fileName: string, key: string) {
    setDownloading(key); setNotice(null)
    try {
      const result = await patientService.downloadFile(token, path)
      downloadBlob(result.blob, fileName)
    } catch (reason) { setNotice({ kind: 'error', text: getErrorMessage(reason) }) }
    finally { setDownloading('') }
  }

  return <PatientLayout title="Hồ sơ y tế" activePage="medical">
    <PatientHeading title="Hồ sơ y tế" description="Tra cứu chẩn đoán, lời dặn của bác sĩ, đơn thuốc và tệp đính kèm sau buổi khám." />
    <ActionToast notice={notice} setNotice={setNotice} />
    <section className="patient-card patient-filter-card"><label>Hồ sơ bệnh nhân<select value={profileFilter} onChange={(event) => setProfileFilter(event.target.value)}><option value="">Tất cả hồ sơ</option>{profiles.map((profile) => <option key={profile.id} value={profile.id}>{profile.fullName}</option>)}</select></label><span className="patient-record-count">{filtered.length} hồ sơ khám</span></section>
    <NoticeBox notice={error ? { kind: 'error', text: error } : null} />
    <div className="patient-record-list">{loading ? <section className="patient-card"><PatientEmpty title="Đang tải hồ sơ y tế…" /></section> : filtered.length ? filtered.slice().sort((a,b) => b.createdAt.localeCompare(a.createdAt)).map((record) => <article className="patient-card patient-record-card" key={record.id}>
      <button className="patient-record-toggle" type="button" onClick={() => setExpanded(expanded === record.id ? null : record.id)} aria-expanded={expanded === record.id}><span className="patient-record-date"><strong>{new Date(record.createdAt).toLocaleDateString('vi-VN', { day: '2-digit', timeZone: 'Asia/Ho_Chi_Minh' })}</strong><small>{new Date(record.createdAt).toLocaleDateString('vi-VN', { month: 'short', year: 'numeric', timeZone: 'Asia/Ho_Chi_Minh' })}</small></span><span className="patient-record-summary"><strong>{record.diagnosis || 'Kết quả khám'}</strong><small>{record.patientName} · {formatClinicDateTime(record.createdAt)}</small></span><span className="patient-record-doctor">Mã lịch #{record.appointmentId}</span><span className="patient-record-chevron">{expanded === record.id ? '−' : '+'}</span></button>
      {expanded === record.id && <div className="patient-record-content"><div className="patient-record-meta"><div><dt>Triệu chứng</dt><dd>{record.symptoms || 'Không có ghi chú'}</dd></div><div><dt>Chẩn đoán</dt><dd>{record.diagnosis || 'Chưa cập nhật'}</dd></div><div><dt>Lời dặn của bác sĩ</dt><dd>{record.advice || 'Không có hướng dẫn bổ sung'}</dd></div>{record.weightKg != null && <div><dt>Cân nặng</dt><dd>{record.weightKg.toLocaleString('vi-VN')} kg</dd></div>}<div><dt>Lịch tái khám</dt><dd>{record.followUpDate ? formatClinicDate(record.followUpDate) : 'Chưa hẹn'}</dd></div></div>
        <section className="patient-record-section"><h3>Đơn thuốc <span className="patient-badge">{record.prescriptions?.length || 0}</span></h3>{record.prescriptionCode && <p>Mã đơn thuốc điện tử: <strong>{record.prescriptionCode}</strong></p>}{record.prescriptions?.length ? <div className="patient-prescription-list">{record.prescriptions.map((prescription, index) => <div className="patient-prescription" key={`${record.id}-${index}`}><strong>{prescription.drugName}</strong><span>{prescription.dosage}</span><small>Số lượng {prescription.quantity ?? 'Chưa cập nhật'}{prescription.unit ? ` ${prescription.unit}` : ''}</small></div>)}</div> : <p className="patient-muted">Không có đơn thuốc trong hồ sơ này.</p>}{!!record.prescriptions?.length && <button className="patient-download-link" type="button" disabled={downloading === `pdf-${record.id}`} onClick={() => downloadRecord(`/medical-records/${record.id}/prescription`, `don-thuoc-${record.id}.pdf`, `pdf-${record.id}`)}>{downloading === `pdf-${record.id}` ? 'Đang tải…' : 'Tải đơn thuốc PDF'}</button>}</section>
        <section className="patient-record-section"><h3>Tệp đính kèm</h3>{record.attachments?.length ? <ul className="patient-attachment-list">{record.attachments.map((file) => <li key={file.id}><span><strong>{file.fileName}</strong><small>{file.fileType} · {Math.max(1, Math.round(file.fileSize / 1024))} KB</small></span><button className="patient-download-link" disabled={downloading === `file-${file.id}`} type="button" onClick={() => downloadRecord(`/attachments/${file.id}/download`, file.fileName, `file-${file.id}`)}>{downloading === `file-${file.id}` ? 'Đang tải…' : 'Tải xuống'}</button></li>)}</ul> : <p className="patient-muted">Không có tệp đính kèm.</p>}</section>
      </div>}
    </article>) : <section className="patient-card"><PatientEmpty title="Chưa có hồ sơ y tế" detail="Kết quả khám sẽ xuất hiện tại đây sau khi bác sĩ hoàn tất buổi khám." /></section>}</div>
  </PatientLayout>
}
