import { del, get, post } from './apiClient'

export interface DoctorOption {
  doctorId: number
  doctorName: string
  slotId: number
  startTime: string
}

export type BookingSuggestion = Pick<DoctorOption, 'doctorId' | 'slotId' | 'startTime'> & {
  specialtyId: number
  profileId?: number
}

export interface Chat {
  conversationId: number
  version: number
  profileId?: number
  status: 'ASK' | 'INSUFFICIENT' | 'EMERGENCY' | 'RECOMMEND'
  followUpCount: number
  specialtyId?: number
  specialtyName?: string
  messages: { role: 'user' | 'assistant'; content: string }[]
  options: DoctorOption[]
}

export interface Summary { id: number; title: string; updatedAt: string }
export interface DemoProfile { id: number; name: string }
export interface Question { symptoms: string; requestId: string; conversationId?: number; version?: number; profileId?: number }

const chats = '/me/ai/conversations'
export const aiChatService = {
  profiles: (token: string) => get<DemoProfile[]>('/me/ai/profiles', token),
  send: (token: string, input: Question) => post<Chat>('/ai/specialty-advice', input, token),
  list: (token: string, page: number) => get<Summary[]>(chats + '?page=' + page, token),
  detail: (token: string, id: number) => get<Chat>(chats + '/' + id, token),
  remove: (token: string, id: number) => del(chats + '/' + id, token),
  availability: (token: string, id: number) => get<DoctorOption[]>(chats + '/' + id + '/availability', token),
}
