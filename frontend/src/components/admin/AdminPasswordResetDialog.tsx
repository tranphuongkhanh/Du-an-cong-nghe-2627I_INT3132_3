import { useState } from 'react'
import type { FormEvent } from 'react'
import NoticeBox from '../ui/NoticeBox'
import Spinner from '../ui/Spinner'
import { adminUserService } from '../../services/adminUserService'
import { getErrorMessage } from '../../utils/apiErrors'

export default function AdminPasswordResetDialog({ accessToken, accountId, accountName, onClose, onSaved }: {
  accessToken: string
  accountId: number
  accountName: string
  onClose: () => void
  onSaved: () => void
}) {
  const [password, setPassword] = useState('')
  const [error, setError] = useState('')
  const [saving, setSaving] = useState(false)

  async function submit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    if (password.length < 6 || password.length > 50) {
      setError('Mật khẩu mới cần từ 6 đến 50 ký tự.')
      return
    }
    setSaving(true)
    setError('')
    try {
      await adminUserService.resetPassword(accessToken, accountId, password)
      onSaved()
    } catch (reason) { setError(getErrorMessage(reason)); setSaving(false) }
  }

  return <div className="team-modal-backdrop" role="presentation" onMouseDown={(event) => { if (event.target === event.currentTarget && !saving) onClose() }}><section className="team-dialog workspace-dialog" role="dialog" aria-modal="true" aria-labelledby="reset-password-title">
    <div className="team-dialog-heading"><div><p className="team-dialog-kicker">{accountName}</p><h2 id="reset-password-title">Đặt lại mật khẩu</h2></div><button className="dialog-close" type="button" onClick={onClose} disabled={saving} aria-label="Đóng">×</button></div>
    <NoticeBox notice={error ? { kind: 'error', text: error } : null} />
    <form className="team-form" onSubmit={submit}><div className="team-field"><label htmlFor="admin-new-password">Mật khẩu mới</label><input id="admin-new-password" type="password" autoComplete="new-password" value={password} onChange={(event) => setPassword(event.target.value)} minLength={6} maxLength={50} required /><small>Đặt mật khẩu tạm thời từ 6 đến 50 ký tự và gửi cho người dùng qua kênh an toàn.</small></div><p className="workspace-config-readonly">Lưu thay đổi sẽ thu hồi toàn bộ phiên đăng nhập đang mở của tài khoản.</p><div className="team-dialog-actions"><button className="team-edit-button" type="button" onClick={onClose} disabled={saving}>Hủy</button><button className="team-create-button" type="submit" disabled={saving}>{saving ? <Spinner /> : 'Lưu mật khẩu mới'}</button></div></form>
  </section></div>
}
