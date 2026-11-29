import { useState } from 'react'
import type { FormEvent } from 'react'
import NoticeBox from '../ui/NoticeBox'
import Spinner from '../ui/Spinner'
import { adminUserService } from '../../services/adminUserService'
import { doctorService } from '../../services/doctorService'
import type { Doctor } from '../../services/doctorService'
import type { Specialty } from '../../services/specialtyService'
import { getErrorMessage, getFieldErrors } from '../../utils/apiErrors'

export default function TeamMemberDialog({
  accessToken, specialties, doctor, mode, onClose, onSaved,
}: {
  accessToken: string
  specialties: Specialty[]
  doctor: Doctor | null
  mode: 'doctor' | 'staff'
  onClose: () => void
  onSaved: (message: string) => void
}) {
  const role = mode === 'doctor' ? 'DOCTOR' : 'RECEPTIONIST'
  const [fullName, setFullName] = useState(doctor?.fullName || '')
  const [email, setEmail] = useState(doctor?.email || '')
  const [phone, setPhone] = useState(doctor?.phone || '')
  const [password, setPassword] = useState('')
  const [specialtyId, setSpecialtyId] = useState(doctor?.specialtyId ? String(doctor.specialtyId) : '')
  const [experienceYears, setExperienceYears] = useState(doctor?.experienceYears == null ? '' : String(doctor.experienceYears))
  const [bio, setBio] = useState(doctor?.bio || '')
  const [active, setActive] = useState(doctor?.active ?? true)
  const [errors, setErrors] = useState<Record<string, string>>({})
  const [notice, setNotice] = useState<{ kind: 'success' | 'error'; text: string } | null>(null)
  const [saving, setSaving] = useState(false)

  async function submit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    const nextErrors: Record<string, string> = {}
    if (!fullName.trim()) nextErrors.fullName = 'Nhập họ và tên.'
    if (!doctor && !/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(email.trim())) nextErrors.email = 'Nhập email hợp lệ.'
    if (!/^0\d{8,11}$/.test(phone.trim())) nextErrors.phone = 'Số điện thoại cần bắt đầu bằng 0 và gồm 9 đến 12 chữ số.'
    if (!doctor && (password.length < 6 || password.length > 50)) nextErrors.password = 'Mật khẩu khởi tạo cần từ 6 đến 50 ký tự.'
    if (role === 'DOCTOR' && !specialtyId) nextErrors.specialtyId = 'Chọn chuyên khoa cho bác sĩ.'
    if (experienceYears && (!Number.isInteger(Number(experienceYears)) || Number(experienceYears) < 0)) nextErrors.experienceYears = 'Số năm kinh nghiệm phải là số nguyên không âm.'
    setErrors(nextErrors)
    setNotice(null)
    if (Object.keys(nextErrors).length) return

    setSaving(true)
    try {
      if (doctor) {
        await doctorService.update(accessToken, doctor.id, {
          fullName: fullName.trim(),
          phone: phone.trim(),
          specialtyId: Number(specialtyId),
          experienceYears: experienceYears ? Number(experienceYears) : null,
          bio: bio.trim(),
          active,
        })
        onSaved('Đã cập nhật hồ sơ bác sĩ.')
      } else if (role === 'DOCTOR') {
        await doctorService.create(accessToken, {
          fullName: fullName.trim(),
          email: email.trim(),
          phone: phone.trim(),
          password,
          specialtyId: Number(specialtyId),
          experienceYears: experienceYears ? Number(experienceYears) : null,
          bio: bio.trim(),
          active,
        })
        onSaved('Đã thêm bác sĩ mới.')
      } else {
        await adminUserService.createStaff(accessToken, {
          fullName: fullName.trim(),
          email: email.trim(),
          phone: phone.trim(),
          password,
          role: 'RECEPTIONIST',
          status: 'ACTIVE',
        })
        onSaved('Đã thêm nhân viên lễ tân.')
      }
    } catch (error) {
      setNotice({ kind: 'error', text: getErrorMessage(error) })
      setErrors((current) => ({ ...current, ...getFieldErrors(error) }))
      setSaving(false)
    }
  }

  const isDoctor = mode === 'doctor'
  const title = doctor ? 'Cập nhật bác sĩ' : isDoctor ? 'Thêm bác sĩ' : 'Thêm nhân viên'

  return (
    <div className="team-modal-backdrop" role="presentation" onMouseDown={(event) => { if (event.target === event.currentTarget && !saving) onClose() }}>
      <section className="team-dialog" role="dialog" aria-modal="true" aria-labelledby="team-dialog-title">
        <div className="team-dialog-heading">
          <div>{mode === 'staff' && <p className="team-dialog-kicker">HỒ SƠ NHÂN SỰ</p>}<h2 id="team-dialog-title">{title}</h2></div>
          <button className="dialog-close" type="button" onClick={onClose} disabled={saving} aria-label="Đóng">×</button>
        </div>
        <NoticeBox notice={notice} />
        <form className="team-form" onSubmit={submit} noValidate>
          <div className="team-field-grid">
            <div className={`team-field${errors.fullName ? ' team-field-invalid' : ''}`}>
              <label htmlFor="team-full-name">Họ và tên <span aria-hidden="true">*</span></label>
              <input id="team-full-name" value={fullName} onChange={(event) => setFullName(event.target.value)} maxLength={150} autoFocus aria-invalid={Boolean(errors.fullName)} />
              {errors.fullName && <span className="field-error">{errors.fullName}</span>}
            </div>
            <div className={`team-field${errors.phone ? ' team-field-invalid' : ''}`}>
              <label htmlFor="team-phone">Số điện thoại <span aria-hidden="true">*</span></label>
              <input id="team-phone" type="tel" value={phone} onChange={(event) => setPhone(event.target.value)} aria-invalid={Boolean(errors.phone)} />
              {errors.phone && <span className="field-error">{errors.phone}</span>}
            </div>
          </div>

          {!doctor && <div className="team-field-grid">
            <div className={`team-field${errors.email ? ' team-field-invalid' : ''}`}>
              <label htmlFor="team-email">Email đăng nhập <span aria-hidden="true">*</span></label>
              <input id="team-email" type="email" value={email} onChange={(event) => setEmail(event.target.value)} autoComplete="off" aria-invalid={Boolean(errors.email)} />
              {errors.email && <span className="field-error">{errors.email}</span>}
            </div>
            <div className={`team-field${errors.password ? ' team-field-invalid' : ''}`}>
              <label htmlFor="team-password">Mật khẩu tạm thời <span aria-hidden="true">*</span></label>
              <input id="team-password" type="password" value={password} onChange={(event) => setPassword(event.target.value)} autoComplete="new-password" aria-invalid={Boolean(errors.password)} />
              {errors.password && <span className="field-error">{errors.password}</span>}
            </div>
          </div>}

          {isDoctor && <>
            {doctor && <div className="team-field"><label htmlFor="team-doctor-email-readonly">Email</label><input id="team-doctor-email-readonly" value={email} disabled /></div>}
            <div className="team-field-grid">
              <div className={`team-field${errors.specialtyId ? ' team-field-invalid' : ''}`}>
                <label htmlFor="team-specialty">Chuyên khoa <span aria-hidden="true">*</span></label>
                <select id="team-specialty" value={specialtyId} onChange={(event) => setSpecialtyId(event.target.value)} aria-invalid={Boolean(errors.specialtyId)}>
                  <option value="">Chọn chuyên khoa</option>
                  {specialties.filter((specialty) => specialty.active || specialty.id === doctor?.specialtyId).map((specialty) => <option key={specialty.id} value={specialty.id}>{specialty.name}</option>)}
                </select>
                {errors.specialtyId && <span className="field-error">{errors.specialtyId}</span>}
              </div>
              <div className={`team-field${errors.experienceYears ? ' team-field-invalid' : ''}`}>
                <label htmlFor="team-experience">Số năm kinh nghiệm</label>
                <input id="team-experience" type="number" min="0" max="100" value={experienceYears} onChange={(event) => setExperienceYears(event.target.value)} aria-invalid={Boolean(errors.experienceYears)} />
                {errors.experienceYears && <span className="field-error">{errors.experienceYears}</span>}
              </div>
            </div>
            <div className="team-field">
              <label htmlFor="team-bio">Giới thiệu chuyên môn</label>
              <textarea id="team-bio" rows={3} value={bio} onChange={(event) => setBio(event.target.value)} />
            </div>
            <label className="team-active-toggle"><input type="checkbox" checked={active} onChange={(event) => setActive(event.target.checked)} /><span>Hồ sơ bác sĩ đang hoạt động</span></label>
          </>}
          <div className="team-dialog-actions">
            <button className="specialty-cancel-button" type="button" onClick={onClose} disabled={saving}>Hủy</button>
            <button className="specialty-save-button" type="submit" disabled={saving || (isDoctor && specialties.length === 0)}>
              {saving ? <><Spinner /> Đang lưu...</> : doctor ? 'Lưu hồ sơ' : isDoctor ? 'Tạo tài khoản bác sĩ' : 'Tạo tài khoản nhân viên'}
            </button>
          </div>
        </form>
      </section>
    </div>
  )
}
