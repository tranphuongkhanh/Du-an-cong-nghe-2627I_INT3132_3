import { APPOINTMENT_STATUS_LABELS } from '../../constants/appointments'

export default function StatusBadge({ status }: { status: string }) {
  const label = APPOINTMENT_STATUS_LABELS[status] || status
  return <span className={`status-badge status-${status.toLowerCase()}`}>{label}</span>
}
