import { useEffect, useState } from 'react'
import AdminLayout from '../layouts/AdminLayout'
import { WorkspaceHeading, WorkspaceLoading, WorkspacePagination, WorkspaceStatus, workspaceStatusLabel } from '../components/admin/AdminWorkspace'
import { useAuthSession } from '../hooks/useAuthSession'
import { adminWorkspaceService } from '../services/adminWorkspaceService'
import type { RefundRecord } from '../services/adminWorkspaceService'
import { formatClinicDateTime, formatVnd } from '../utils/dates'
import { getErrorMessage } from '../utils/apiErrors'

const refundStatuses = ['REQUESTED', 'APPROVED', 'PROCESSING', 'COMPLETED', 'REJECTED', 'FAILED']

export default function AdminRefundsPage() {
  const { session } = useAuthSession()
  const [refunds, setRefunds] = useState<RefundRecord[]>([])
  const [statusDraft, setStatusDraft] = useState('')
  const [status, setStatus] = useState('')
  const [selected, setSelected] = useState<RefundRecord | null>(null)
  const [page, setPage] = useState(0)
  const [totalPages, setTotalPages] = useState(0)
  const [totalElements, setTotalElements] = useState(0)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [refreshKey, setRefreshKey] = useState(0)
  const accessToken = session?.accessToken || ''

  useEffect(() => {
    if (!accessToken) return
    let current = true
    setLoading(true)
    setError('')
    adminWorkspaceService.listRefunds(accessToken, status, page)
      .then((response) => {
        if (!current) return
        setRefunds(response.data?.content || [])
        setTotalPages(response.data?.totalPages || 0)
        setTotalElements(response.data?.totalElements || 0)
      }).catch((reason: unknown) => { if (current) setError(getErrorMessage(reason)) })
      .finally(() => { if (current) setLoading(false) })
    return () => { current = false }
  }, [accessToken, status, page, refreshKey])

  return <AdminLayout title="Hoàn tiền" activePage="refunds">
    <WorkspaceHeading title="Theo dõi hoàn tiền" description="Tra cứu trạng thái hoàn tiền và thông tin giao dịch liên quan." />
    <section className="workspace-panel workspace-filter-panel"><div className="workspace-filters">
      <label><span>Trạng thái</span><select value={statusDraft} onChange={(event) => setStatusDraft(event.target.value)}><option value="">Tất cả trạng thái</option>{refundStatuses.map((item) => <option key={item} value={item}>{workspaceStatusLabel(item)}</option>)}</select></label>
      <button className="workspace-primary-button" type="button" onClick={() => { setPage(0); setStatus(statusDraft) }}>Lọc yêu cầu</button>
      <span className="workspace-filter-hint">Yêu cầu hoàn được xử lý tự động qua cổng thanh toán.</span>
    </div></section>
    <section className="workspace-panel workspace-table-panel">
      <div className="workspace-panel-heading"><div><h2>Yêu cầu hoàn tiền</h2><p>{totalElements.toLocaleString('vi-VN')} giao dịch</p></div><button className="workspace-quiet-button" type="button" onClick={() => setRefreshKey((value) => value + 1)}>Làm mới</button></div>
      <WorkspaceLoading error={error} loading={loading} onRetry={() => setRefreshKey((value) => value + 1)} />
      {!loading && !error && refunds.length === 0 && <div className="workspace-empty"><strong>Chưa có yêu cầu hoàn tiền</strong><span>Yêu cầu mới sẽ xuất hiện tại đây.</span></div>}
      {!loading && !error && refunds.length > 0 && <div className="workspace-table-scroll"><table className="workspace-table"><thead><tr><th scope="col" className="table-row-number">STT</th><th>Yêu cầu</th><th>Bệnh nhân</th><th>Mã lịch</th><th>Số tiền hoàn</th><th>Ngày yêu cầu</th><th>Trạng thái</th></tr></thead><tbody>{refunds.map((refund, rowIndex) => <tr key={refund.id} className="workspace-row-clickable" onClick={() => setSelected(selected?.id === refund.id ? null : refund)}>
        <td className="table-row-number">{page * 20 + rowIndex + 1}</td><td><strong>#{refund.id}</strong><small>Mã thanh toán #{refund.paymentId}</small></td><td>{refund.patientName}</td><td>#{refund.appointmentId}</td><td className="workspace-amount">{formatVnd(refund.refundAmount)}<small className="workspace-cell-secondary">Đã thanh toán {formatVnd(refund.paymentAmount)}</small></td><td>{formatClinicDateTime(refund.requestedAt)}</td><td><WorkspaceStatus value={refund.status} /></td>
      </tr>)}</tbody></table></div>}
      {!loading && !error && <WorkspacePagination page={page} totalPages={totalPages} onPage={setPage} />}
    </section>
    {selected && <section className="workspace-panel workspace-refund-detail"><div className="workspace-panel-heading"><div><h2>Chi tiết hoàn tiền #{selected.id}</h2><p>Giao dịch #{selected.paymentId} · Lịch #{selected.appointmentId}</p></div><button className="workspace-quiet-button" type="button" onClick={() => setSelected(null)}>Đóng</button></div><dl className="workspace-detail-grid"><div><dt>Bệnh nhân</dt><dd>{selected.patientName}</dd></div><div><dt>Cổng thanh toán</dt><dd>{selected.gateway} · {selected.paymentMethod}</dd></div><div><dt>Lý do</dt><dd>{selected.reason || 'Không có ghi chú'}</dd></div><div><dt>Mã hoàn từ cổng</dt><dd>{selected.gatewayRefundRef || 'Chưa có'}</dd></div><div><dt>Được xử lý bởi</dt><dd>{selected.processedBy ? '#' + selected.processedBy : 'Tự động'}</dd></div><div><dt>Hoàn tất lúc</dt><dd>{selected.refundedAt ? formatClinicDateTime(selected.refundedAt) : 'Chưa hoàn tất'}</dd></div></dl></section>}
  </AdminLayout>
}
