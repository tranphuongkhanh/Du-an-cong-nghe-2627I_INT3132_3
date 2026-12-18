import { useEffect, useState } from 'react'
import type { FormEvent } from 'react'
import NoticeBox from '../components/ui/NoticeBox'
import ActionToast from '../components/ui/ActionToast'
import { PatientHeading } from '../components/patient/PatientUi'
import PatientLayout from '../layouts/PatientLayout'
import { useAuthSession } from '../hooks/useAuthSession'
import { patientService } from '../services/patientService'
import { getErrorMessage } from '../utils/apiErrors'

interface AccountFields { fullName: string; email: string; phone: string }

export default function PatientAccountPage() {
  const { session } = useAuthSession()
  const token = session?.accessToken || ''
  const [account, setAccount] = useState<AccountFields>({ fullName: session?.user.fullName || '', email: session?.user.email || '', phone: session?.user.phone || '' })
  const [saving, setSaving] = useState(false)
  const [passwordSaving, setPasswordSaving] = useState(false)
  const [oldPassword, setOldPassword] = useState('')
  const [newPassword, setNewPassword] = useState('')
  const [confirmPassword, setConfirmPassword] = useState('')
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [notice, setNotice] = useState<{ kind: 'success' | 'error'; text: string } | null>(null)

  useEffect(() => {
    if (!token) return
    let active = true
    patientService.account(token).then((result) => {
      if (!active || !result.data) return
      const value = result.data as Record<string, unknown>
      setAccount({ fullName: String(value.fullName || ''), email: String(value.email || ''), phone: String(value.phone || '') })
    }).catch((reason: unknown) => { if (active) setError(getErrorMessage(reason)) })
      .finally(() => { if (active) setLoading(false) })
    return () => { active = false }
  }, [token])

  async function saveAccount(event: FormEvent<HTMLFormElement>) {
    event.preventDefault(); setSaving(true); setNotice(null)
    try {
      const result = await patientService.updateAccount(token, account)
      if (result.data) {
        const value = result.data as Record<string, unknown>
        setAccount({ fullName: String(value.fullName || ''), email: String(value.email || ''), phone: String(value.phone || '') })
      }
      setNotice({ kind: 'success', text: 'Đã lưu thông tin tài khoản.' })
    } catch (reason) { setNotice({ kind: 'error', text: getErrorMessage(reason) }) }
    finally { setSaving(false) }
  }

  async function savePassword(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    if (newPassword !== confirmPassword) { setNotice({ kind: 'error', text: 'Mật khẩu xác nhận chưa khớp.' }); return }
    setPasswordSaving(true); setNotice(null)
    try {
      await patientService.changePassword(token, { oldPassword, newPassword })
      setOldPassword(''); setNewPassword(''); setConfirmPassword('')
      setNotice({ kind: 'success', text: 'Đã đổi mật khẩu. Hãy dùng mật khẩu mới ở lần đăng nhập tiếp theo.' })
    } catch (reason) { setNotice({ kind: 'error', text: getErrorMessage(reason) }) }
    finally { setPasswordSaving(false) }
  }

  return <PatientLayout title="Tài khoản" activePage="account">
    <PatientHeading title="Tài khoản của tôi" description="Cập nhật thông tin liên hệ và bảo vệ tài khoản bằng mật khẩu mới." />
    <ActionToast notice={notice} setNotice={setNotice} /><NoticeBox notice={error ? { kind: 'error', text: error } : null} />
    <div className="patient-grid patient-account-grid">
      <section className="patient-card"><div className="patient-panel-head" style={{ padding: 0, marginBottom: 16 }}><div><h2>Thông tin cá nhân</h2><p>Email mới có thể cần xác thực lại.</p></div></div>
        {loading ? <div className="patient-empty">Đang tải tài khoản…</div> : <form className="patient-form" onSubmit={saveAccount}><label>Họ và tên<input required maxLength={150} value={account.fullName} onChange={(event) => setAccount((value) => ({ ...value, fullName: event.target.value }))} /></label><label>Email<input type="email" required value={account.email} onChange={(event) => setAccount((value) => ({ ...value, email: event.target.value }))} /></label><label>Số điện thoại<input type="tel" value={account.phone} onChange={(event) => setAccount((value) => ({ ...value, phone: event.target.value }))} placeholder="09xxxxxxxx" /></label><button className="patient-primary" disabled={saving}>{saving ? 'Đang lưu…' : 'Lưu thay đổi'}</button></form>}
      </section>
      <section className="patient-card"><div className="patient-panel-head" style={{ padding: 0, marginBottom: 16 }}><div><h2>Đổi mật khẩu</h2><p>Mật khẩu mới cần có ít nhất 6 ký tự.</p></div></div>
        <form className="patient-form" onSubmit={savePassword}><label>Mật khẩu hiện tại<input required type="password" autoComplete="current-password" value={oldPassword} onChange={(event) => setOldPassword(event.target.value)} /></label><label>Mật khẩu mới<input required minLength={6} type="password" autoComplete="new-password" value={newPassword} onChange={(event) => setNewPassword(event.target.value)} /></label><label>Nhập lại mật khẩu mới<input required minLength={6} type="password" autoComplete="new-password" value={confirmPassword} onChange={(event) => setConfirmPassword(event.target.value)} /></label><button className="patient-primary" disabled={passwordSaving}>{passwordSaving ? 'Đang cập nhật…' : 'Đổi mật khẩu'}</button></form>
      </section>
    </div>
    <p className="patient-info-callout">Không chia sẻ mật khẩu hoặc mã xác thực với người khác. Nếu cần hỗ trợ lịch khám, vui lòng liên hệ quầy lễ tân của phòng khám.</p>
  </PatientLayout>
}
