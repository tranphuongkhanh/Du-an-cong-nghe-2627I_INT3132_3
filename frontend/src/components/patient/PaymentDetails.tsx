import { useEffect, useRef, useState } from 'react'
import { patientService, type Payment } from '../../services/patientService'
import { formatClinicDate, formatClinicTime, formatVnd } from '../../utils/dates'
import { getErrorMessage } from '../../utils/apiErrors'
import { PatientStatus } from './PatientUi'

type Props = { token: string; id: number; onClose: () => void }

function timestamp(value: string) {
  return formatClinicTime(value) + ' · ' + formatClinicDate(value)
}

export default function PaymentDetails({ token, id, onClose }: Props) {
  const dialog = useRef<HTMLDialogElement>(null)
  const [payment, setPayment] = useState<Payment>()
  const [error, setError] = useState('')

  useEffect(() => {
    dialog.current?.showModal()
    let active = true
    patientService.payment(token, id).then(result => {
      if (!result.data) throw new Error('Không tìm thấy giao dịch.')
      if (active) setPayment(result.data)
    }).catch(reason => { if (active) setError(getErrorMessage(reason)) })
    return () => { active = false }
  }, [id, token])

  return <dialog ref={dialog} className="confirmation-dialog" aria-labelledby="transaction-title" onClose={onClose}>
    <h2 id="transaction-title">Chi tiết giao dịch</h2>
    {error ? <p role="alert">{error}</p> : !payment ? <p role="status">Đang tải giao dịch…</p> :
      <dl className="payment-facts">
        <dt>Mã giao dịch</dt><dd>#{payment.txnRef || payment.id}</dd>
        <dt>Mã lịch khám</dt><dd>#{payment.appointmentId}</dd>
        <dt>Số tiền</dt><dd>{formatVnd(payment.amount)}</dd>
        <dt>Trạng thái</dt><dd><PatientStatus value={payment.status} /></dd>
        <dt>Hình thức</dt><dd>{payment.method === 'ONLINE' ? 'Trực tuyến' : payment.method === 'CASH' ? 'Tiền mặt' : payment.method}</dd>
        {payment.gateway && <><dt>Cổng thanh toán</dt><dd>{payment.gateway}</dd></>}
        <dt>Thời điểm tạo</dt><dd>{timestamp(payment.createdAt)}</dd>
        {payment.paidAt && <><dt>Đã thanh toán</dt><dd>{timestamp(payment.paidAt)}</dd></>}
      </dl>}
    <div className="confirmation-actions"><button type="button" onClick={onClose}>Đóng</button></div>
  </dialog>
}
