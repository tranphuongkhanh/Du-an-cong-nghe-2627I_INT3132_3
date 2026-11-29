import { get, patch, post } from './apiClient'

export interface AdminAccount {
  id: number
  email: string
  phone: string
  fullName: string
  role: 'PATIENT' | 'DOCTOR' | 'RECEPTIONIST' | 'ADMIN'
  status: 'ACTIVE' | 'PENDING_VERIFY' | 'LOCKED'
  emailVerified: boolean
  createdAt: string
}

export interface StaffInput {
  email: string
  phone: string
  password: string
  fullName: string
  role: 'RECEPTIONIST'
  status: 'ACTIVE'
}

export const adminUserService = {
  listReceptionists: (accessToken: string, keyword: string, status: string) => {
    const params = new URLSearchParams({ role: 'RECEPTIONIST' })
    if (keyword.trim()) params.set('q', keyword.trim())
    if (status) params.set('status', status)
    return get<AdminAccount[]>(`/admin/users?${params.toString()}`, accessToken)
  },
  createStaff: (accessToken: string, input: StaffInput) =>
    post<AdminAccount>('/admin/staff', input, accessToken),
  setStatus: (accessToken: string, id: number, status: 'ACTIVE' | 'LOCKED') =>
    patch<AdminAccount>(`/admin/users/${id}/status`, { status }, accessToken),
}
