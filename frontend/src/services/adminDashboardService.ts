import { get } from './apiClient'

export interface AdminDashboardData {
  from: string
  to: string
  summary: {
    totalAppointments: number
    cancelledAppointments: number
    noShowAppointments: number
    cancellationRate: number
    noShowRate: number
  }
  appointmentsByStatus: Array<{ status: string; count: number }>
  appointmentsBySpecialty: Array<{ specialtyId: number; specialtyName: string; count: number }>
  revenue: {
    gross: number
    refunded: number
    net: number
  }
}

export interface AdminAppointment {
  id: number
  patientName: string
  doctorName: string
  serviceName: string
  startTime: string
  endTime: string
  status: string
  fee: number
}

interface PageData<T> {
  content: T[]
  totalElements: number
  number: number
  size: number
}

export const adminDashboardService = {
  getSummary: (accessToken: string, from: string, to: string) => {
    const query = new URLSearchParams({ from, to })
    return get<AdminDashboardData>(`/admin/dashboard?${query.toString()}`, accessToken)
  },
  getRecentAppointments: (accessToken: string, from: string, to: string) => {
    const fromInstant = new Date(`${from}T00:00:00+07:00`).toISOString()
    const toInstant = new Date(`${to}T23:59:59.999+07:00`).toISOString()
    const query = new URLSearchParams({ from: fromInstant, to: toInstant, page: '0', size: '6' })
    return get<PageData<AdminAppointment>>(`/admin/appointments?${query.toString()}`, accessToken)
  },
}
