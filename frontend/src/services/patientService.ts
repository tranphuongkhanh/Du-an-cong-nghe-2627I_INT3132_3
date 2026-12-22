import { del, download, get, patch, post, put } from './apiClient'

export interface PageData<T> { content: T[]; totalElements: number; totalPages: number; number: number; size: number }
export interface PatientProfile {
  id: number; accountId: number; relationship: string; fullName: string; dob: string; gender: string | null
  phone: string | null; address: string | null; idNumber: string | null; insuranceNo: string | null
  bloodType: string | null; allergies: string | null; medicalHistory: string | null
}
export interface Appointment {
  id: number; profileId: number; patientName: string; doctorId: number; doctorName: string; serviceId: number
  serviceName: string; slotId: number; startTime: string; endTime: string; status: string; reason: string | null
  fee: number; queueNumber: number | null; createdAt: string; reviewed: boolean
  cancelUntil?: string | null; rescheduleUntil?: string | null
  holdExpiresAt?: string | null; paymentTimedOut?: boolean
}
export interface Specialty { id: number; name: string; description: string | null; active: boolean }
export interface Doctor { id: number; fullName: string; specialtyId: number; specialtyName: string; experienceYears: number | null; bio: string | null; avatarUrl: string | null; ratingAvg: number | null; ratingCount: number | null }
export interface ClinicService { id: number; specialtyId: number; specialtyName: string; name: string; description: string | null; price: number; active: boolean }
export interface TimeSlot { id: number; doctorId: number; doctorName: string; specialtyName: string; startTime: string; endTime: string; status: string }
export interface BookingLookup { specialtyId: number; doctorId: number; visitDate: string }
export interface MedicalRecord {
  id: number; appointmentId: number; patientProfileId: number; doctorId: number; patientName: string; symptoms: string | null
  weightKg: number | null; prescriptionCode: string | null; diagnosis: string | null; advice: string | null; followUpDate: string | null; createdAt: string
  prescriptions: Array<{ drugName: string; dosage: string; quantity: number | null; unit: string | null; duration: string; instruction: string }>
  attachments: Array<{ id: number; fileName: string; fileType: string; fileSize: number }>
}
export interface PatientNotification { id: number; appointmentId: number | null; type: string; title: string; content: string; read: boolean; createdAt: string; sentAt: string | null }
export interface Payment { id: number; appointmentId: number; amount: number; method: string; gateway: string; status: string; txnRef: string | null; paidAt: string | null; createdAt: string }
export interface ReviewInput { rating: number; comment?: string }
export interface ProfileInput { relationship: string; fullName: string; dob: string; gender: string | null; phone: string; address: string; idNumber: string; insuranceNo: string; bloodType: string; allergies: string; medicalHistory: string }

const qs = (values: Record<string, string | number | undefined>) => {
  const params = new URLSearchParams()
  Object.entries(values).forEach(([key, value]) => { if (value !== undefined && value !== '') params.set(key, String(value)) })
  const query = params.toString()
  return query ? `?${query}` : ''
}

export const patientService = {
  doctor: (token: string, id: number) => get<Doctor>('/doctors/' + id, token),
  account: (token: string) => get<Record<string, unknown>>('/me', token),
  updateAccount: (token: string, input: { fullName: string; email: string; phone: string }) => patch<Record<string, unknown>>('/me', input, token),
  changePassword: (token: string, input: { oldPassword: string; newPassword: string }) => post<void>('/auth/change-password', input, token),
  profiles: (token: string) => get<PatientProfile[]>('/me/profiles', token),
  createProfile: (token: string, input: ProfileInput) => post<PatientProfile>('/me/profiles', input, token),
  updateProfile: (token: string, id: number, input: ProfileInput) => put<PatientProfile>(`/me/profiles/${id}`, input, token),
  deleteProfile: (token: string, id: number) => del<void>(`/me/profiles/${id}`, token),
  appointments: (token: string, filters: { status?: string; profileId?: number } = {}) => get<Appointment[]>(`/me/appointments${qs(filters)}`, token),
  createAppointment: (token: string, input: { profileId: number; slotId: number; serviceId: number; reason: string }) => post<Appointment>('/appointments', input, token),
  cancelAppointment: (token: string, id: number, reason: string) => post<Appointment>(`/appointments/${id}/cancel`, { reason }, token),
  rescheduleAppointment: (token: string, id: number, slotId: number) => post<Appointment>(`/appointments/${id}/reschedule`, { slotId }, token),
  specialties: (token: string) => get<Specialty[]>('/specialties', token),
  doctors: (token: string, specialtyId?: number) => get<PageData<Doctor>>(`/doctors${qs({ specialtyId, page: 0, size: 30 })}`, token),
  services: (token: string, specialtyId?: number) => get<ClinicService[]>(`/services${qs({ specialtyId })}`, token),
  slots: (token: string, doctorId: number, from: string, to: string) => get<TimeSlot[]>(`/doctors/${doctorId}/slots${qs({ from, to })}`, token),
  medicalRecords: (token: string, profileId?: number) => get<MedicalRecord[]>(`/me/medical-records${qs({ profileId })}`, token),
  downloadFile: (token: string, path: string) => download(path, token),
  notifications: (token: string, page = 0, unread = false) => get<PageData<PatientNotification>>(`/me/notifications${qs({ page, size: 20, unread: unread ? 'true' : undefined })}`, token),
  unreadCount: (token: string) => get<number>('/me/notifications/unread-count', token),
  markRead: (token: string, id: number) => post<PatientNotification>(`/me/notifications/${id}/read`, {}, token),
  markAllRead: (token: string) => post<number>('/me/notifications/read-all', {}, token),
  payments: (token: string) => get<Payment[]>('/me/payments', token),
  createPayment: (token: string, appointmentId: number) => post<{ paymentId: number; appointmentId: number; amount: number; paymentUrl: string; checkoutFields: Record<string, string>; expiresAt: string }>(`/appointments/${appointmentId}/payments`, {}, token),
  payment: (token: string, id: number) => get<Payment>(`/payments/${id}`, token),
  review: (token: string, appointmentId: number, input: ReviewInput) => post<void>(`/appointments/${appointmentId}/review`, input, token),
}
