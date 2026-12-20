import { useEffect, useState } from 'react'
import type { FormEvent } from 'react'
import ReceptionLayout from '../layouts/ReceptionLayout'
import NoticeBox from '../components/ui/NoticeBox'
import ActionToast from '../components/ui/ActionToast'
import Spinner from '../components/ui/Spinner'
import { useAuthSession } from '../hooks/useAuthSession'
import { receptionService } from '../services/receptionService'
import type { ReceptionPatient } from '../services/receptionService'
import { formatClinicDate } from '../utils/dates'
import { getErrorMessage } from '../utils/apiErrors'

type PatientInput = { fullName: string; dob: string; gender: 'MALE' | 'FEMALE' | 'OTHER' | ''; phone: string; address: string; idNumber: string; insuranceNo: string }
const blankPatient: PatientInput = { fullName: '', dob: '', gender: '', phone: '', address: '', idNumber: '', insuranceNo: '' }

function PatientDialog({ token, patient, onClose, onSaved }: { token: string; patient: ReceptionPatient | null; onClose: () => void; onSaved: (message: string) => void }) {
  const [form, setForm] = useState<PatientInput>(patient ? { fullName: patient.fullName, dob: patient.dob, gender: patient.gender || '', phone: patient.phone || '', address: patient.address || '', idNumber: patient.idNumber || '', insuranceNo: patient.insuranceNo || '' } : blankPatient)
  const [error, setError] = useState('')
  const [saving, setSaving] = useState(false)

  async function submit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault(); setError('')
    if (!form.fullName.trim() || !form.dob) { setError('Nhập họ tên và ngày sinh.'); return }
    if (form.phone && !/^0\d{8,11}$/.test(form.phone)) { setError('Số điện thoại cần bắt đầu bằng 0 và có từ 9 đến 12 chữ số.'); return }
    const input = { ...form, fullName: form.fullName.trim(), gender: form.gender || null, phone: form.phone.trim() || null, address: form.address.trim() || null, idNumber: form.idNumber.trim() || null, insuranceNo: form.insuranceNo.trim() || null }
    setSaving(true)
    try {
      if (patient) await receptionService.updatePatient(token, patient.id, input)
      else await receptionService.createPatient(token, input)
      onSaved(patient ? 'Đã cập nhật hồ sơ hành chính.' : 'Đã tạo hồ sơ bệnh nhân vãng lai.')
    } catch (reason) { setError(getErrorMessage(reason)); setSaving(false) }
  }

  function change<K extends keyof PatientInput>(key: K, value: PatientInput[K]) { setForm((current) => ({ ...current, [key]: value })) }
  return <div className="team-modal-backdrop" role="presentation" onMouseDown={(event) => { if (event.target === event.currentTarget && !saving) onClose() }}><section className="team-dialog workspace-dialog reception-dialog" role="dialog" aria-modal="true" aria-labelledby="patient-dialog-title">
    <div className="team-dialog-heading"><div><p className="team-dialog-kicker">HỒ SƠ HÀNH CHÍNH</p><h2 id="patient-dialog-title">{patient ? 'Cập nhật bệnh nhân' : 'Tạo hồ sơ vãng lai'}</h2></div><button className="dialog-close" type="button" onClick={onClose} disabled={saving} aria-label="Đóng">×</button></div>
    <p className="reception-note">Nhân viên lễ tân chỉ cập nhật thông tin hành chính. Thông tin bệnh án không hiển thị tại khu vực này.</p>
    {error && <div className="reception-modal-notice"><NoticeBox notice={{ kind: 'error', text: error }} /></div>}
    <form className="reception-form" onSubmit={submit}>
      <label><span>Họ và tên</span><input value={form.fullName} onChange={(event) => change('fullName', event.target.value)} maxLength={150} required /></label>
      <div className="reception-form-grid"><label><span>Ngày sinh</span><input type="date" max={new Intl.DateTimeFormat('en-CA', { timeZone: 'Asia/Ho_Chi_Minh' }).format(new Date())} value={form.dob} onChange={(event) => change('dob', event.target.value)} required /></label><label><span>Giới tính</span><select value={form.gender} onChange={(event) => change('gender', event.target.value as PatientInput['gender'])}><option value="">Chưa cập nhật</option><option value="FEMALE">Nữ</option><option value="MALE">Nam</option><option value="OTHER">Khác</option></select></label></div>
      <div className="reception-form-grid"><label><span>Số điện thoại</span><input value={form.phone} onChange={(event) => change('phone', event.target.value)} inputMode="tel" maxLength={12} /></label><label><span>Số CCCD/CMND</span><input value={form.idNumber} onChange={(event) => change('idNumber', event.target.value)} maxLength={20} /></label></div>
      <div className="reception-form-grid"><label><span>Mã bảo hiểm y tế</span><input value={form.insuranceNo} onChange={(event) => change('insuranceNo', event.target.value)} maxLength={20} /></label><label><span>Địa chỉ</span><input value={form.address} onChange={(event) => change('address', event.target.value)} maxLength={255} /></label></div>
      <div className="team-dialog-actions"><button className="team-edit-button" type="button" onClick={onClose} disabled={saving}>Hủy</button><button className="team-create-button" type="submit" disabled={saving}>{saving ? <Spinner /> : patient ? 'Lưu hồ sơ' : 'Tạo hồ sơ'}</button></div>
    </form>
  </section></div>
}

export default function ReceptionPatientsPage() {
  const { session } = useAuthSession()
  const accessToken = session?.accessToken || ''
  const [keywordDraft, setKeywordDraft] = useState('')
  const [keyword, setKeyword] = useState('')
  const [patients, setPatients] = useState<ReceptionPatient[]>([])
  const [searched, setSearched] = useState(false)
  const [loading, setLoading] = useState(false)
  const [error, setError] = useState('')
  const [notice, setNotice] = useState<{ kind: 'success' | 'error'; text: string } | null>(null)
  const [dialogOpen, setDialogOpen] = useState(false)
  const [selected, setSelected] = useState<ReceptionPatient | null>(null)
  const [refreshKey, setRefreshKey] = useState(0)

  useEffect(() => {
    if (!accessToken || !searched) return
    let current = true
    setLoading(true); setError('')
    receptionService.listPatients(accessToken, keyword).then((response) => { if (current) setPatients(response.data || []) })
      .catch((reason: unknown) => { if (current) setError(getErrorMessage(reason)) })
      .finally(() => { if (current) setLoading(false) })
    return () => { current = false }
  }, [accessToken, keyword, searched, refreshKey])

  function search(event: FormEvent<HTMLFormElement>) { event.preventDefault(); setKeyword(keywordDraft.trim()); setSearched(true) }
  function saved(message: string) { setDialogOpen(false); setSelected(null); setNotice({ kind: 'success', text: message }); setRefreshKey((value) => value + 1) }

  return <ReceptionLayout title="Bệnh nhân" activePage="patients">
    <div className="reception-heading"><div><h1>Hồ sơ bệnh nhân</h1><p>Tìm hồ sơ và cập nhật thông tin hành chính tại quầy.</p></div><button className="reception-primary" type="button" onClick={() => { setSelected(null); setDialogOpen(true) }}>＋ Tạo hồ sơ vãng lai</button></div>
    <ActionToast notice={notice} setNotice={setNotice} />
    <section className="workspace-panel workspace-filter-panel"><form className="reception-toolbar" onSubmit={search}><label className="reception-search"><span>Tìm theo tên, số điện thoại hoặc mã hồ sơ</span><input value={keywordDraft} onChange={(event) => setKeywordDraft(event.target.value)} placeholder="Nhập thông tin bệnh nhân" /></label><button className="reception-primary" type="submit">Tìm hồ sơ</button></form></section>
    <section className="workspace-panel workspace-table-panel"><div className="workspace-panel-heading"><div><h2>Kết quả tìm kiếm</h2><p>{searched ? patients.length + ' hồ sơ' : 'Tìm hồ sơ để bắt đầu'}</p></div></div>
      {loading ? <div className="reception-page-state"><Spinner dark /> Đang tìm hồ sơ...</div> : error ? <div className="reception-page-state"><strong>Không thể tìm hồ sơ</strong><span>{error}</span><button className="reception-secondary" type="button" onClick={() => setRefreshKey((value) => value + 1)}>Thử lại</button></div> : !searched ? <div className="reception-empty"><strong>Tra cứu trước khi tạo hồ sơ</strong><span>Tìm theo tên, số điện thoại hoặc mã hồ sơ để tránh tạo trùng.</span></div> : patients.length === 0 ? <div className="reception-empty"><strong>Không tìm thấy hồ sơ</strong><span>Nếu bệnh nhân chưa có hồ sơ, có thể tạo hồ sơ vãng lai.</span></div> : <div className="workspace-table-scroll"><table className="reception-table"><thead><tr><th scope="col" className="table-row-number">STT</th><th>BỆNH NHÂN</th><th>NGÀY SINH</th><th>GIỚI TÍNH</th><th>ĐIỆN THOẠI</th><th>ĐỊA CHỈ</th><th></th></tr></thead><tbody>{patients.map((patient, rowIndex) => <tr key={patient.id}><td className="table-row-number">{rowIndex + 1}</td><td><div className="reception-person"><span>{patient.fullName.trim().charAt(0).toLocaleUpperCase('vi')}</span><span><strong>{patient.fullName}</strong><small>Hồ sơ #{patient.id} · {patient.accountId ? 'Có tài khoản' : 'Vãng lai'}</small></span></div></td><td>{formatClinicDate(patient.dob)}</td><td>{patient.gender === 'MALE' ? 'Nam' : patient.gender === 'FEMALE' ? 'Nữ' : patient.gender === 'OTHER' ? 'Khác' : '—'}</td><td>{patient.phone || '—'}</td><td>{patient.address || '—'}</td><td><button className="reception-secondary" type="button" onClick={() => { setSelected(patient); setDialogOpen(true) }}>Cập nhật</button></td></tr>)}</tbody></table></div>}
    </section>
    {dialogOpen && <PatientDialog token={accessToken} patient={selected} onClose={() => setDialogOpen(false)} onSaved={saved} />}
  </ReceptionLayout>
}
