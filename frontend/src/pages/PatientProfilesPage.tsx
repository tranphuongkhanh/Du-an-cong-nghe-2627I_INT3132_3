import { useConfirmation } from '../context/ConfirmationContext'
import { useEffect, useState } from 'react'
import type { FormEvent } from 'react'
import NoticeBox from '../components/ui/NoticeBox'
import ActionToast from '../components/ui/ActionToast'
import { PatientHeading } from '../components/patient/PatientUi'
import PatientLayout from '../layouts/PatientLayout'
import { useAuthSession } from '../hooks/useAuthSession'
import { patientService } from '../services/patientService'
import type { PatientProfile, ProfileInput } from '../services/patientService'
import { getErrorMessage } from '../utils/apiErrors'

const emptyProfile: ProfileInput = { relationship: 'CHILD', fullName: '', dob: '', gender: null, phone: '', address: '', idNumber: '', insuranceNo: '', bloodType: '', allergies: '', medicalHistory: '' }
const relationLabels: Record<string, string> = { SELF: 'Bản thân', CHILD: 'Con', PARENT: 'Cha/mẹ', SPOUSE: 'Vợ/chồng', OTHER: 'Người thân khác' }

export default function PatientProfilesPage() {
  const { confirm } = useConfirmation()
  const { session } = useAuthSession()
  const token = session?.accessToken || ''
  const [profiles, setProfiles] = useState<PatientProfile[]>([])
  const [selected, setSelected] = useState<PatientProfile | null>(null)
  const [form, setForm] = useState<ProfileInput>(emptyProfile)
  const [open, setOpen] = useState(false)
  const [loading, setLoading] = useState(true)
  const [saving, setSaving] = useState(false)
  const [error, setError] = useState('')
  const [dialogError, setDialogError] = useState('')
  const [notice, setNotice] = useState<{ kind: 'success' | 'error'; text: string } | null>(null)
  const [refresh, setRefresh] = useState(0)

  useEffect(() => {
    if (!token) return
    let active = true
    setLoading(true); setError('')
    patientService.profiles(token).then((result) => { if (active) setProfiles(result.data || []) })
      .catch((reason: unknown) => { if (active) setError(getErrorMessage(reason)) })
      .finally(() => { if (active) setLoading(false) })
    return () => { active = false }
  }, [token, refresh])

  function openCreate() { setSelected(null); setForm({ ...emptyProfile }); setDialogError(''); setOpen(true) }
  function openEdit(profile: PatientProfile) {
    setSelected(profile)
    setForm({ relationship: profile.relationship, fullName: profile.fullName || '', dob: profile.dob || '', gender: profile.gender || '', phone: profile.phone || '', address: profile.address || '', idNumber: profile.idNumber || '', insuranceNo: profile.insuranceNo || '', bloodType: profile.bloodType || '', allergies: profile.allergies || '', medicalHistory: profile.medicalHistory || '' })
    setDialogError(''); setOpen(true)
  }
  async function submit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault(); setSaving(true); setDialogError('')
    try {
      const input = { ...form, gender: form.gender || null }
      if (selected) await patientService.updateProfile(token, selected.id, input)
      else await patientService.createProfile(token, input)
      setNotice({ kind: 'success', text: selected ? 'Đã cập nhật hồ sơ.' : 'Đã thêm hồ sơ người thân.' })
      setOpen(false); setRefresh((value) => value + 1)
    } catch (reason) { setDialogError(getErrorMessage(reason)) }
    finally { setSaving(false) }
  }
  async function remove(profile: PatientProfile) {
    if (profile.relationship === 'SELF') return
    if (!await confirm({
      title: `Xóa hồ sơ của ${profile.fullName}?`,
      message: 'Hồ sơ đã có lịch khám hoặc bệnh án không thể xóa.',
      action: 'Xóa hồ sơ',
      danger: true,
    })) return
    try { await patientService.deleteProfile(token, profile.id); setNotice({ kind: 'success', text: 'Đã xóa hồ sơ người thân.' }); setRefresh((value) => value + 1) }
    catch (reason) { setNotice({ kind: 'error', text: getErrorMessage(reason) }) }
  }
  function setField<K extends keyof ProfileInput>(key: K, value: ProfileInput[K]) { setForm((current) => ({ ...current, [key]: value })) }

  return <PatientLayout title="Hồ sơ người thân" activePage="profiles">
    <PatientHeading title="Hồ sơ bệnh nhân" description="Quản lý thông tin của bạn và người thân để đặt lịch khám nhanh hơn." action={<button className="patient-primary" type="button" onClick={openCreate}>＋ Thêm hồ sơ</button>} />
    <ActionToast notice={notice} setNotice={setNotice} /><NoticeBox notice={error ? { kind: 'error', text: error } : null} />
    <div className="patient-profile-grid">{loading ? <div className="patient-card">Đang tải hồ sơ…</div> : profiles.map((profile) => <article className="patient-card patient-profile-detail" key={profile.id}>
      <div className="patient-profile-card"><div className="patient-profile-identity"><span className="patient-profile-avatar">{profile.fullName.charAt(0).toLocaleUpperCase('vi')}</span><div><strong>{profile.fullName}</strong><small>{relationLabels[profile.relationship] || profile.relationship}{profile.dob ? ` · ${new Date(profile.dob).toLocaleDateString('vi-VN')}` : ''}</small></div></div><span className="patient-badge">{relationLabels[profile.relationship] || profile.relationship}</span></div>
      <dl className="patient-profile-facts"><div><dt>Điện thoại</dt><dd>{profile.phone || 'Chưa cập nhật'}</dd></div><div><dt>Nhóm máu</dt><dd>{profile.bloodType || 'Chưa rõ'}</dd></div><div><dt>Bảo hiểm y tế</dt><dd>{profile.insuranceNo || 'Chưa cập nhật'}</dd></div><div><dt>Địa chỉ</dt><dd>{profile.address || 'Chưa cập nhật'}</dd></div></dl>
      {(profile.allergies || profile.medicalHistory) && <div className="patient-profile-health">{profile.allergies && <p><strong>Dị ứng:</strong> {profile.allergies}</p>}{profile.medicalHistory && <p><strong>Tiền sử:</strong> {profile.medicalHistory}</p>}</div>}
      <div className="patient-actions"><button className="patient-soft-button" type="button" onClick={() => openEdit(profile)}>Chỉnh sửa</button>{profile.relationship !== 'SELF' && <button className="patient-soft-button patient-danger" type="button" onClick={() => remove(profile)}>Xóa hồ sơ</button>}</div>
    </article>)}{!loading && profiles.length === 0 && <div className="patient-card patient-empty"><strong>Chưa có hồ sơ bệnh nhân</strong><span>Thêm hồ sơ để bắt đầu đặt lịch khám.</span></div>}</div>
    <p className="patient-info-callout">Thông tin dị ứng và tiền sử bệnh giúp nhân viên y tế chuẩn bị tốt hơn cho buổi khám. Hồ sơ bản thân không thể xóa; hồ sơ người thân đã phát sinh lịch khám hoặc bệnh án cũng không thể xóa.</p>
    {open && <div className="patient-modal-backdrop" role="presentation" onMouseDown={(event) => { if (event.target === event.currentTarget) setOpen(false) }}><section className="patient-modal patient-profile-modal" role="dialog" aria-modal="true" aria-labelledby="profile-title"><div className="patient-modal-head"><div><h2 id="profile-title">{selected ? 'Cập nhật hồ sơ' : 'Thêm hồ sơ người thân'}</h2><p>Nhập thông tin chính xác để đặt lịch và tra cứu kết quả khám.</p></div><button className="patient-modal-close" type="button" onClick={() => setOpen(false)} aria-label="Đóng">×</button></div><NoticeBox notice={dialogError ? { kind: 'error', text: dialogError } : null} />
      <form className="patient-form" onSubmit={submit}><div className="patient-form-grid">
        {!selected && <label>Mối quan hệ<select required value={form.relationship} onChange={(event) => setField('relationship', event.target.value)}><option value="CHILD">Con</option><option value="PARENT">Cha/mẹ</option><option value="SPOUSE">Vợ/chồng</option><option value="OTHER">Người thân khác</option></select></label>}
        <label>Họ và tên<input required maxLength={150} value={form.fullName} onChange={(event) => setField('fullName', event.target.value)} /></label>
        <label>Ngày sinh<input required type="date" max={new Date().toISOString().slice(0, 10)} value={form.dob} onChange={(event) => setField('dob', event.target.value)} /></label>
        <label>Giới tính<select value={form.gender || ''} onChange={(event) => setField('gender', event.target.value || null)}><option value="">Chưa chọn</option><option value="FEMALE">Nữ</option><option value="MALE">Nam</option><option value="OTHER">Khác</option></select></label>
        <label>Số điện thoại<input type="tel" value={form.phone} onChange={(event) => setField('phone', event.target.value)} placeholder="09xxxxxxxx" /></label>
        <label>Nhóm máu<input maxLength={5} value={form.bloodType} onChange={(event) => setField('bloodType', event.target.value)} placeholder="Ví dụ: O+" /></label>
        <label>Số CCCD/CMND<input maxLength={20} value={form.idNumber} onChange={(event) => setField('idNumber', event.target.value)} /></label>
        <label>Mã bảo hiểm y tế<input maxLength={20} value={form.insuranceNo} onChange={(event) => setField('insuranceNo', event.target.value)} /></label>
      </div><label>Địa chỉ<input maxLength={255} value={form.address} onChange={(event) => setField('address', event.target.value)} /></label><label>Dị ứng<textarea rows={2} value={form.allergies} onChange={(event) => setField('allergies', event.target.value)} placeholder="Thuốc hoặc thực phẩm gây dị ứng" /></label><label>Tiền sử bệnh<textarea rows={2} value={form.medicalHistory} onChange={(event) => setField('medicalHistory', event.target.value)} placeholder="Bệnh nền, phẫu thuật hoặc thông tin cần lưu ý" /></label>
      <div className="patient-modal-actions"><button type="button" className="patient-soft-button" onClick={() => setOpen(false)}>Đóng</button><button className="patient-primary" disabled={saving}>{saving ? 'Đang lưu…' : 'Lưu hồ sơ'}</button></div></form></section></div>}
  </PatientLayout>
}
