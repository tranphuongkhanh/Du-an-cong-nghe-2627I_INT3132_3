import { Fragment, useEffect, useState } from 'react'
import type { FormEvent } from 'react'
import AdminLayout from '../layouts/AdminLayout'
import { WorkspaceHeading, WorkspaceLoading, WorkspacePagination, clinicDateTimeBound, clinicTodayInput } from '../components/admin/AdminWorkspace'
import { useAuthSession } from '../hooks/useAuthSession'
import { adminWorkspaceService } from '../services/adminWorkspaceService'
import type { AdminAuditLog } from '../services/adminWorkspaceService'
import { formatClinicDateTime } from '../utils/dates'
import { getErrorMessage } from '../utils/apiErrors'

const auditActions = ['VIEW', 'CREATE', 'UPDATE', 'DELETE', 'LOGIN', 'EXPORT']
const actionLabels: Record<string, string> = { VIEW: 'Xem', CREATE: 'Tạo mới', UPDATE: 'Cập nhật', DELETE: 'Xóa', LOGIN: 'Đăng nhập', EXPORT: 'Xuất dữ liệu' }

export default function AdminAuditLogsPage() {
  const { session } = useAuthSession()
  const [logs, setLogs] = useState<AdminAuditLog[]>([])
  const [accountDraft, setAccountDraft] = useState('')
  const [profileDraft, setProfileDraft] = useState('')
  const [actionDraft, setActionDraft] = useState('')
  const [fromDraft, setFromDraft] = useState('')
  const [toDraft, setToDraft] = useState(clinicTodayInput())
  const [filters, setFilters] = useState({ accountId: '', patientProfileId: '', action: '', from: '', to: clinicTodayInput() })
  const [page, setPage] = useState(0)
  const [totalPages, setTotalPages] = useState(0)
  const [totalElements, setTotalElements] = useState(0)
  const [selectedId, setSelectedId] = useState<number | null>(null)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [refreshKey, setRefreshKey] = useState(0)
  const accessToken = session?.accessToken || ''

  useEffect(() => {
    if (!accessToken) return
    let current = true
    setLoading(true)
    setError('')
    adminWorkspaceService.listAuditLogs(accessToken, {
      accountId: filters.accountId,
      patientProfileId: filters.patientProfileId,
      action: filters.action,
      from: clinicDateTimeBound(filters.from),
      to: clinicDateTimeBound(filters.to, true),
      page,
      size: 20,
    }).then((response) => {
      if (!current) return
      setLogs(response.data?.content || [])
      setTotalPages(response.data?.totalPages || 0)
      setTotalElements(response.data?.totalElements || 0)
    }).catch((reason: unknown) => { if (current) setError(getErrorMessage(reason)) })
      .finally(() => { if (current) setLoading(false) })
    return () => { current = false }
  }, [accessToken, filters, page, refreshKey])

  function applyFilters(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    if (fromDraft && toDraft && fromDraft > toDraft) {
      setError('Ngày bắt đầu phải trước hoặc bằng ngày kết thúc.')
      return
    }
    setPage(0)
    setFilters({ accountId: accountDraft.trim(), patientProfileId: profileDraft.trim(), action: actionDraft, from: fromDraft, to: toDraft })
  }

  return <AdminLayout title="Nhật ký hoạt động" activePage="audit">
    <WorkspaceHeading title="Nhật ký hoạt động" description="Tra cứu lượt xem hồ sơ và thao tác quản trị theo tài khoản, hồ sơ hoặc thời gian." />
    <section className="workspace-panel workspace-filter-panel"><form className="workspace-filters" onSubmit={applyFilters}>
      <label><span>Mã tài khoản</span><input type="number" min="1" value={accountDraft} onChange={(event) => setAccountDraft(event.target.value)} placeholder="Ví dụ 108" /></label>
      <label><span>Mã hồ sơ bệnh nhân</span><input type="number" min="1" value={profileDraft} onChange={(event) => setProfileDraft(event.target.value)} placeholder="Ví dụ 502" /></label>
      <label><span>Thao tác</span><select value={actionDraft} onChange={(event) => setActionDraft(event.target.value)}><option value="">Tất cả thao tác</option>{auditActions.map((action) => <option value={action} key={action}>{actionLabels[action]}</option>)}</select></label>
      <label><span>Từ ngày</span><input type="date" value={fromDraft} onChange={(event) => setFromDraft(event.target.value)} /></label>
      <label><span>Đến ngày</span><input type="date" value={toDraft} onChange={(event) => setToDraft(event.target.value)} /></label>
      <button className="workspace-primary-button" type="submit">Tra cứu</button>
    </form></section>
    <section className="workspace-panel workspace-table-panel">
      <div className="workspace-panel-heading"><div><h2>Bản ghi mới nhất</h2><p>{totalElements.toLocaleString('vi-VN')} bản ghi phù hợp</p></div><button className="workspace-quiet-button" type="button" onClick={() => setRefreshKey((value) => value + 1)}>Làm mới</button></div>
      <WorkspaceLoading error={error} loading={loading} onRetry={() => setRefreshKey((value) => value + 1)} />
      {!loading && !error && logs.length === 0 && <div className="workspace-empty"><strong>Không có bản ghi phù hợp</strong><span>Thử nới rộng khoảng thời gian hoặc xóa một bộ lọc.</span></div>}
      {!loading && !error && logs.length > 0 && <div className="workspace-table-scroll"><table className="workspace-table"><thead><tr><th scope="col" className="table-row-number">STT</th><th>Thời điểm</th><th>Tài khoản</th><th>Thao tác</th><th>Đối tượng</th><th>Hồ sơ bệnh nhân</th><th>Địa chỉ IP</th></tr></thead><tbody>{logs.map((log, rowIndex) => <Fragment key={log.id}><tr className="workspace-row-clickable" onClick={() => setSelectedId(selectedId === log.id ? null : log.id)}>
        <td className="table-row-number">{page * 20 + rowIndex + 1}</td><td>{formatClinicDateTime(log.createdAt)}<small className="workspace-cell-secondary">Log #{log.id}</small></td><td>{log.accountId ? '#' + log.accountId : 'Hệ thống'}</td><td><span className="workspace-action-pill">{actionLabels[log.action] || log.action}</span></td><td>{log.entity || '—'}{log.entityId ? ' #' + log.entityId : ''}</td><td>{log.patientProfileId ? '#' + log.patientProfileId : '—'}</td><td>{log.ipAddress || '—'}</td>
      </tr>{selectedId === log.id && <tr className="workspace-expanded-row"><td colSpan={7}><strong>Chi tiết</strong><p>{log.detail || 'Không có nội dung chi tiết.'}</p></td></tr>}</Fragment>)}</tbody></table></div>}
      {!loading && !error && <WorkspacePagination page={page} totalPages={totalPages} onPage={setPage} />}
    </section>
  </AdminLayout>
}
