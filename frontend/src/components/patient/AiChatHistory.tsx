import { useEffect, useState } from 'react'
import { aiChatService } from '../../services/aiChatService'
import type { Summary } from '../../services/aiChatService'
import { useConfirmation } from '../../context/ConfirmationContext'
import { formatClinicDateTime } from '../../utils/dates'
import { getErrorMessage } from '../../utils/apiErrors'

interface Props {
  token: string
  onRead: (id: number) => void
  onRemoved: (id: number) => void
}

export default function AiChatHistory({ token, onRead, onRemoved }: Props) {
  const { confirm } = useConfirmation()
  const [items, setItems] = useState<Summary[]>([])
  const [page, setPage] = useState(0)
  const [revision, setRevision] = useState(0)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')

  useEffect(() => {
    let active = true
    setLoading(true)
    setError('')
    aiChatService.list(token, page).then(({ data }) => {
      if (!active) return
      if (!data?.length && page > 0) setPage(page - 1)
      else setItems(data ?? [])
    }).catch(e => { if (active) setError(getErrorMessage(e)) })
      .finally(() => { if (active) setLoading(false) })
    return () => { active = false }
  }, [token, page, revision])

  async function remove(id: number) {
    if (!await confirm({ title: 'Xóa cuộc trò chuyện?', message: 'Các tin nhắn sẽ bị xóa vĩnh viễn. Lịch khám đã đặt vẫn được giữ.', action: 'Xóa', danger: true })) return
    try {
      await aiChatService.remove(token, id)
      onRemoved(id)
      setRevision(n => n + 1)
    } catch (e) { setError(getErrorMessage(e)) }
  }

  return <section className="ai-history">
    <h3>Lịch sử tư vấn</h3>
    {error && <p role="alert">{error} <button onClick={() => setRevision(n => n + 1)}>Thử lại</button></p>}
    {loading ? <p>Đang tải…</p> : <>
      {!items.length && !error && <p>Bạn chưa có cuộc trò chuyện nào.</p>}
      {items.map(item => <div className="ai-row" key={item.id}>
        <button className="ai-summary" onClick={() => onRead(item.id)}>
          <strong>{item.title}</strong><time>{formatClinicDateTime(item.updatedAt)}</time>
        </button>
        <button aria-label={'Xóa ' + item.title} onClick={() => remove(item.id)}>Xóa</button>
      </div>)}
      <div className="ai-row">
        {page > 0 && <button onClick={() => setPage(page - 1)}>Trang trước</button>}
        {items.length === 20 && <button onClick={() => setPage(page + 1)}>Trang sau</button>}
      </div>
    </>}
  </section>
}
