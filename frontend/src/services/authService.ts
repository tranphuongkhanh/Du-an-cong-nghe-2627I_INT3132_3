import { post } from './apiClient'

export interface Account {
  id: number
  email: string
  phone: string
  fullName: string
  role: 'PATIENT' | 'DOCTOR' | 'RECEPTIONIST' | 'ADMIN'
  status: string
  emailVerified: boolean
}

export interface AuthData {
  accessToken: string
  tokenType: string
  expiresInMs: number
  user: Account
}

export const authService = {
  login: (identifier: string, password: string) =>
    post<AuthData>('/auth/login', { identifier, password }),
  refresh: () => post<AuthData>('/auth/refresh'),
  register: (input: { email: string; phone: string; fullName: string; password: string }) =>
    post<void>('/auth/register', input),
  resendVerification: (email: string) => post<void>('/auth/resend-verification', { email }),
  verifyEmail: (token: string) => post<void>('/auth/verify-email', { token }),
  logoutAll: (token: string) => post<void>('/auth/logout-all', {}, token),
  logout: () => post<void>('/auth/logout'),
  forgotPassword: (email: string) => post<void>('/auth/forgot-password', { email }),
  resetPassword: (token: string, newPassword: string) =>
    post<void>('/auth/reset-password', { token, newPassword }),
}
