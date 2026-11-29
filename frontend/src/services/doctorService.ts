import { get, post, put } from './apiClient'

export interface Doctor {
  id: number
  accountId: number
  fullName: string
  email: string
  phone: string
  specialtyId: number
  specialtyName: string
  experienceYears: number | null
  bio: string | null
  avatarUrl: string | null
  ratingAvg: number | null
  ratingCount: number | null
  active: boolean
  createdAt: string
}

export interface DoctorInput {
  fullName: string
  email: string
  phone: string
  password: string
  specialtyId: number
  experienceYears: number | null
  bio: string
  avatarUrl?: string
  active: boolean
}

export interface DoctorUpdateInput extends Omit<DoctorInput, 'email' | 'password'> {}

export interface DoctorPage {
  content: Doctor[]
  totalElements: number
  totalPages: number
  number: number
  size: number
  first: boolean
  last: boolean
}

export const doctorService = {
  list: (accessToken: string, keyword: string, active: string, specialtyId: string, page: number, size: number) => {
    const params = new URLSearchParams({ page: String(page), size: String(size) })
    if (keyword.trim()) params.set('keyword', keyword.trim())
    if (active) params.set('active', active)
    if (specialtyId) params.set('specialtyId', specialtyId)
    const query = params.toString()
    return get<DoctorPage>(`/admin/doctors?${params.toString()}`, accessToken)
  },
  create: (accessToken: string, input: DoctorInput) =>
    post<Doctor>('/admin/doctors', input, accessToken),
  update: (accessToken: string, id: number, input: DoctorUpdateInput) =>
    put<Doctor>(`/admin/doctors/${id}`, input, accessToken),
}
