export interface Notice {
  kind: 'success' | 'error'
  text: string
}

export default function NoticeBox({ notice }: { notice: Notice | null }) {
  if (!notice) return null
  return <div aria-live="polite" className={`notice notice-${notice.kind}`}>{notice.text}</div>
}
