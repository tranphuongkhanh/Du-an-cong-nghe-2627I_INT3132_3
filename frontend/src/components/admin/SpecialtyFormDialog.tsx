import { useState } from 'react'
import type { FormEvent } from 'react'
import NoticeBox from '../ui/NoticeBox'
import Spinner from '../ui/Spinner'
import { specialtyService } from '../../services/specialtyService'
import type { Specialty, SpecialtyInput } from '../../services/specialtyService'
import { getErrorMessage, getFieldErrors } from '../../utils/apiErrors'

export default function SpecialtyFormDialog({
  accessToken, specialty, onClose, onSaved,
}: {
  accessToken: string
  specialty: Specialty | null
  onClose: () => void
  onSaved: (message: string) => void
}) {
  const [name, setName] = useState(specialty?.name || '')
  const [description, setDescription] = useState(specialty?.description || '')
  const [active, setActive] = useState(specialty?.active ?? true)
  const [errors, setErrors] = useState<Record<string, string>>({})
  const [notice, setNotice] = useState<{ kind: 'success' | 'error'; text: string } | null>(null)
  const [saving, setSaving] = useState(false)

  async function submit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    const nextErrors: Record<string, string> = {}
    if (!name.trim()) nextErrors.name = 'Nhập tên chuyên khoa.'
    else if (name.trim().length > 100) nextErrors.name = 'Tên chuyên khoa tối đa 100 ký tự.'
    setErrors(nextErrors)
    setNotice(null)
    if (Object.keys(nextErrors).length) return

    const input: SpecialtyInput = { name: name.trim(), description: description.trim(), active }
    setSaving(true)
    try {
      if (specialty) {
        await specialtyService.update(accessToken, specialty.id, input)
        onSaved('Đã cập nhật chuyên khoa.')
      } else {
        await specialtyService.create(accessToken, input)
        onSaved('Đã thêm chuyên khoa mới.')
      }
    } catch (error) {
      setNotice({ kind: 'error', text: getErrorMessage(error) })
      setErrors((current) => ({ ...current, ...getFieldErrors(error) }))
      setSaving(false)
    }
  }

  return (
    <div className="specialty-modal-backdrop" role="presentation" onMouseDown={(event) => { if (event.target === event.currentTarget && !saving) onClose() }}>
      <section className="specialty-dialog" role="dialog" aria-modal="true" aria-labelledby="specialty-dialog-title">
        <div className="specialty-dialog-heading">
          <div><p className="dialog-kicker">DANH MỤC KHÁM</p><h2 id="specialty-dialog-title">{specialty ? 'Sửa chuyên khoa' : 'Thêm chuyên khoa'}</h2></div>
          <button className="dialog-close" type="button" onClick={onClose} disabled={saving} aria-label="Đóng">×</button>
        </div>
        <NoticeBox notice={notice} />
        <form className="specialty-form" onSubmit={submit} noValidate>
          <div className={`specialty-field${errors.name ? ' specialty-field-invalid' : ''}`}>
            <label htmlFor="specialty-name">Tên chuyên khoa <span aria-hidden="true">*</span></label>
            <input id="specialty-name" value={name} onChange={(event) => setName(event.target.value)} maxLength={100} autoFocus aria-invalid={Boolean(errors.name)} aria-describedby={errors.name ? 'specialty-name-error' : undefined} />
            {errors.name && <span className="field-error" id="specialty-name-error">{errors.name}</span>}
          </div>
          <div className="specialty-field">
            <label htmlFor="specialty-description">Mô tả</label>
            <textarea id="specialty-description" value={description} onChange={(event) => setDescription(event.target.value)} rows={4} />
          </div>
          <label className="specialty-active-toggle">
            <input type="checkbox" checked={active} onChange={(event) => setActive(event.target.checked)} />
            <span><strong>Đang hoạt động</strong><small>Chuyên khoa hoạt động được hiển thị khi bệnh nhân tra cứu.</small></span>
          </label>
          <div className="specialty-dialog-actions">
            <button className="specialty-cancel-button" type="button" onClick={onClose} disabled={saving}>Hủy</button>
            <button className="specialty-save-button" type="submit" disabled={saving}>
              {saving ? <><Spinner /> Đang lưu...</> : specialty ? 'Lưu thay đổi' : 'Tạo chuyên khoa'}
            </button>
          </div>
        </form>
      </section>
    </div>
  )
}
