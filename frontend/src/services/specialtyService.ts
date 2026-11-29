import { get, patch, post, put } from './apiClient'

export interface Specialty {
  id: number
  name: string
  description: string | null
  active: boolean
  createdAt: string
}

export interface SpecialtyInput {
  name: string
  description: string
  active: boolean
}

export const specialtyService = {
  list: (accessToken: string, keyword: string, active: string) => {
    const params = new URLSearchParams()
    if (keyword.trim()) params.set('keyword', keyword.trim())
    if (active) params.set('active', active)
    const query = params.toString()
    return get<Specialty[]>(`/admin/specialties${query ? `?${query}` : ''}`, accessToken)
  },
  create: (accessToken: string, input: SpecialtyInput) =>
    post<Specialty>('/admin/specialties', input, accessToken),
  update: (accessToken: string, id: number, input: SpecialtyInput) =>
    put<Specialty>(`/admin/specialties/${id}`, input, accessToken),
  setActive: (accessToken: string, id: number, active: boolean) =>
    patch<Specialty>(`/admin/specialties/${id}`, { active }, accessToken),
}
