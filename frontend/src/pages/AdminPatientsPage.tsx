import { useConfirmation } from '../context/ConfirmationContext'
import { useEffect, useState } from 'react'
import type { FormEvent } from 'react'
import AdminLayout from '../layouts/AdminLayout'
import NoticeBox from '../components/ui/NoticeBox'
import ActionToast from '../components/ui/ActionToast'
import Spinner from '../components/ui/Spinner'
import { WorkspaceHeading, WorkspaceLoading, WorkspaceStatus } from '../components/admin/AdminWorkspace'
import { useAuthSession } from '../hooks/useAuthSession'
import { adminWorkspaceService } from '../services/adminWorkspaceService'
import type { AdminAccount } from '../services/adminWorkspaceService'
import { formatClinicDate, formatClinicDateTime } from '../utils/dates'
import { getErrorMessage } from '../utils/apiErrors'

type ActionMode = 'role' | 'password'

export default function AdminPatientsPage() {
  const { confirm } = useConfirmation()
  const { session } = useAuthSession()
  const [patients, setPatients] = useState<AdminAccount[]>([])
  const [keywordDraft, setKeywordDraft] = useState('')
  const [statusDraft, setStatusDraft] = useState('')
  const [keyword, setKeyword] = useState('')
  const [status, setStatus] = useState('')
  const [selected, setSelected] = useState<AdminAccount | null>(null)
  const [mode, setMode] = useState<ActionMode>('role')
  const [role, setRole] = useState<'PATIENT' | 'RECEPTIONIST' | 'ADMIN'>('PATIENT')
  const [password, setPassword] = useState('')
  const [saving, setSaving] = useState(false)
  const [updatingId, setUpdatingId] = useState<number | null>(null)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [notice, setNotice] = useState<{ kind: 'success' | 'error'; text: string } | null>(null)
  const [dialogError, setDialogError] = useState('')
  const [refreshKey, setRefreshKey] = useState(0)
  const accessToken = session?.accessToken || ''

  useEffect(() => {
    if (!accessToken) return
    let current = true
    setLoading(true)
    setError('')
    adminWorkspaceService.listPatients(accessToken, keyword, status)
      .then((response) => { if (current) setPatients(response.data || []) })
      .catch((reason: unknown) => { if (current) setError(getErrorMessage(reason)) })
      .finally(() => { if (current) setLoading(false) })
    return () => { current = false }
  }, [accessToken, keyword, status, refreshKey])

  function applyFilters(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    setKeyword(keywordDraft.trim())
    setStatus(statusDraft)
    setNotice(null)
  }

  async function toggleStatus(account: AdminAccount) {
    const nextStatus = account.status === 'ACTIVE' ? 'LOCKED' : 'ACTIVE'
    if (!await confirm({
      title: nextStatus === 'LOCKED' ? 'Khóa tài khoản?' : 'Mở khóa tài khoản?',
      message: nextStatus === 'LOCKED' ? 'Các phiên đăng nhập hiện tại sẽ bị thu hồi.' : undefined,
      action: nextStatus === 'LOCKED' ? 'Khóa tài khoản' : 'Mở khóa',
      danger: nextStatus === 'LOCKED',
    })) return
    setUpdatingId(account.id)
    setNotice(null)
    try {
      await adminWorkspaceService.setAccountStatus(accessToken, account.id, nextStatus)
      setNotice({ kind: 'success', text: nextStatus === 'LOCKED' ? 'Đã khóa tài khoản.' : 'Đã mở khóa tài khoản.' })
      setRefreshKey((value) => value + 1)
    } catch (reason) { setNotice({ kind: 'error', text: getErrorMessage(reason) }) }
    finally { setUpdatingId(null) }
  }

  function openAction(account: AdminAccount, nextMode: ActionMode) {
    setSelected(account)
    setMode(nextMode)
    setRole(account.role === 'DOCTOR' ? 'PATIENT' : account.role)
    setPassword('')
    setDialogError('')
  }

  async function submitAction(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    if (!selected) return
    if (mode === 'password' && (password.length < 6 || password.length > 50)) {
      setDialogError('Mật khẩu mới cần từ 6 đến 50 ký tự.')
      return
    }
    setSaving(true)
    setDialogError('')
    try {
      if (mode === 'role') {
        await adminWorkspaceService.setAccountRole(accessToken, selected.id, role)
        setNotice({ kind: 'success', text: 'Đã cập nhật vai trò tài khoản.' })
      } else {
        await adminWorkspaceService.resetPassword(accessToken, selected.id, password)
        setNotice({ kind: 'success', text: 'Đã đặt lại mật khẩu và thu hồi các phiên đăng nhập.' })
      }
      setSelected(null)
      setRefreshKey((value) => value + 1)
    } catch (reason) { setDialogError(getErrorMessage(reason)) }
    finally { setSaving(false) }
  }

  const activeCount = patients.filter((patient) => patient.status === 'ACTIVE').length
  const pendingCount = patients.filter((patient) => patient.status === 'PENDING_VERIFY').length
  const lockedCount = patients.filter((patient) => patient.status === 'LOCKED').length

  return (
    <AdminLayout title="Bệnh nhân" activePage="patients">
      <WorkspaceHeading title="Tài khoản bệnh nhân" description="Tìm tài khoản và quản lý trạng thái truy cập." />
      <ActionToast notice={notice} setNotice={setNotice} />
      <div className="workspace-metrics"><article><span>Đang hoạt động</span><strong>{activeCount}</strong><small>Trong kết quả hiện tại</small></article><article><span>Chờ xác minh</span><strong>{pendingCount}</strong><small>Trong kết quả hiện tại</small></article><article><span>Đã khóa</span><strong>{lockedCount}</strong><small>Trong kết quả hiện tại</small></article></div>
      <section className="workspace-panel workspace-filter-panel"><form className="workspace-filters" onSubmit={applyFilters}>
        <label className="workspace-search-field"><span>Tìm bệnh nhân</span><input value={keywordDraft} onChange={(event) => setKeywordDraft(event.target.value)} placeholder="Tên, email hoặc số điện thoại" /></label>
        <label><span>Trạng thái</span><select value={statusDraft} onChange={(event) => setStatusDraft(event.target.value)}><option value="">Tất cả trạng thái</option><option value="ACTIVE">Đang hoạt động</option><option value="PENDING_VERIFY">Chờ xác minh</option><option value="LOCKED">Đã khóa</option></select></label>
        <button className="workspace-primary-button" type="submit">Tìm kiếm</button>
      </form></section>
      <section className="workspace-panel workspace-table-panel">
        <div className="workspace-panel-heading"><div><h2>Danh sách tài khoản</h2><p>{patients.length} kết quả</p></div></div>
        <WorkspaceLoading error={error} loading={loading} onRetry={() => setRefreshKey((value) => value + 1)} />
        {!loading && !error && patients.length === 0 && <div className="workspace-empty"><strong>Không tìm thấy tài khoản</strong><span>Thử một từ khóa hoặc trạng thái khác.</span></div>}
        {!loading && !error && patients.length > 0 && <div className="workspace-table-scroll"><table className="workspace-table"><thead><tr><th scope="col" className="table-row-number">STT</th><th>Bệnh nhân</th><th>Liên hệ</th><th>Tạo tài khoản</th><th>Đăng nhập gần nhất</th><th>Trạng thái</th><th>Thao tác</th></tr></thead><tbody>
          {patients.map((patient, rowIndex) => <tr key={patient.id}><td className="table-row-number">{rowIndex + 1}</td><td><div className="workspace-person"><span>{patient.fullName.trim().charAt(0).toLocaleUpperCase('vi')}</span><div><strong>{patient.fullName}</strong><small>Mã tài khoản #{patient.id}</small></div></div></td><td>{patient.email}<small className="workspace-cell-secondary">{patient.phone || 'Chưa có số điện thoại'}</small></td><td>{formatClinicDate(patient.createdAt)}</td><td>{patient.lastLoginAt ? formatClinicDateTime(patient.lastLoginAt) : 'Chưa đăng nhập'}</td><td><WorkspaceStatus value={patient.status} /></td><td><div className="workspace-actions"><button type="button" className="workspace-quiet-button" onClick={() => openAction(patient, 'role')}>Vai trò</button><button type="button" className="workspace-quiet-button" onClick={() => openAction(patient, 'password')}>Đặt lại mật khẩu</button><button type="button" className="workspace-link-button" disabled={updatingId === patient.id || patient.status === 'PENDING_VERIFY'} onClick={() => void toggleStatus(patient)}>{updatingId === patient.id ? 'Đang lưu…' : patient.status === 'LOCKED' ? 'Mở khóa' : 'Khóa'}</button></div></td></tr>)}
        </tbody></table></div>}
      </section>
      {selected && <div className="team-modal-backdrop" role="presentation" onMouseDown={(event) => { if (event.target === event.currentTarget && !saving) setSelected(null) }}><section className="team-dialog workspace-dialog" role="dialog" aria-modal="true" aria-labelledby="patient-action-title">
        <div className="team-dialog-heading"><div><p className="team-dialog-kicker">{selected.fullName}</p><h2 id="patient-action-title">{mode === 'role' ? 'Cập nhật vai trò' : 'Đặt lại mật khẩu'}</h2></div><button className="dialog-close" type="button" onClick={() => setSelected(null)} disabled={saving} aria-label="Đóng">×</button></div>
        <form className="team-form" onSubmit={submitAction}>
          <NoticeBox notice={dialogError ? { kind: 'error', text: dialogError } : null} />
          {mode === 'role' ? <div className="team-field"><label htmlFor="patient-role">Vai trò tài khoản</label><select id="patient-role" value={role} onChange={(event) => setRole(event.target.value as typeof role)}><option value="PATIENT">Bệnh nhân</option><option value="RECEPTIONIST">Lễ tân</option><option value="ADMIN">Quản trị viên</option></select><p className="field-hint">Đổi vai trò sẽ thu hồi phiên đăng nhập hiện tại của tài khoản.</p></div> : <div className="team-field"><label htmlFor="patient-password">Mật khẩu mới</label><input id="patient-password" type="password" autoComplete="new-password" value={password} onChange={(event) => setPassword(event.target.value)} minLength={6} maxLength={50} required /><small>Mật khẩu cần từ 6 đến 50 ký tự. Các phiên đăng nhập sẽ bị thu hồi.</small></div>}
          <div className="team-dialog-actions"><button className="team-edit-button" type="button" onClick={() => setSelected(null)} disabled={saving}>Hủy</button><button className="team-create-button" type="submit" disabled={saving}>{saving ? <Spinner /> : mode === 'role' ? 'Lưu vai trò' : 'Đặt lại mật khẩu'}</button></div>
        </form>
      </section></div>}
    </AdminLayout>
  )
}
