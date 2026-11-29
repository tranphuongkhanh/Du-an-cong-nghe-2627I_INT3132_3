import type { ReactNode } from 'react'

export default function MetricCard({
  label, value, detail, icon, tone = 'jade', loading = false,
}: {
  label: string
  value: string
  detail: string
  icon: ReactNode
  tone?: 'jade' | 'gold' | 'blue' | 'rose'
  loading?: boolean
}) {
  return (
    <article className={`metric-card metric-${tone}`}>
      <div className="metric-top"><span>{label}</span><span className="metric-icon">{icon}</span></div>
      {loading ? <span className="metric-skeleton" /> : <strong className="metric-value">{value}</strong>}
      <div className="metric-detail">{detail}</div>
    </article>
  )
}
