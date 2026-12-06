import type { ReactNode } from 'react'
import Spinner from '../ui/Spinner'

export function WorkspaceHeading({ title, description, action }: { title: string; description: string; action?: ReactNode }) {
  return <div className="workspace-heading"><div><h1>{title}</h1><p>{description}</p></div>{action && <div className="workspace-heading-action">{action}</div>}</div>
}

const statusLabels: Record<string, string> = {
    pending: 'Chờ xác nhận', pending_verify: 'Chờ xác minh', confirmed: 'Đã xác nhận', checked_in: 'Đã check-in',
    in_progress: 'Đang khám', completed: 'Hoàn tất', cancelled: 'Đã hủy', no_show: 'Vắng mặt',
    active: 'Đang hoạt động', locked: 'Đã khóa', requested: 'Đang yêu cầu', approved: 'Đã duyệt',
    processing: 'Đang xử lý', failed: 'Thất bại', rejected: 'Từ chối', true: 'Đang bật', false: 'Đã tắt',
}

export function workspaceStatusLabel(value: string) {
  const normalized = value.toLowerCase()
  return statusLabels[normalized] || value.replaceAll('_', ' ')
}

export function WorkspaceStatus({ value }: { value: string }) {
  const normalized = value.toLowerCase()
  const tone = ['completed', 'active', 'confirmed', 'approved'].includes(normalized) ? 'success'
    : ['pending', 'pending_verify', 'requested', 'processing'].includes(normalized) ? 'warning'
      : ['cancelled', 'locked', 'failed', 'rejected', 'no_show'].includes(normalized) ? 'danger' : 'neutral'
  return <span className={'workspace-status workspace-status-' + tone}><i />{workspaceStatusLabel(value)}</span>
}

export function WorkspacePagination({ page, totalPages, onPage }: { page: number; totalPages: number; onPage: (page: number) => void }) {
  if (totalPages <= 1) return null
  return <div className="workspace-pagination"><span>Trang {page + 1} / {totalPages}</span><div><button type="button" onClick={() => onPage(page - 1)} disabled={page <= 0}>Trước</button><button type="button" onClick={() => onPage(page + 1)} disabled={page + 1 >= totalPages}>Sau</button></div></div>
}

export function WorkspaceLoading({ error, loading, onRetry }: { error: string; loading: boolean; onRetry: () => void }) {
  if (loading) return <div className="workspace-state"><Spinner dark /><span>Đang tải dữ liệu...</span></div>
  if (error) return <div className="workspace-state workspace-state-error"><strong>Không thể tải dữ liệu</strong><span>{error}</span><button type="button" onClick={onRetry}>Thử lại</button></div>
  return null
}

export function clinicTodayInput() {
  return new Intl.DateTimeFormat('en-CA', { timeZone: 'Asia/Ho_Chi_Minh', year: 'numeric', month: '2-digit', day: '2-digit' }).format(new Date())
}

export function clinicDateTimeBound(date: string, endOfDay = false) {
  if (!date) return undefined
  return new Date(date + (endOfDay ? 'T23:59:59.999+07:00' : 'T00:00:00+07:00')).toISOString()
}
