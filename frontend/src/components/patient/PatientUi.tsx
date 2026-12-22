import type { ReactNode } from 'react'

export function PatientHeading({ title, description, action }: { title: string; description: string; action?: ReactNode }) {
  return <div className="patient-heading"><div><h1>{title}</h1><p>{description}</p></div>{action}</div>
}

export function PatientEmpty({ title, detail, action }: { title: string; detail?: string; action?: ReactNode }) {
  return <div className="patient-empty"><strong>{title}</strong>{detail && <span>{detail}</span>}{action}</div>
}

const statusText: Record<string, string> = {
  PENDING: 'Chờ xác nhận', CONFIRMED: 'Đã xác nhận', CHECKED_IN: 'Đã tiếp nhận', IN_PROGRESS: 'Đang khám',
  COMPLETED: 'Đã hoàn tất', CANCELLED: 'Đã hủy', NO_SHOW: 'Không đến khám', PAID: 'Đã thanh toán',
  UNPAID: 'Chưa thanh toán', FAILED: 'Thất bại', REFUNDED: 'Đã hoàn tiền', PARTIAL_REFUNDED: 'Đã hoàn một phần', PROCESSING: 'Đang xử lý',
}

export function PatientStatus({ value }: { value: string }) {
  const label = statusText[value] || value.replaceAll('_', ' ')
  return <span className={`patient-badge patient-status-${value.toLowerCase()}`}>{label}</span>
}

export function downloadBlob(blob: Blob, name: string) {
  const url = URL.createObjectURL(blob)
  const anchor = document.createElement('a')
  anchor.href = url
  anchor.download = name
  anchor.style.display = 'none'
  document.body.appendChild(anchor)
  anchor.click()
  anchor.remove()
  window.setTimeout(() => URL.revokeObjectURL(url), 1000)
}
