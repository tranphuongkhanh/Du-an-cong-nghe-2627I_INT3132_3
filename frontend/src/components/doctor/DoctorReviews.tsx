import { useEffect, useState } from 'react'
import { doctorSelfService } from '../../services/doctorSelfService'
import type { DoctorReview } from '../../services/doctorSelfService'
import { getErrorMessage } from '../../utils/apiErrors'

export default function DoctorReviews({ token }: { token: string }) {
  const [page, setPage] = useState(0)
  const [refresh, setRefresh] = useState(0)
  const [reviews, setReviews] = useState<DoctorReview[]>([])
  const [total, setTotal] = useState(0)
  const [totalPages, setTotalPages] = useState(0)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')

  useEffect(() => {
    if (!token) return
    let active = true
    setLoading(true)
    setError('')
    doctorSelfService.reviews(token, page).then(result => {
      if (!active) return
      setReviews(result.data?.content ?? [])
      setTotal(result.data?.totalElements ?? 0)
      setTotalPages(result.data?.totalPages ?? 0)
    }).catch(reason => {
      if (active) setError(getErrorMessage(reason))
    }).finally(() => {
      if (active) setLoading(false)
    })
    return () => { active = false }
  }, [token, page, refresh])

  return <section className="doctor-panel">
    <div className="doctor-panel-head">
      <div><h2>Đánh giá của bệnh nhân</h2><p>{total} đánh giá</p></div>
      <button className="doctor-button doctor-button-light" type="button" onClick={() => setRefresh(value => value + 1)}>Làm mới</button>
    </div>
    {loading ? <p>Đang tải đánh giá…</p> : error ? <p className="doctor-error" role="alert">{error}</p> : reviews.length === 0 ? <p>Chưa có đánh giá từ bệnh nhân.</p> : <>
      <div className="doctor-table-scroll"><table className="doctor-table">
        <thead><tr><th scope="col" className="table-row-number">STT</th><th>Bệnh nhân</th><th>Mức độ hài lòng</th><th>Nhận xét</th><th>Ngày đánh giá</th></tr></thead>
        <tbody>{reviews.map((review, index) => <tr key={review.id}>
          <td className="table-row-number">{page * 10 + index + 1}</td>
          <td><strong>{review.patientName || 'Bệnh nhân'}</strong><small>Lịch #{review.appointmentId}</small></td>
          <td><span className="doctor-rating" aria-label={review.rating + ' sao'}>{'★'.repeat(review.rating)}{'☆'.repeat(5 - review.rating)}</span></td>
          <td style={{ whiteSpace: 'pre-wrap', overflowWrap: 'anywhere' }}>{review.comment || 'Không có nhận xét'}</td>
          <td>{new Date(review.createdAt).toLocaleString('vi-VN', { timeZone: 'Asia/Ho_Chi_Minh' })}</td>
        </tr>)}</tbody>
      </table></div>
      {totalPages > 1 && <div className="doctor-dialog-actions">
        <button className="doctor-button doctor-button-light" type="button" disabled={page === 0} onClick={() => setPage(value => value - 1)}>Trước</button>
        <span>Trang {page + 1} / {totalPages}</span>
        <button className="doctor-button doctor-button-light" type="button" disabled={page + 1 >= totalPages} onClick={() => setPage(value => value + 1)}>Sau</button>
      </div>}
    </>}
  </section>
}
