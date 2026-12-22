import { del, get, post, put } from './apiClient'

export interface DoctorAppointment {
  id: number; profileId: number; patientName: string; doctorId: number; doctorName: string; serviceId: number
  serviceName: string; slotId: number; startTime: string; endTime: string; status: string; reason: string | null
  fee: number; queueNumber: number | null; createdAt: string; holdExpiresAt?: string | null
}
export interface DoctorProfile {
  id: number; accountId: number; fullName: string; email: string; phone: string; specialtyId: number
  specialtyName: string; experienceYears: number | null; bio: string | null; avatarUrl: string | null
  ratingAvg: number | null; ratingCount: number | null; active: boolean
}
export interface DoctorSpecialty { id: number; name: string; active: boolean }
export interface DoctorReview {
  id: number; appointmentId: number; patientName: string | null
  rating: number; comment: string | null; createdAt: string
}
export interface WorkSchedule { id: number; workDate: string; shiftStart: string; shiftEnd: string; slotMinutes: number; dayOff: boolean; note: string | null }
export interface DoctorMedicalRecord {
  id: number; appointmentId: number; doctorId: number; patientProfileId: number; patientName: string; symptoms: string | null
  weightKg: number | null; prescriptionCode: string | null; diagnosis: string | null; advice: string | null; followUpDate: string | null; createdAt: string
  prescriptions: Array<{ drugName: string; dosage: string | null; quantity: number | null; unit: string | null; duration: string | null; instruction: string | null }>
  attachments: Array<{ id: number; fileName: string; fileType: string; fileSize: number }>
}
export interface DoctorPatientProfile {
  id: number; fullName: string; dob: string; gender: string | null; phone: string | null; address: string | null
  insuranceNo: string | null; bloodType: string | null; allergies: string | null; medicalHistory: string | null
}
export interface ScheduleInput { workDate: string; shiftStart: string; shiftEnd: string; slotMinutes: number }
export interface MedicalInput {
  weightKg: number | null; prescriptionType: string; symptoms: string; diagnosis: string; advice: string; followUpDate: string | null
  prescriptions: Array<{ drugName: string; dosage: string; quantity: number | null; unit: string | null; duration?: string; instruction?: string }>
}

const qs = (values: Record<string, string | number | undefined>) => {
  const params = new URLSearchParams()
  Object.entries(values).forEach(([key, value]) => { if (value !== undefined && value !== '') params.set(key, String(value)) })
  return params.toString()
}

export const doctorSelfService = {
  reviews: (token: string, page: number) => get<{ content: DoctorReview[]; totalElements: number; totalPages: number }>(`/doctor/reviews?page=${page}&size=10&sort=createdAt,desc&sort=id,desc`, token),
  appointments: (token: string, date: string, view: 'day' | 'week' = 'day', status?: string) => get<DoctorAppointment[]>(`/doctor/appointments?${qs({ date, view, status })}`, token),
  appointmentsRange: (token: string, from: string, to: string, status?: string) => get<DoctorAppointment[]>(`/doctor/appointments?${qs({ from, to, status })}`, token),
  confirm: (token: string, id: number) => post<DoctorAppointment>(`/doctor/appointments/${id}/confirm`, {}, token),
  reject: (token: string, id: number, reason: string) => post<DoctorAppointment>(`/doctor/appointments/${id}/reject`, { reason }, token),
  noShow: (token: string, id: number) => post<DoctorAppointment>(`/doctor/appointments/${id}/no-show`, {}, token),
  start: (token: string, id: number) => post<DoctorAppointment>(`/doctor/appointments/${id}/start`, {}, token),
  complete: (token: string, id: number) => post<DoctorAppointment>(`/doctor/appointments/${id}/complete`, {}, token),
  saveRecord: (token: string, id: number, input: MedicalInput) => put<DoctorMedicalRecord>(`/doctor/appointments/${id}/medical-record`, input, token),
  followUp: (token: string, id: number, slotId: number) => post<DoctorAppointment>(`/doctor/appointments/${id}/follow-up`, { slotId }, token),
  profile: (token: string) => get<DoctorProfile>('/doctor/me', token),
  updateProfile: (token: string, input: { specialtyId: number; experienceYears: number | null; bio: string; avatarUrl: string }) => put<DoctorProfile>('/doctor/me', input, token),
  specialties: (token: string) => get<DoctorSpecialty[]>('/specialties', token),
  schedules: (token: string, from?: string, to?: string) => get<WorkSchedule[]>(`/doctor/schedules${qs({ from, to }) ? `?${qs({ from, to })}` : ''}`, token),
  createSchedule: (token: string, input: ScheduleInput) => post<WorkSchedule>('/doctor/schedules', input, token),
  updateSchedule: (token: string, id: number, input: ScheduleInput) => put<WorkSchedule>(`/doctor/schedules/${id}`, input, token),
  deleteSchedule: (token: string, id: number) => del<void>(`/doctor/schedules/${id}`, token),
  dayOff: (token: string, workDate: string, note: string) => post<{ schedule: WorkSchedule; affectedAppointments: DoctorAppointment[] }>('/doctor/schedules/day-off', { workDate, note }, token),
  patientProfile: (token: string, id: number) => get<DoctorPatientProfile>(`/doctor/patients/${id}`, token),
  patientHistory: (token: string, id: number) => get<DoctorAppointment[]>(`/doctor/patients/${id}/appointments`, token),
  patientRecords: (token: string, id: number) => get<DoctorMedicalRecord[]>(`/doctor/patients/${id}/medical-records`, token),
  deleteAttachment: (token: string, id: number) => del<void>('/doctor/attachments/' + id, token),
  uploadAttachment: async (token: string, recordId: number, file: File) => {
    const form = new FormData(); form.append('file', file)
    const response = await fetch(`${import.meta.env.VITE_API_BASE_URL || '/api'}/doctor/medical-records/${recordId}/attachments`, {
      method: 'POST', credentials: 'include', headers: { Authorization: `Bearer ${token}` }, body: form,
    })
    const result = await response.json()
    if (!response.ok || !result.success) throw new Error(result.message || 'Không tải được tệp đính kèm.')
    return result.data as DoctorMedicalRecord['attachments'][number]
  },
}
