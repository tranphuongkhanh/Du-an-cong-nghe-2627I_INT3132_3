import { useConfirmation } from '../context/ConfirmationContext'
import { useEffect, useState } from 'react'
import type { FormEvent } from 'react'
import ActionToast from '../components/ui/ActionToast'
import { DoctorEmpty, DoctorHeading } from '../components/doctor/DoctorUi'
import DoctorLayout from '../layouts/DoctorLayout'
import { useAuthSession } from '../hooks/useAuthSession'
import { doctorSelfService } from '../services/doctorSelfService'
import type { WorkSchedule, ScheduleInput } from '../services/doctorSelfService'
import { getErrorMessage } from '../utils/apiErrors'

const dateValue=(date:Date)=>new Intl.DateTimeFormat('en-CA',{timeZone:'Asia/Ho_Chi_Minh'}).format(date)
const initial:ScheduleInput={workDate:dateValue(new Date(Date.now()+86400000)),shiftStart:'08:00',shiftEnd:'12:00',slotMinutes:30}
const emptyDay=()=>({workDate:dateValue(new Date(Date.now()+86400000)),note:''})
export default function DoctorSchedulesPage(){
  const { confirm } = useConfirmation()
  const {session}=useAuthSession();const token=session?.accessToken||''
  const [schedules,setSchedules]=useState<WorkSchedule[]>([]);const [form,setForm]=useState<ScheduleInput>(initial);const [editing,setEditing]=useState<WorkSchedule|null>(null);const [dayOff,setDayOff]=useState(emptyDay())
  const [loading,setLoading]=useState(true);const [saving,setSaving]=useState(false);const [error,setError]=useState('');const [notice,setNotice]=useState<{kind:'success'|'error';text:string}|null>(null);const [refresh,setRefresh]=useState(0)
  useEffect(()=>{if(!token)return;let active=true;setLoading(true);doctorSelfService.schedules(token).then(result=>{if(active)setSchedules(result.data||[])}).catch((reason:unknown)=>{if(active)setError(getErrorMessage(reason))}).finally(()=>{if(active)setLoading(false)});return()=>{active=false}},[token,refresh])
  function edit(item:WorkSchedule){setEditing(item);setForm({workDate:item.workDate,shiftStart:item.shiftStart,shiftEnd:item.shiftEnd,slotMinutes:item.slotMinutes})}
  function reset(){setEditing(null);setForm({...initial,workDate:dateValue(new Date(Date.now()+86400000))})}
  async function submit(event:FormEvent<HTMLFormElement>){event.preventDefault();setSaving(true);setNotice(null);try{if(editing)await doctorSelfService.updateSchedule(token,editing.id,form);else await doctorSelfService.createSchedule(token,form);setNotice({kind:'success',text:editing?'Đã cập nhật ca làm việc.':'Đã đăng ký ca làm việc và tạo khung giờ.'});reset();setRefresh(v=>v+1)}catch(reason){setNotice({kind:'error',text:getErrorMessage(reason)})}finally{setSaving(false)}}
  async function remove(item: WorkSchedule) {
    if (!await confirm({
      title: `Xóa ca ngày ${item.workDate}?`,
      message: 'Không thể xóa ca đã có lịch hẹn.',
      action: 'Xóa ca',
      danger: true,
    })) return
    try {
      await doctorSelfService.deleteSchedule(token, item.id)
      setNotice({ kind: 'success', text: 'Đã xóa ca làm việc.' })
      setRefresh((value) => value + 1)
    } catch (reason) {
      setNotice({ kind: 'error', text: getErrorMessage(reason) })
    }
  }
  async function submitDayOff(event:FormEvent<HTMLFormElement>){event.preventDefault();setSaving(true);setNotice(null);try{const result=await doctorSelfService.dayOff(token,dayOff.workDate,dayOff.note);const count=result.data?.affectedAppointments?.length||0;setNotice({kind:'success',text:count?`Đã đăng ký nghỉ. Có ${count} lịch hẹn bị ảnh hưởng; vui lòng liên hệ lễ tân để điều phối.`:'Đã đăng ký ngày nghỉ.'});setDayOff(emptyDay());setRefresh(v=>v+1)}catch(reason){setNotice({kind:'error',text:getErrorMessage(reason)})}finally{setSaving(false)}}
  return <DoctorLayout title="Lịch làm việc" activePage="schedules"><DoctorHeading title="Lịch làm việc" description="Đăng ký ca khám để tạo khung giờ, hoặc báo ngày nghỉ để đóng các khung giờ còn trống."/><ActionToast notice={notice} setNotice={setNotice} />
    <div className="doctor-schedule-grid"><section className="doctor-panel"><div className="doctor-panel-head"><div><h2>{editing?'Sửa ca khám':'Đăng ký ca khám'}</h2><p>Hệ thống tạo slot theo thời lượng đã chọn.</p></div></div><form className="doctor-form doctor-schedule-form" onSubmit={submit}><label>Ngày làm việc<input required min={dateValue(new Date())} type="date" value={form.workDate} onChange={e=>setForm(v=>({...v,workDate:e.target.value}))}/></label><div className="doctor-form-grid"><label>Bắt đầu<input required type="time" value={form.shiftStart} onChange={e=>setForm(v=>({...v,shiftStart:e.target.value}))}/></label><label>Kết thúc<input required type="time" value={form.shiftEnd} onChange={e=>setForm(v=>({...v,shiftEnd:e.target.value}))}/></label></div><label>Thời lượng mỗi lượt<select value={form.slotMinutes} onChange={e=>setForm(v=>({...v,slotMinutes:Number(e.target.value)}))}>{[15,20,30,45,60].map(n=><option key={n} value={n}>{n} phút</option>)}</select></label><div className="doctor-form-actions">{editing&&<button className="doctor-button doctor-button-light" type="button" onClick={reset}>Bỏ sửa</button>}<button className="doctor-button doctor-button-primary" disabled={saving}>{saving?'Đang lưu…':editing?'Lưu thay đổi':'Tạo ca khám'}</button></div></form></section>
    <section className="doctor-panel"><div className="doctor-panel-head"><div><h2>Báo ngày nghỉ</h2><p>Khung giờ còn trống trong ngày sẽ được đóng lại.</p></div></div><form className="doctor-form doctor-schedule-form" onSubmit={submitDayOff}><label>Ngày nghỉ<input required min={dateValue(new Date())} type="date" value={dayOff.workDate} onChange={e=>setDayOff(v=>({...v,workDate:e.target.value}))}/></label><label>Lý do<textarea rows={4} maxLength={255} value={dayOff.note} onChange={e=>setDayOff(v=>({...v,note:e.target.value}))} placeholder="Ghi chú cho lễ tân và bệnh nhân"/></label><p className="doctor-note">Lịch hẹn đã xác nhận sẽ vẫn giữ nguyên và cần được lễ tân điều phối.</p><button className="doctor-button doctor-button-light" disabled={saving}>Đăng ký ngày nghỉ</button></form></section></div>
    <section className="doctor-panel doctor-schedule-list"><div className="doctor-panel-head"><div><h2>Ca đã đăng ký</h2><p>{schedules.length} mục trong 30 ngày tới</p></div><button className="doctor-button doctor-button-light" type="button" onClick={()=>setRefresh(v=>v+1)}>Làm mới</button></div>{error?<div className="doctor-error">{error}</div>:loading?<DoctorEmpty title="Đang tải lịch làm việc…"/>:schedules.length?<div className="doctor-table-scroll"><table className="doctor-table"><thead><tr><th scope="col" className="table-row-number">STT</th><th>Ngày</th><th>Loại</th><th>Khung giờ</th><th>Slot</th><th>Ghi chú</th><th></th></tr></thead><tbody>{schedules.map((item, rowIndex) =><tr key={item.id}><td className="table-row-number">{rowIndex + 1}</td><td><strong>{new Date(`${item.workDate}T12:00:00`).toLocaleDateString('vi-VN',{day:'2-digit',month:'long',year:'numeric'})}</strong></td><td>{item.dayOff?'Ngày nghỉ':'Ca khám'}</td><td>{item.dayOff?'—':`${item.shiftStart}–${item.shiftEnd}`}</td><td>{item.dayOff?'—':`${item.slotMinutes} phút`}</td><td>{item.note||'—'}</td><td><div className="doctor-row-actions">{!item.dayOff&&<button className="doctor-button doctor-button-light" type="button" onClick={()=>edit(item)}>Sửa</button>}<button className="doctor-button doctor-button-warn" type="button" onClick={()=>void remove(item)}>Xóa</button></div></td></tr>)}</tbody></table></div>:<DoctorEmpty title="Chưa đăng ký ca làm việc" text="Tạo ca để hệ thống mở khung giờ cho bệnh nhân đặt lịch."/>}</section>
  </DoctorLayout>
}
