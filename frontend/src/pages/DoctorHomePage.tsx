import { useEffect, useState } from 'react'
import { Link } from 'react-router-dom'
import NoticeBox from '../components/ui/NoticeBox'
import { DoctorEmpty, DoctorHeading, DoctorStatus } from '../components/doctor/DoctorUi'
import DoctorLayout from '../layouts/DoctorLayout'
import { ROUTES } from '../constants/routes'
import { useAuthSession } from '../hooks/useAuthSession'
import { doctorSelfService } from '../services/doctorSelfService'
import type { DoctorAppointment } from '../services/doctorSelfService'
import { formatClinicDateTime } from '../utils/dates'
import { getErrorMessage } from '../utils/apiErrors'

const today = () => new Intl.DateTimeFormat('en-CA',{timeZone:'Asia/Ho_Chi_Minh'}).format(new Date())
export default function DoctorHomePage() {
  const {session}=useAuthSession();const token=session?.accessToken||''
  const [appointments,setAppointments]=useState<DoctorAppointment[]>([]);const [error,setError]=useState('');const [loading,setLoading]=useState(true)
  useEffect(()=>{if(!token)return;let active=true;doctorSelfService.appointments(token,today()).then((day)=>{if(active)setAppointments(day.data||[])}).catch((reason:unknown)=>{if(active)setError(getErrorMessage(reason))}).finally(()=>{if(active)setLoading(false)});return()=>{active=false}},[token])
  const next=appointments.filter(item=>['PENDING','CONFIRMED','CHECKED_IN'].includes(item.status)).sort((a,b)=>a.startTime.localeCompare(b.startTime))[0]
  const waiting=appointments.filter(item=>item.status==='CHECKED_IN').length
  const inProgress=appointments.filter(item=>item.status==='IN_PROGRESS').length
  const needsReview=appointments.filter(item=>item.status==='PENDING').length
  return <DoctorLayout title="Tổng quan" activePage="home">
    <DoctorHeading title={`Chào ${session?.user.fullName||'bác sĩ'}`} description="Lịch làm việc và tình hình khám trong ngày của bạn." action={<Link className="doctor-button doctor-button-primary" to={ROUTES.DOCTOR_APPOINTMENTS}>Mở lịch khám</Link>} />
    <NoticeBox notice={error?{kind:'error',text:error}:null}/>
    <div className="doctor-stats"><article><span>Lịch trong ngày</span><strong>{loading?'—':appointments.length}</strong></article><article><span>Chờ xác nhận</span><strong>{loading?'—':needsReview}</strong></article><article><span>Đang chờ khám</span><strong>{loading?'—':waiting}</strong></article><article><span>Đang khám</span><strong>{loading?'—':inProgress}</strong></article></div>
    <div className="doctor-home-grid"><section className="doctor-panel"><div className="doctor-panel-head"><div><h2>Ca tiếp theo</h2><p>Lịch gần nhất đang cần theo dõi</p></div><Link to={ROUTES.DOCTOR_APPOINTMENTS}>Tất cả lịch</Link></div>{loading?<DoctorEmpty title="Đang tải lịch…"/>:next?<div className="doctor-next"><div className="doctor-next-time"><strong>{new Date(next.startTime).toLocaleTimeString('vi-VN',{hour:'2-digit',minute:'2-digit',timeZone:'Asia/Ho_Chi_Minh'})}</strong><small>{formatClinicDateTime(next.startTime)}</small></div><div className="doctor-next-patient"><strong>{next.patientName}</strong><span>{next.serviceName}</span><small>Lịch #{next.id} · Hồ sơ #{next.profileId}</small></div><DoctorStatus value={next.status}/></div>:<DoctorEmpty title="Chưa có lịch cần xử lý" text="Các lịch đã phân công sẽ xuất hiện ở đây."/>}</section>
    <section className="doctor-panel doctor-quick-panel"><h2>Không gian làm việc</h2><Link to={ROUTES.DOCTOR_SCHEDULES}><span>◷</span><div><strong>Lịch làm việc</strong><small>Đăng ký ca khám và ngày nghỉ</small></div></Link><Link to={ROUTES.DOCTOR_PROFILE}><span>▤</span><div><strong>Hồ sơ nghề nghiệp</strong><small>Cập nhật chuyên khoa và giới thiệu</small></div></Link></section></div>
    <section className="doctor-panel doctor-today-list"><div className="doctor-panel-head"><div><h2>Lịch trong ngày</h2><p>{appointments.length} cuộc hẹn</p></div></div>{loading?<DoctorEmpty title="Đang tải lịch…"/>:appointments.length?<div className="doctor-table-scroll"><table className="doctor-table"><thead><tr><th scope="col" className="table-row-number">STT</th><th>Giờ</th><th>Bệnh nhân</th><th>Dịch vụ</th><th>Trạng thái</th></tr></thead><tbody>{appointments.slice(0,6).map((item, rowIndex) =><tr key={item.id}><td className="table-row-number">{rowIndex + 1}</td><td>{formatClinicDateTime(item.startTime)}</td><td><strong>{item.patientName}</strong><small>#{item.id}</small></td><td>{item.serviceName}</td><td><DoctorStatus value={item.status}/></td></tr>)}</tbody></table></div>:<DoctorEmpty title="Lịch hôm nay đang trống"/>}</section>
  </DoctorLayout>
}
