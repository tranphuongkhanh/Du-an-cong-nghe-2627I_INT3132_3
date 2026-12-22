import { useConfirmation } from '../context/ConfirmationContext'
import { useEffect, useMemo, useState } from 'react'
import type { FormEvent } from 'react'
import ActionToast from '../components/ui/ActionToast'
import { DoctorEmpty, DoctorHeading, DoctorStatus } from '../components/doctor/DoctorUi'
import FollowUpDialog from '../components/doctor/FollowUpDialog'
import DoctorLayout from '../layouts/DoctorLayout'
import { useAuthSession } from '../hooks/useAuthSession'
import { doctorSelfService } from '../services/doctorSelfService'
import type { DoctorAppointment, DoctorMedicalRecord, DoctorPatientProfile, MedicalInput } from '../services/doctorSelfService'
import { formatClinicDateTime } from '../utils/dates'
import { getErrorMessage } from '../utils/apiErrors'

const today = () => new Intl.DateTimeFormat('sv-SE', { timeZone: 'Asia/Ho_Chi_Minh' }).format(new Date())
const blankMedical: MedicalInput = { weightKg: null, prescriptionType: 'C', symptoms: '', diagnosis: '', advice: '', followUpDate: null, prescriptions: [] }

export default function DoctorAppointmentsPage() {
  const { prompt, confirm } = useConfirmation()
  const { session } = useAuthSession()
  const token = session?.accessToken || ''
  const [fromDate, setFromDate] = useState(today())
  const [toDate, setToDate] = useState(today())
  const [statusFilter, setStatusFilter] = useState('')
  const [appointments, setAppointments] = useState<DoctorAppointment[]>([])
  const [loading, setLoading] = useState(true)
  const [actionId, setActionId] = useState<number|null>(null)
  const [error, setError] = useState('')
  const [notice, setNotice] = useState<{kind:'success'|'error';text:string}|null>(null)
  const [refresh, setRefresh] = useState(0)
  const [medicalAppointment, setMedicalAppointment] = useState<DoctorAppointment|null>(null)
  const [medical, setMedical] = useState<MedicalInput>(blankMedical)
  const [files, setFiles] = useState<File[]>([])
  const [existingRecord, setExistingRecord] = useState<DoctorMedicalRecord|null>(null)
  const [savingRecord, setSavingRecord] = useState(false)
  const [patient, setPatient] = useState<DoctorPatientProfile|null>(null)
  const [patientAppointments, setPatientAppointments] = useState<DoctorAppointment[]>([])
  const [patientRecords, setPatientRecords] = useState<DoctorMedicalRecord[]>([])
  const [patientLoading, setPatientLoading] = useState(false)
  const [patientError, setPatientError] = useState('')

  useEffect(() => {
    if (!token || !fromDate || !toDate || toDate < fromDate) {
      setLoading(false)
      setAppointments([])
      return
    }
    let active = true
    setLoading(true); setError('')
    doctorSelfService.appointmentsRange(token, fromDate, toDate)
      .then((result) => { if (active) setAppointments(result.data || []) })
      .catch((reason:unknown) => { if (active) setError(getErrorMessage(reason)) })
      .finally(() => { if (active) setLoading(false) })
    return () => { active = false }
  }, [token, fromDate, toDate, refresh])

  const filtered = useMemo(() => appointments.filter((item) => !statusFilter || item.status === statusFilter), [appointments,statusFilter])
  const [followUp, setFollowUp] = useState<DoctorAppointment | null>(null)
  const [deletingId, setDeletingId] = useState<number | null>(null)

  async function deleteFile(file: DoctorMedicalRecord['attachments'][number]) {
    if (savingRecord || deletingId !== null || !await confirm({
      title: 'Xóa tệp đính kèm?',
      message: 'Tệp “' + file.fileName + '” sẽ bị xóa khỏi bệnh án. Thao tác này không thể hoàn tác.',
      action: 'Xóa tệp',
      danger: true,
    })) return
    setDeletingId(file.id)
    try {
      await doctorSelfService.deleteAttachment(token, file.id)
      const withoutFile = (record: DoctorMedicalRecord) => ({
        ...record, attachments: (record.attachments ?? []).filter(item => item.id !== file.id),
      })
      setExistingRecord(record => record && withoutFile(record))
      setPatientRecords(records => records.map(withoutFile))
      setNotice({ kind: 'success', text: 'Đã xóa tệp đính kèm.' })
    } catch (reason) {
      setNotice({ kind: 'error', text: getErrorMessage(reason) })
    } finally {
      setDeletingId(null)
    }
  }

  function renderAttachments(record: DoctorMedicalRecord) {
    const ownRecord = appointments.some(item => item.doctorId === record.doctorId)
    return record.attachments?.map(file => <div className="doctor-row-actions" key={file.id}>
      <span className="doctor-filename">{file.fileName}</span>
      {ownRecord && <button className="doctor-button doctor-button-warn" type="button"
        disabled={savingRecord || deletingId !== null} onClick={() => void deleteFile(file)}>
        {deletingId === file.id ? 'Đang xóa…' : 'Xóa tệp'}
      </button>}
    </div>)
  }

  async function rejectAppointment(id: number) {
    const reason = await prompt({
      title: 'Từ chối lịch hẹn?',
      action: 'Từ chối lịch',
      input: { label: 'Lý do từ chối lịch hẹn', initialValue: 'Bác sĩ không thể tiếp nhận lịch này' },
      danger: true,
    })
    if (reason === null) return
    await runAction(id, (token, appointmentId) => doctorSelfService.reject(token, appointmentId, reason), 'Đã từ chối lịch.')
  }

  async function runAction(id:number, action:(token:string,id:number)=>Promise<unknown>, message:string) {
    setActionId(id); setNotice(null)
    try { await action(token,id); setNotice({kind:'success',text:message}); setRefresh((value)=>value+1) }
    catch (reason) { setNotice({kind:'error',text:getErrorMessage(reason)}) }
    finally { setActionId(null) }
  }
  async function completeVisit(item:DoctorAppointment) {
    try {
      const records=await doctorSelfService.patientRecords(token,item.profileId)
      if(!(records.data||[]).some(record=>record.appointmentId===item.id)){
        setNotice({kind:'error',text:'Hãy lưu kết quả khám trước khi hoàn tất buổi khám.'})
        return
      }
      await runAction(item.id,doctorSelfService.complete,'Đã hoàn tất buổi khám.')
    }catch(reason){setNotice({kind:'error',text:getErrorMessage(reason)})}
  }

  async function openMedical(item:DoctorAppointment) {
    setMedicalAppointment(item); setMedical(blankMedical); setFiles([]); setExistingRecord(null)
    try {
      const result = await doctorSelfService.patientRecords(token,item.profileId)
      const found = (result.data||[]).find(record=>record.appointmentId===item.id) || null
      setExistingRecord(found)
      if(found) setMedical({ weightKg:found.weightKg??null, prescriptionType:'C', symptoms:found.symptoms||'', diagnosis:found.diagnosis||'', advice:found.advice||'', followUpDate:found.followUpDate||null, prescriptions:(found.prescriptions||[]).map(item=>({drugName:item.drugName,dosage:item.dosage||'',quantity:item.quantity??null,unit:item.unit||'',duration:item.duration||'',instruction:item.instruction||''})) })
    } catch (reason) { setMedicalAppointment(null); setNotice({kind:'error',text:getErrorMessage(reason)}) }
  }
  async function saveMedical(event:FormEvent<HTMLFormElement>) {
    event.preventDefault(); if(!medicalAppointment)return
    const invalidFile = files.find(file => !['application/pdf', 'image/jpeg', 'image/png'].includes(file.type) || file.size === 0 || file.size > 10 * 1024 * 1024)
    if (invalidFile) {
      setNotice({ kind: 'error', text: `Tệp "${invalidFile.name}" phải là PDF, JPG hoặc PNG, có dữ liệu và tối đa 10 MB.` })
      return
    }
    setSavingRecord(true); setNotice(null)
    let savedRecord = false
    try {
      const result = await doctorSelfService.saveRecord(token,medicalAppointment.id,medical)
      const recordId = result.data?.id
      if (!recordId || !result.data) throw new Error('Máy chủ chưa trả về bệnh án đã lưu.')
      savedRecord = true
      setExistingRecord({ ...result.data, attachments: existingRecord?.attachments ?? [] })
      for (const file of files) {
        const attachment = await doctorSelfService.uploadAttachment(token, recordId, file)
        setFiles(pending => pending.filter(item => item !== file))
        setExistingRecord(record => record ? { ...record, attachments: [...(record.attachments || []), attachment] } : record)
      }
      setNotice({kind:'success',text:'Đã lưu kết quả khám, đơn thuốc và tệp đính kèm.'})
      setRefresh(value=>value+1)
    } catch(reason) {
      const message = getErrorMessage(reason)
      setNotice({kind:'error',text:savedRecord ? `Đã lưu kết quả khám. Tải tệp chưa hoàn tất. ${message}` : message})
    }
    finally { setSavingRecord(false) }
  }
  function addPrescription() { setMedical(value=>({...value,prescriptions:[...value.prescriptions,{drugName:'',dosage:'',quantity:null,unit:''}]})) }
  async function openPatient(item:DoctorAppointment) {
    setPatient(null);setPatientAppointments([]);setPatientRecords([]);setPatientError('');setPatientLoading(true)
    try {
      const [profile,history,records]=await Promise.all([doctorSelfService.patientProfile(token,item.profileId),doctorSelfService.patientHistory(token,item.profileId),doctorSelfService.patientRecords(token,item.profileId)])
      setPatient(profile.data||null);setPatientAppointments(history.data||[]);setPatientRecords(records.data||[])
    }catch(reason){setPatientError(getErrorMessage(reason))}finally{setPatientLoading(false)}
  }

  return <DoctorLayout title="Lịch khám" activePage="appointments">
    <DoctorHeading title="Lịch khám" description="Theo dõi lịch được phân công, bắt đầu buổi khám và lưu kết quả vào hồ sơ bệnh nhân." />
    <ActionToast notice={notice} setNotice={setNotice} />
    <section className="doctor-panel doctor-filters">
      <label>Từ ngày<input type="date" required value={fromDate} max={toDate || undefined} onChange={event => setFromDate(event.target.value)} /></label>
      <label>Đến ngày<input type="date" required value={toDate} min={fromDate || undefined} onChange={event => setToDate(event.target.value)} /></label>
      <label>Trạng thái<select value={statusFilter} onChange={event => setStatusFilter(event.target.value)}><option value="">Tất cả</option>{[['PENDING','Chờ xác nhận'],['CONFIRMED','Đã xác nhận'],['CHECKED_IN','Đã check-in'],['IN_PROGRESS','Đang khám'],['COMPLETED','Hoàn tất'],['CANCELLED','Đã hủy'],['NO_SHOW','Vắng mặt']].map(([key,label]) => <option key={key} value={key}>{label}</option>)}</select></label>
      <button className="doctor-button doctor-button-light" type="button" onClick={() => setRefresh(value => value + 1)}>Làm mới</button>
    </section>
    {(!fromDate || !toDate || toDate < fromDate) && <p role="alert">Vui lòng chọn khoảng ngày hợp lệ.</p>}
    <section className="doctor-panel doctor-appointments-panel"><div className="doctor-panel-head"><div><h2>Danh sách lịch khám</h2><p>{filtered.length} lịch hẹn</p></div></div>
      {loading?<DoctorEmpty title="Đang tải lịch khám…"/>:error?<div className="doctor-error">{error}</div>:filtered.length===0?<DoctorEmpty title="Chưa có lịch hẹn" text="Lịch khám được phân công sẽ xuất hiện tại đây."/>:<div className="doctor-table-scroll"><table className="doctor-table"><thead><tr><th scope="col" className="table-row-number">STT</th><th>Giờ khám</th><th>Bệnh nhân</th><th>Dịch vụ</th><th>Trạng thái</th><th>Thao tác</th></tr></thead><tbody>{filtered.map((item, rowIndex) =><tr key={item.id}><td className="table-row-number">{rowIndex + 1}</td><td><strong>{formatClinicDateTime(item.startTime)}</strong><small>Lịch #{item.id}{item.queueNumber?` · Số ${item.queueNumber}`:''}</small></td><td><strong>{item.patientName}</strong><small>Hồ sơ #{item.profileId}</small></td><td>{item.serviceName}</td><td><DoctorStatus value={item.status}/></td><td><div className="doctor-row-actions"><button type="button" className="doctor-button doctor-button-light" onClick={()=>void openPatient(item)}>Hồ sơ</button>
        {item.status==='PENDING'&&<><button className="doctor-button doctor-button-primary" disabled={actionId===item.id} onClick={()=>void runAction(item.id,doctorSelfService.confirm,'Đã xác nhận lịch khám.')}>Xác nhận</button><button className="doctor-button doctor-button-warn" disabled={actionId===item.id} onClick={() => void rejectAppointment(item.id)}>Từ chối</button></>}
        {item.status==='CHECKED_IN'&&<><button className="doctor-button doctor-button-primary" disabled={actionId===item.id} onClick={()=>void runAction(item.id,doctorSelfService.start,'Đã bắt đầu buổi khám.')}>Bắt đầu khám</button><button className="doctor-button doctor-button-light" onClick={()=>void openMedical(item)}>Ghi kết quả</button></>}
        {item.status==='IN_PROGRESS'&&<><button className="doctor-button doctor-button-light" onClick={()=>void openMedical(item)}>Ghi kết quả</button><button className="doctor-button doctor-button-primary" disabled={actionId===item.id} onClick={()=>void completeVisit(item)}>Hoàn tất</button></>}
        {item.status === 'COMPLETED' && <button type="button" className="doctor-button doctor-button-primary" onClick={() => setFollowUp(item)}>Đặt lịch tái khám</button>}
        {item.status==='CONFIRMED'&&<button className="doctor-button doctor-button-warn" disabled={actionId===item.id} onClick={()=>void runAction(item.id,doctorSelfService.noShow,'Đã ghi nhận bệnh nhân vắng mặt.')}>Vắng mặt</button>}
      </div></td></tr>)}</tbody></table></div>}
    </section>
    {followUp && <FollowUpDialog token={token} appointment={followUp} onClose={() => setFollowUp(null)}
      onBooked={result => {
        setFollowUp(null)
        setRefresh(value => value + 1)
        const deadline = result.holdExpiresAt ? ' Thanh toán trước ' + formatClinicDateTime(result.holdExpiresAt) + '.' : ''
        setNotice({ kind: 'success', text: 'Đã giữ chỗ tái khám #' + result.id + ' lúc ' + formatClinicDateTime(result.startTime) + '.' + deadline })
      }} />}
    {medicalAppointment&&<div className="doctor-overlay"><section className="doctor-dialog doctor-medical-dialog" role="dialog" aria-modal="true"><div className="doctor-dialog-head"><div><h2>Kết quả khám</h2><p>{medicalAppointment.patientName} · {medicalAppointment.serviceName} · #{medicalAppointment.id}</p></div><button type="button" className="doctor-close" onClick={()=>setMedicalAppointment(null)}>×</button></div><form className="doctor-form" onSubmit={saveMedical}><div className="doctor-form-grid"><label>Triệu chứng<textarea rows={3} value={medical.symptoms} onChange={e=>setMedical(v=>({...v,symptoms:e.target.value}))}/></label><label>Chẩn đoán<textarea rows={3} value={medical.diagnosis} onChange={e=>setMedical(v=>({...v,diagnosis:e.target.value}))}/></label></div><label>Lời dặn của bác sĩ<textarea rows={3} value={medical.advice} onChange={e=>setMedical(v=>({...v,advice:e.target.value}))}/></label>
      <div className="doctor-form-grid">
        <label>Cân nặng (kg)<input type="number" min="0.001" max="999.999" step="0.001" placeholder="Ví dụ 52,5" value={medical.weightKg ?? ''} onChange={e => setMedical(v => ({...v, weightKg: e.target.value === '' ? null : Number(e.target.value)}))}/></label>
        <label>Ngày tái khám<input type="date" value={medical.followUpDate||''} onChange={e=>setMedical(v=>({...v,followUpDate:e.target.value||null}))}/></label>
      </div>
      <div className="doctor-prescription-head"><h3>Đơn thuốc</h3><button className="doctor-button doctor-button-light" type="button" onClick={addPrescription}>＋ Thêm thuốc</button></div>
      {medical.prescriptions.length > 0 && <div className="doctor-form-grid">
        {!existingRecord?.prescriptionCode && <label>Loại đơn thuốc
          <select value={medical.prescriptionType} onChange={e => setMedical(v => ({...v, prescriptionType: e.target.value}))}>
            <option value="C">C – Thuốc khác</option>
            <option value="N">N – Thuốc gây nghiện</option>
            <option value="H">H – Thuốc hướng thần, tiền chất</option>
          </select>
        </label>}
      </div>}
      {medical.prescriptions.map((item,index)=><div className="doctor-prescription-row" key={index}><input required placeholder="Tên thuốc" value={item.drugName} onChange={e=>setMedical(v=>({...v,prescriptions:v.prescriptions.map((p,i)=>i===index?{...p,drugName:e.target.value}:p)}))}/><input placeholder="Liều dùng" value={item.dosage} onChange={e=>setMedical(v=>({...v,prescriptions:v.prescriptions.map((p,i)=>i===index?{...p,dosage:e.target.value}:p)}))}/><input type="number" min="1" step="1" aria-label="Số lượng" placeholder="Số lượng" value={item.quantity ?? ''} onChange={e=>setMedical(v=>({...v,prescriptions:v.prescriptions.map((p,i)=>i===index?{...p,quantity:e.target.value === '' ? null : Number(e.target.value)}:p)}))}/><input type="text" maxLength={50} aria-label="Đơn vị tính" placeholder="Đơn vị tính" value={item.unit ?? ''} onChange={e=>setMedical(v=>({...v,prescriptions:v.prescriptions.map((p,i)=>i===index?{...p,unit:e.target.value}:p)}))}/><button type="button" className="doctor-button doctor-button-warn" onClick={()=>setMedical(v=>({...v,prescriptions:v.prescriptions.filter((_,i)=>i!==index)}))}>Xóa</button></div>)}<label>Tệp đính kèm<input type="file" multiple onChange={e=>setFiles(Array.from(e.target.files||[]))}/></label>{existingRecord && renderAttachments(existingRecord)}<div className="doctor-dialog-actions"><button type="button" className="doctor-button doctor-button-light" onClick={()=>setMedicalAppointment(null)}>Đóng</button><button className="doctor-button doctor-button-primary" disabled={savingRecord || deletingId !== null}>{savingRecord?'Đang lưu…':'Lưu kết quả khám'}</button></div></form></section></div>}
    {(patient||patientLoading||patientError)&&<div className="doctor-overlay"><section className="doctor-dialog" role="dialog" aria-modal="true"><div className="doctor-dialog-head"><div><h2>Hồ sơ bệnh nhân</h2><p>Thông tin được giới hạn theo các lịch hẹn bác sĩ đã phụ trách.</p></div><button className="doctor-close" type="button" onClick={()=>{setPatient(null);setPatientError('')}}>×</button></div>{patientLoading?<DoctorEmpty title="Đang tải hồ sơ…"/>:patientError?<div className="doctor-error">{patientError}</div>:patient&&<><div className="doctor-patient-facts"><div><small>Họ và tên</small><strong>{patient.fullName}</strong></div><div><small>Ngày sinh</small><strong>{patient.dob}</strong></div><div><small>Điện thoại</small><strong>{patient.phone||'—'}</strong></div><div><small>Nhóm máu</small><strong>{patient.bloodType||'—'}</strong></div><div><small>Dị ứng</small><strong>{patient.allergies||'Chưa ghi nhận'}</strong></div><div><small>Tiền sử bệnh</small><strong>{patient.medicalHistory||'Chưa ghi nhận'}</strong></div></div><h3 className="doctor-subhead">Lịch sử khám ({patientAppointments.length})</h3><div className="doctor-history-list">{patientAppointments.map(item=><div key={item.id}><strong>{formatClinicDateTime(item.startTime)} · {item.serviceName}</strong><span>{item.doctorName} · {item.status}</span></div>)}</div><h3 className="doctor-subhead">Bệnh án trước đây ({patientRecords.length})</h3><div className="doctor-history-list">{patientRecords.map(record=><div key={record.id}><strong>{record.diagnosis||'Chưa có chẩn đoán'}</strong><span>{formatClinicDateTime(record.createdAt)} · {record.advice||'Không có hướng dẫn'}</span>{record.weightKg != null && <span>Cân nặng: {record.weightKg.toLocaleString('vi-VN')} kg</span>}{record.prescriptionCode && <span>Mã đơn thuốc điện tử: {record.prescriptionCode}</span>}{renderAttachments(record)}</div>)}</div></>}</section></div>}
  </DoctorLayout>
}
