import { useEffect } from 'react'
import type { Dispatch, SetStateAction } from 'react'
import { createPortal } from 'react-dom'
import type { Notice } from './NoticeBox'

const TOAST_DURATION_MS = 5000

export default function ActionToast({ notice, setNotice }: {
  notice: Notice | null
  setNotice: Dispatch<SetStateAction<Notice | null>>
}) {
  useEffect(() => {
    if (!notice) return

    const timer = window.setTimeout(() => {
      setNotice((current) => current === notice ? null : current)
    }, TOAST_DURATION_MS)

    return () => window.clearTimeout(timer)
  }, [notice, setNotice])

  return createPortal(
    <div className="action-toast">
      <div className={notice ? `notice notice-${notice.kind}` : undefined}>
        <span role="status">{notice?.text}</span>
        {notice && (
          <button type="button" aria-label="Đóng thông báo" onClick={() => setNotice(null)}>
            <span aria-hidden="true">×</span>
          </button>
        )}
      </div>
    </div>,
    document.body,
  )
}
