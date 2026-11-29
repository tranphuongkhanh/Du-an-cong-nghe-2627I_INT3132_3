import type { ApiError } from '../services/apiClient'

export function getFieldErrors(error: unknown): Record<string, string> {
  return (error as ApiError)?.fieldErrors ?? {}
}

export function getErrorMessage(error: unknown): string {
  return error instanceof Error ? error.message : 'Đã xảy ra lỗi. Vui lòng thử lại.'
}
