import { useEffect, useState } from 'react'
import type { FormEvent } from 'react'
import AdminLayout from '../layouts/AdminLayout'
import TeamMemberDialog from '../components/admin/TeamMemberDialog'
import AdminPasswordResetDialog from '../components/admin/AdminPasswordResetDialog'
import NoticeBox from '../components/ui/NoticeBox'
import ActionToast from '../components/ui/ActionToast'
import Spinner from '../components/ui/Spinner'
import { useAuthSession } from '../hooks/useAuthSession'
import { adminUserService } from '../services/adminUserService'
import type { AdminAccount } from '../services/adminUserService'
import { formatClinicDate } from '../utils/dates'
import { getErrorMessage } from '../utils/apiErrors'
import '../styles/team.css'

export default function AdminStaffPage() {
  const { session } = useAuthSession()
  const accessToken = session?.accessToken || ''
  const [staff, setStaff] = useState<AdminAccount[]>([])
  const [keywordDraft, setKeywordDraft] = useState('')
  const [keyword, setKeyword] = useState('')
  const [statusDraft, setStatusDraft] = useState('')
  const [statusFilter, setStatusFilter] = useState('')
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [notice, setNotice] = useState<{ kind: 'success' | 'error'; text: string } | null>(null)
  const [dialogOpen, setDialogOpen] = useState(false)
  const [resetAccount, setResetAccount] = useState<AdminAccount | null>(null)
  const [updatingId, setUpdatingId] = useState<number | null>(null)
  const [refreshKey, setRefreshKey] = useState(0)

  useEffect(() => {
    if (!session) return
    let active = true
    setLoading(true)
    setError('')
    adminUserService.listReceptionists(accessToken, keyword, statusFilter)
      .then((response) => { if (active) setStaff(response.data || []) })
      .catch((requestError: unknown) => { if (active) setError(getErrorMessage(requestError)) })
      .finally(() => { if (active) setLoading(false) })
    return () => { active = false }
  }, [session?.accessToken, keyword, statusFilter, refreshKey])

  if (!session) return null

  function search(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    setKeyword(keywordDraft.trim())
    setStatusFilter(statusDraft)
    setNotice(null)
  }

  function handleSaved(message: string) {
    setDialogOpen(false)
    setNotice({ kind: 'success', text: message })
    setRefreshKey((key) => key + 1)
  }

  async function toggleStatus(account: AdminAccount) {
    setUpdatingId(account.id)
    setNotice(null)
    const nextStatus = account.status === 'ACTIVE' ? 'LOCKED' : 'ACTIVE'
    try {
      await adminUserService.setStatus(accessToken, account.id, nextStatus)
      setNotice({ kind: 'success', text: nextStatus === 'ACTIVE' ? 'Đã kích hoạt tài khoản nhân viên.' : 'Đã khóa tài khoản nhân viên.' })
      setRefreshKey((key) => key + 1)
    } catch (requestError) {
      setNotice({ kind: 'error', text: getErrorMessage(requestError) })
    } finally {
      setUpdatingId(null)
    }
  }

  const activeCount = staff.filter((account) => account.status === 'ACTIVE').length
  const lockedCount = staff.filter((account) => account.status === 'LOCKED').length

  return (
    <AdminLayout title="Nhân viên" activePage="staff">
      <div className="team-heading">
        <div><h1>Nhân viên</h1><p>Quản lý tài khoản lễ tân và quyền truy cập hệ thống.</p></div>
        <button className="team-create-button" type="button" onClick={() => setDialogOpen(true)}><span aria-hidden="true">＋</span> Thêm nhân viên</button>
      </div>

      <ActionToast notice={notice} setNotice={setNotice} />
      {error && <NoticeBox notice={{ kind: 'error', text: error }} />}

      <div className="team-metrics">
        <article className="team-metric"><span className="team-metric-icon team-metric-staff"><StaffIcon kind="people" /></span><span className="team-metric-label">Tổng nhân viên</span><strong>{loading ? '—' : staff.length}</strong><small>Theo điều kiện lọc hiện tại</small></article>
        <article className="team-metric"><span className="team-metric-icon"><StaffIcon kind="active" /></span><span className="team-metric-label">Đang hoạt động</span><strong>{loading ? '—' : activeCount}</strong><small>Có thể đăng nhập hệ thống</small></article>
        <article className="team-metric"><span className="team-metric-icon team-metric-rating"><StaffIcon kind="locked" /></span><span className="team-metric-label">Đã khóa</span><strong>{loading ? '—' : lockedCount}</strong><small>Tài khoản hiện không thể đăng nhập</small></article>
      </div>

      <section className="team-list-panel">
        <div className="team-list-header">
          <div><h2>Danh sách nhân viên</h2><p>{loading ? 'Đang tải dữ liệu...' : `${staff.length} nhân viên`}</p></div>
          <form className="team-filters" onSubmit={search}>
            <label className="team-search-box">
              <svg aria-hidden="true" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="1.7"><circle cx="10.8" cy="10.8" r="6.8" /><path d="M16 16l5 5" /></svg>
              <input aria-label="Tìm nhân viên theo tên, email hoặc số điện thoại" value={keywordDraft} onChange={(event) => setKeywordDraft(event.target.value)} />
            </label>
            <select aria-label="Lọc theo trạng thái" value={statusDraft} onChange={(event) => {
              const value = event.target.value
              setStatusDraft(value)
              setStatusFilter(value)
              setKeyword(keywordDraft.trim())
            }}>
              <option value="">Tất cả trạng thái</option>
              <option value="ACTIVE">Đang hoạt động</option>
              <option value="LOCKED">Đã khóa</option>
            </select>
            <button className="team-filter-button" type="submit">Lọc</button>
          </form>
        </div>

        {loading && staff.length === 0 ? (
          <div className="team-state"><Spinner dark /> Đang tải danh sách nhân viên...</div>
        ) : staff.length ? (
          <div className="team-table-scroll">
            <table className="team-table">
              <thead><tr><th scope="col" className="table-row-number">STT</th><th>NHÂN VIÊN</th><th>VAI TRÒ</th><th>LIÊN HỆ</th><th>TRẠNG THÁI</th><th>NGÀY TẠO</th><th>THAO TÁC</th></tr></thead>
              <tbody>
                {staff.map((account, rowIndex) => {
                  const active = account.status === 'ACTIVE'
                  return (
                    <tr key={account.id}>
                      <td className="table-row-number">{rowIndex + 1}</td><td><div className="team-person"><span className="team-avatar team-avatar-staff">{account.fullName.trim().charAt(0).toLocaleUpperCase('vi')}</span><span><strong>{account.fullName}</strong><small>{account.email}</small></span></div></td>
                      <td><span className="team-role">Lễ tân</span><small className="team-secondary">Tiếp đón & hỗ trợ bệnh nhân</small></td>
                      <td>{account.phone || '—'}</td>
                      <td><span className={`team-status ${active ? 'is-active' : 'is-inactive'}`}><i />{active ? 'Đang hoạt động' : account.status === 'PENDING_VERIFY' ? 'Chờ xác thực' : 'Đã khóa'}</span></td>
                      <td>{account.createdAt ? formatClinicDate(account.createdAt) : '—'}</td>
                      <td><div className="team-row-actions"><button className="team-edit-button" type="button" onClick={() => setResetAccount(account)}>Đặt lại mật khẩu</button><button className={`team-toggle-button${active ? ' is-disable-action' : ''}`} type="button" onClick={() => toggleStatus(account)} disabled={updatingId === account.id}>
                        {updatingId === account.id ? <Spinner dark /> : active ? 'Khóa' : 'Kích hoạt'}
                      </button></div></td>
                    </tr>
                  )
                })}
              </tbody>
            </table>
          </div>
        ) : (
          <div className="team-state team-empty"><strong>Chưa có nhân viên phù hợp</strong><span>Thử đổi bộ lọc hoặc thêm nhân viên mới.</span></div>
        )}
      </section>

      {dialogOpen && <TeamMemberDialog accessToken={accessToken} specialties={[]} doctor={null} mode="staff" onClose={() => setDialogOpen(false)} onSaved={handleSaved} />}
      {resetAccount && <AdminPasswordResetDialog accessToken={accessToken} accountId={resetAccount.id} accountName={resetAccount.fullName} onClose={() => setResetAccount(null)} onSaved={() => { setResetAccount(null); setNotice({ kind: 'success', text: 'Đã đặt lại mật khẩu và thu hồi các phiên đăng nhập.' }); setRefreshKey((key) => key + 1) }} />}
    </AdminLayout>
  )
}

function StaffIcon({ kind }: { kind: 'people' | 'active' | 'locked' }) {
  const paths = {
    people: <><circle cx="9" cy="8" r="3" /><path d="M3.5 20v-1.5a5.5 5.5 0 0111 0V20zM16 5.5a3 3 0 010 5.8M17 14a4 4 0 013.5 4v2h-4" /></>,
    active: <><path d="m5 12 4 4L19 6" /></>,
    locked: <><rect x="4" y="10" width="16" height="11" rx="2" /><path d="M8 10V7a4 4 0 018 0v3M12 14v3" /></>,
  }
  return <svg aria-hidden="true" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="1.7" strokeLinecap="round" strokeLinejoin="round">{paths[kind]}</svg>
}
