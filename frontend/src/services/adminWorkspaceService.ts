import { get, patch, post, put } from './apiClient'

export interface AdminPage<T> {
  content: T[]
  totalElements: number
  totalPages: number
  number: number
  size: number
}

export interface AdminAppointment {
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
}

export interface AdminAccount {
  id: number
  email: string
  phone: string
  fullName: string
  role: 'PATIENT' | 'DOCTOR' | 'RECEPTIONIST' | 'ADMIN'
  status: 'ACTIVE' | 'PENDING_VERIFY' | 'LOCKED'
  emailVerified: boolean
  lastLoginAt: string | null
  createdAt: string
}

export interface ClinicService {
  id: number
  specialtyId: number
  specialtyName: string
  name: string
  description: string | null
  price: number
  active: boolean
  createdAt: string
  updatedAt: string
}

export interface RefundRecord {
  id: number
  paymentId: number
  appointmentId: number
  patientName: string
  gateway: string
  paymentMethod: string
  paymentAmount: number
  refundAmount: number
  reason: string | null
  status: string
  processedBy: number | null
  gatewayRefundRef: string | null
  requestedAt: string
  refundedAt: string | null
}

export interface SystemConfig {
  configKey: string
  configValue: string
  description: string
  updatedBy: number | null
  updatedAt: string | null
}

export interface AdminAuditLog {
  id: number
  accountId: number | null
  action: string
  entity: string | null
  entityId: number | null
  patientProfileId: number | null
  ipAddress: string | null
  detail: string | null
  createdAt: string
}

export interface DayOffResult {
  schedule: { id: number; workDate: string; dayOff: boolean; note: string | null }
  affectedAppointments: AdminAppointment[]
}

function addParams(params: URLSearchParams, values: Record<string, string | number | undefined>) {
  Object.entries(values).forEach(([key, value]) => {
    if (value !== undefined && String(value).trim() !== '') params.set(key, String(value))
  })
  return params
}

export const adminWorkspaceService = {
  listAppointments: (token: string, filters: { doctorId?: string; specialtyId?: string; status?: string; from?: string; to?: string; page?: number; size?: number }) => {
    const params = addParams(new URLSearchParams(), { ...filters, page: filters.page ?? 0, size: filters.size ?? 20 })
    return get<AdminPage<AdminAppointment>>('/admin/appointments?' + params.toString(), token)
  },
  listPatients: (token: string, q: string, status: string) => {
    const params = addParams(new URLSearchParams({ role: 'PATIENT' }), { q: q.trim(), status })
    return get<AdminAccount[]>('/admin/users?' + params.toString(), token)
  },
  setAccountStatus: (token: string, id: number, status: 'ACTIVE' | 'LOCKED') =>
    patch<AdminAccount>('/admin/users/' + id + '/status', { status }, token),
  setAccountRole: (token: string, id: number, role: 'PATIENT' | 'RECEPTIONIST' | 'ADMIN') =>
    put<AdminAccount>('/admin/users/' + id + '/role', { role }, token),
  resetPassword: (token: string, id: number, newPassword: string) =>
    post<void>('/admin/users/' + id + '/reset-password', { newPassword }, token),
  listServices: (token: string, filters: { keyword?: string; specialtyId?: string; active?: string }) => {
    const params = addParams(new URLSearchParams(), filters)
    return get<ClinicService[]>('/admin/services' + (params.size ? '?' + params.toString() : ''), token)
  },
  createService: (token: string, input: { specialtyId: number; name: string; description: string; price: number; active: boolean }) =>
    post<ClinicService>('/admin/services', input, token),
  updateService: (token: string, id: number, input: { specialtyId: number; name: string; description: string; price: number; active: boolean }) =>
    put<ClinicService>('/admin/services/' + id, input, token),
  setServiceActive: (token: string, id: number, active: boolean) =>
    patch<ClinicService>('/admin/services/' + id, { active }, token),
  listRefunds: (token: string, status: string, page: number, size = 20) => {
    const params = addParams(new URLSearchParams(), { status, page, size })
    return get<AdminPage<RefundRecord>>('/admin/refunds?' + params.toString(), token)
  },
  listConfigs: (token: string) => get<SystemConfig[]>('/admin/config', token),
  updateConfig: (token: string, key: string, configValue: string) =>
    put<SystemConfig>('/admin/config/' + encodeURIComponent(key), { configValue }, token),
  listAuditLogs: (token: string, filters: { accountId?: string; patientProfileId?: string; action?: string; from?: string; to?: string; page?: number; size?: number }) => {
    const params = addParams(new URLSearchParams(), { ...filters, page: filters.page ?? 0, size: filters.size ?? 20, sort: 'createdAt,desc' })
    return get<AdminPage<AdminAuditLog>>('/admin/audit-logs?' + params.toString(), token)
  },
  markDoctorDayOff: (token: string, doctorId: number, workDate: string, note: string) =>
    post<DayOffResult>('/admin/doctors/' + doctorId + '/day-off', { workDate, note }, token),
}
