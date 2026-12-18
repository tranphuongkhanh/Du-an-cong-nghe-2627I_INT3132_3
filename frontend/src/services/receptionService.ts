import { get, post, put } from './apiClient'

export interface ReceptionAppointment {
  id: number
  profileId: number
  patientName: string
  doctorId: number
  doctorName: string
  serviceId: number
  serviceName: string
  slotId: number
  startTime: string
  endTime: string
  status: string
  reason: string | null
  fee: number
  createdAt: string
  queueNumber?: number | null
}

export interface ReceptionPatient {
  id: number
  accountId: number | null
  relationship: string
  fullName: string
  dob: string
  gender: 'MALE' | 'FEMALE' | 'OTHER' | null
  phone: string | null
  address: string | null
  idNumber: string | null
  insuranceNo: string | null
  createdAt: string
  updatedAt: string
}

export interface ReceptionDoctor {
  id: number
  fullName: string
  specialtyId: number
  specialtyName: string
  active: boolean
}

export interface ReceptionSpecialty { id: number; name: string; description: string | null; active: boolean }
export interface ReceptionService { id: number; specialtyId: number; specialtyName: string; name: string; description: string | null; price: number; active: boolean }
export interface ReceptionSlot { id: number; doctorId: number; doctorName: string; specialtyName: string; startTime: string; endTime: string; status: string }

function queryString(values: Record<string, string | number | undefined>) {
  const params = new URLSearchParams()
  Object.entries(values).forEach(([key, value]) => { if (value !== undefined && String(value).trim()) params.set(key, String(value)) })
  return params.toString()
}

function dateForSlotQuery(value: string) {
  if (!value) return ''
  const [year, month, day] = value.split('-')
  return day + '-' + month + '-' + year
}

export const receptionService = {
  listAppointments: (token: string, filters: { doctorId?: string; specialtyId?: string; date?: string; status?: string; q?: string }) =>
    get<ReceptionAppointment[]>('/reception/appointments?' + queryString(filters), token),
  createAppointment: (token: string, data: { patientProfileId: number; slotId: number; serviceId: number; reason: string }) =>
    post<ReceptionAppointment>('/reception/appointments', data, token),
  confirmAppointment: (token: string, id: number) => post<ReceptionAppointment>('/reception/appointments/' + id + '/confirm', {}, token),
  rejectAppointment: (token: string, id: number, reason: string) => post<ReceptionAppointment>('/reception/appointments/' + id + '/reject', { reason }, token),
  cancelAppointment: (token: string, id: number, reason: string) => post<ReceptionAppointment>('/reception/appointments/' + id + '/cancel', { reason }, token),
  rescheduleAppointment: (token: string, id: number, slotId: number) => post<ReceptionAppointment>('/reception/appointments/' + id + '/reschedule', { slotId }, token),
  receiveCash: (token: string, id: number) => post<ReceptionAppointment>('/reception/appointments/' + id + '/payments/cash', {}, token),
  checkIn: (token: string, id: number) => post<ReceptionAppointment>('/reception/appointments/' + id + '/check-in', {}, token),
  markNoShow: (token: string, id: number) => post<ReceptionAppointment>('/reception/appointments/' + id + '/no-show', {}, token),
  listQueue: (token: string, doctorId: string, date: string) => get<ReceptionAppointment[]>('/reception/queue?' + queryString({ doctorId, date }), token),
  listAffected: (token: string, doctorId: number, date: string) => get<ReceptionAppointment[]>('/reception/doctors/' + doctorId + '/affected-appointments?' + queryString({ date }), token),
  reassignAppointment: (token: string, id: number, newDoctorId: number, newSlotId: number) => post<ReceptionAppointment>('/reception/appointments/' + id + '/reassign', { newDoctorId, newSlotId }, token),
  listPatients: (token: string, q: string) => get<ReceptionPatient[]>('/reception/patients?' + queryString({ q }), token),
  getPatient: (token: string, id: number) => get<ReceptionPatient>('/reception/patients/' + id, token),
  createPatient: (token: string, input: Omit<ReceptionPatient, 'id' | 'accountId' | 'relationship' | 'createdAt' | 'updatedAt'>) => post<ReceptionPatient>('/reception/patients', input, token),
  updatePatient: (token: string, id: number, input: Omit<ReceptionPatient, 'id' | 'accountId' | 'relationship' | 'createdAt' | 'updatedAt'>) => put<ReceptionPatient>('/reception/patients/' + id, input, token),
  listDoctors: (token: string, specialtyId = '') => get<{ content: ReceptionDoctor[] }>('/doctors?' + queryString({ specialtyId, page: 0, size: 100 }), token),
  listSpecialties: (token: string) => get<ReceptionSpecialty[]>('/specialties', token),
  listServices: (token: string, specialtyId = '') => get<ReceptionService[]>('/services?' + queryString({ specialtyId }), token),
  listSlots: (token: string, doctorId: number, from: string, to: string) => get<ReceptionSlot[]>('/doctors/' + doctorId + '/slots?' + queryString({ from: dateForSlotQuery(from), to: dateForSlotQuery(to) }), token),
}
