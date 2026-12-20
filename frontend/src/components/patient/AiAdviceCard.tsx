import { useState } from 'react'
import type { BookingSuggestion, Chat } from '../../services/aiChatService'
import { formatClinicDateTime } from '../../utils/dates'

interface Props {
  chat: Chat
  onBook: (suggestion?: BookingSuggestion) => void
  onRefresh: () => void
  busy: boolean
}

export default function AiAdviceCard({ chat, onBook, onRefresh, busy }: Props) {
  const [simulated, setSimulated] = useState(false)
  if (chat.status === 'EMERGENCY') return (
    <section className="ai-emergency" role="alert">
      <strong>Cảnh báo khẩn cấp</strong>
      <p>{chat.messages.at(-1)?.content}</p>
      <button type="button" onClick={() => setSimulated(true)}>Gọi 115 (mô phỏng)</button>
      {simulated && <p>Đây là mô phỏng. Chưa thực hiện cuộc gọi nào.</p>}
    </section>
  )
  if (chat.status !== 'RECOMMEND') return null
  const { specialtyId, profileId } = chat
  return <section className="ai-recommend">
    <h3>{chat.specialtyName}</h3>
    <div className="ai-row">
      <span>Giờ trống sớm nhất</span>
      <button type="button" disabled={busy} onClick={onRefresh}>Cập nhật lịch</button>
    </div>
    {specialtyId && chat.options.length ? chat.options.map(({ doctorId, doctorName, slotId, startTime }) =>
      <div className="ai-option" key={slotId}>
        <div><strong>{doctorName}</strong><time dateTime={startTime}>{formatClinicDateTime(startTime)}</time></div>
        <button type="button" disabled={busy} onClick={() => onBook({ doctorId, specialtyId, profileId, slotId, startTime })}>
          Đặt lịch ngay
        </button>
      </div>) : <p>Chưa có giờ khám phù hợp trong lịch đã công bố.</p>}
    <small>Giờ khám có thể thay đổi trước khi bạn xác nhận.</small>
  </section>
}
