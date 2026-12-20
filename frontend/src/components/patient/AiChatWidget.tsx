import { useEffect, useRef, useState } from 'react'
import type { FormEvent } from 'react'
import { useNavigate } from 'react-router-dom'
import { ROUTES } from '../../constants/routes'
import { aiChatService } from '../../services/aiChatService'
import type { Chat, BookingSuggestion, DemoProfile, Question } from '../../services/aiChatService'
import { getErrorMessage } from '../../utils/apiErrors'
import AiAdviceCard from './AiAdviceCard'
import AiChatHistory from './AiChatHistory'
import '../../styles/ai-chat.css'

function ChatMark() {
  return <svg width="26" height="26" viewBox="0 0 28 28" fill="none" stroke="currentColor" strokeWidth="1.8" strokeLinecap="round" strokeLinejoin="round" aria-hidden="true">
    <path d="M4 20A11.6 11.6 0 0 1 14 3c6.5 0 11.5 4.6 11.5 10.7S20.5 24.5 14 24.5a13 13 0 0 1-5-1L3 25z"/>
    <path d="M7 14h3l2-5 3.3 10 2.2-5H21"/>
  </svg>
}

export default function AiChatWidget({ token }: { token: string }) {
  const navigate = useNavigate()
  const [open, setOpen] = useState(false)
  const [history, setHistory] = useState(false)
  const [profiles, setProfiles] = useState<DemoProfile[]>([])
  const [profile, setProfile] = useState('')
  const [chat, setChat] = useState<Chat>()
  const [draft, setDraft] = useState('')
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState('')
  const pending = useRef<Question | null>(null)
  const launcher = useRef<HTMLButtonElement>(null)
  const panel = useRef<HTMLElement>(null)
  const feed = useRef<HTMLDivElement>(null)
  const finished = chat && chat.status !== 'ASK'

  useEffect(() => {
    if (!open) return
    let active = true
    panel.current?.focus()
    aiChatService.profiles(token).then(({ data }) => {
      if (active) setProfiles(data ?? [])
    }).catch(() => { if (active) setProfiles([]) })
    return () => { active = false }
  }, [token, open])

  useEffect(() => {
    if (feed.current && !history) feed.current.scrollTop = feed.current.scrollHeight
  }, [open, chat, busy, history, error])

  function close() {
    setOpen(false)
    requestAnimationFrame(() => launcher.current?.focus())
  }

  function reset() {
    setHistory(false)
    setChat(undefined)
    setProfile('')
    setDraft('')
    setError('')
    pending.current = null
  }

  async function request(action: () => Promise<void>) {
    if (busy) return
    setBusy(true)
    setError('')
    try { await action() }
    catch (e) { setError(getErrorMessage(e)) }
    finally { setBusy(false) }
  }

  function send(event: FormEvent) {
    event.preventDefault()
    const symptoms = draft.trim()
    if (finished || busy || !symptoms) return
    const input: Question = pending.current ?? {
      symptoms, requestId: crypto.randomUUID(), conversationId: chat?.conversationId,
      version: chat?.version, profileId: !chat && profile ? Number(profile) : undefined,
    }
    pending.current = input
    void request(async () => {
      const result = await aiChatService.send(token, input)
      if (!result.data) throw new Error('Chưa nhận được phản hồi. Hãy thử lại.')
      setChat(result.data)
      setDraft('')
      pending.current = null
    })
  }

  function read(id: number) {
    void request(async () => {
      const { data } = await aiChatService.detail(token, id)
      reset()
      setChat(data)
      setProfile(data?.profileId ? String(data.profileId) : '')
    })
  }

  function book(suggestion?: BookingSuggestion) {
    setOpen(false)
    navigate(ROUTES.PATIENT_APPOINTMENTS, { state: { aiBooking: suggestion ?? {} } })
  }

  function refresh() {
    if (!chat) return
    void request(async () => {
      const { data } = await aiChatService.availability(token, chat.conversationId)
      setChat({ ...chat, options: data ?? [] })
    })
  }

  if (!open) return <button className="ai-launch" ref={launcher} onClick={() => setOpen(true)} aria-label="Mở trợ lý chọn chuyên khoa">
    <ChatMark /><span>Tư vấn AI</span>
  </button>

  return <section className="ai-panel" tabIndex={-1} ref={panel} aria-label="Trợ lý chọn chuyên khoa"
    onKeyDown={event => { if (event.key === 'Escape') close() }}>
    <header className="ai-head">
      <ChatMark /><h2>Trợ lý chọn khoa</h2>
      <button disabled={busy} onClick={() => { setError(''); setHistory(!history) }}>{history ? 'Quay lại' : 'Lịch sử'}</button>
      <button className="ai-close" aria-label="Thu gọn trò chuyện" onClick={close}>×</button>
    </header>
    <div className="ai-feed" ref={feed}>
      {history ? <AiChatHistory token={token} onRead={read} onRemoved={id => {
        if (chat?.conversationId === id) { reset(); setHistory(true) }
      }} /> : <>
        {!chat && <section className="ai-welcome">
          <h3>Bạn muốn khám gì?</h3>
          <p>Hãy mô tả triệu chứng và thời gian xuất hiện. Mình sẽ gợi ý chuyên khoa và tìm bác sĩ có lịch trống sớm nhất.</p>
          {profiles.length > 0 && <label>Hồ sơ mẫu (tùy chọn)
            <select disabled={busy} value={profile} onChange={e => { pending.current = null; setProfile(e.target.value) }}>
              <option value="">Bỏ qua hồ sơ</option>
              {profiles.map(item => <option key={item.id} value={item.id}>{item.name}</option>)}
            </select>
          </label>}
          {profile && <small>Chia sẻ tuổi, giới tính, tiền sử và dị ứng của hồ sơ mẫu với Groq.</small>}
        </section>}
        <div role="log" aria-label="Tin nhắn">
          {chat?.messages.map((m, index) =>
            chat.status === 'EMERGENCY' && index === chat.messages.length - 1 ? null :
            <p className={'ai-message ai-' + m.role} key={index}>{m.content}</p>)}
          {busy && pending.current && <p className="ai-message ai-user">{draft}</p>}
        </div>
        {chat && <AiAdviceCard key={chat.conversationId} chat={chat} onBook={book} onRefresh={refresh} busy={busy} />}
      </>}
      {busy && <p role="status">Đang xử lý…</p>}
      {error && <div role="alert">{error} {!history && <button onClick={() => book()}>Đặt lịch thủ công</button>}</div>}
    </div>
    <footer className="ai-footer">
      <div className="ai-row">
        <button disabled={busy} onClick={reset}>＋ Tư vấn mới</button>
        {chat && !history && <small>{profiles.find(p => p.id === chat.profileId)?.name} {chat.status === 'ASK' && ('· Câu ' + chat.followUpCount + '/3')}</small>}
      </div>
      {!history && !finished && <form onSubmit={send}>
        <textarea rows={2} maxLength={1200} disabled={busy} value={draft} aria-label="Tin nhắn tư vấn"
          placeholder={chat ? 'Nhập câu trả lời…' : 'Mô tả triệu chứng giả lập…'}
          onChange={e => { pending.current = null; setDraft(e.target.value) }}
          onKeyDown={e => { if (e.key === 'Enter' && !e.shiftKey && !e.nativeEvent.isComposing) {
            e.preventDefault(); e.currentTarget.form?.requestSubmit()
          } }} />
        <button type="submit" disabled={busy || !draft.trim()} aria-label="Gửi tin nhắn">
          <svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2" strokeLinecap="round" strokeLinejoin="round" aria-hidden="true"><path d="M12 20V4M5 11l7-7 7 7"/></svg>
        </button>
      </form>}
      <small>AI có thể nhầm. Gợi ý chỉ hỗ trợ chọn khoa.</small>
    </footer>
  </section>
}
