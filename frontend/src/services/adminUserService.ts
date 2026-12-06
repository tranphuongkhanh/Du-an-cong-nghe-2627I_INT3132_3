import { get, patch, post, put } from './apiClient'

export interface AdminAccount {
  id: number
  email: string
  phone: string
  fullName: string
  role: 'PATIENT' | 'DOCTOR' | 'RECEPTIONIST' | 'ADMIN'
  status: 'ACTIVE' | 'PENDING_VERIFY' | 'LOCKED'
  emailVerified: boolean
  lastLoginAt?: string | null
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
  listAccounts: (accessToken: string, role: string, keyword = '', status = '') => {
    const params = new URLSearchParams()
    if (role) params.set('role', role)
    if (keyword.trim()) params.set('q', keyword.trim())
    if (status) params.set('status', status)
    return get<AdminAccount[]>(`/admin/users?${params.toString()}`, accessToken)
  },
  listReceptionists: (accessToken: string, keyword: string, status: string) => {
    return adminUserService.listAccounts(accessToken, 'RECEPTIONIST', keyword, status)
  },
  createStaff: (accessToken: string, input: StaffInput) =>
    post<AdminAccount>('/admin/staff', input, accessToken),
  setStatus: (accessToken: string, id: number, status: 'ACTIVE' | 'LOCKED') =>
    patch<AdminAccount>(`/admin/users/${id}/status`, { status }, accessToken),
  setRole: (accessToken: string, id: number, role: 'PATIENT' | 'RECEPTIONIST' | 'ADMIN') =>
    put<AdminAccount>(`/admin/users/${id}/role`, { role }, accessToken),
  resetPassword: (accessToken: string, id: number, newPassword: string) =>
    post<void>(`/admin/users/${id}/reset-password`, { newPassword }, accessToken),
}
