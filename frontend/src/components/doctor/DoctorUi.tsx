import type { ReactNode } from 'react'

export function DoctorHeading({ title, description, action }: { title: string; description: string; action?: ReactNode }) {
  return <div className="doctor-heading"><div><h1>{title}</h1><p>{description}</p></div>{action}</div>
}
export function DoctorEmpty({ title, text }: { title: string; text?: string }) {
  return <div className="doctor-empty"><strong>{title}</strong>{text && <span>{text}</span>}</div>
}
const statusLabels: Record<string,string> = { PENDING:'Chờ xác nhận', CONFIRMED:'Đã xác nhận', CHECKED_IN:'Đã check-in', IN_PROGRESS:'Đang khám', COMPLETED:'Hoàn tất', CANCELLED:'Đã hủy', NO_SHOW:'Vắng mặt' }
export function DoctorStatus({ value }: { value: string }) { return <span className={`doctor-status doctor-status-${value.toLowerCase()}`}>{statusLabels[value] || value}</span> }
