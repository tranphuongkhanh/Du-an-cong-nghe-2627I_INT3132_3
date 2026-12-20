export interface ApiResponse<T> {
  success: boolean
  message: string
  data?: T
  errors?: Record<string, string> | string
}

export interface ApiError extends Error {
  fieldErrors?: Record<string, string>
}

const API_BASE_URL = import.meta.env.VITE_API_BASE_URL || '/api'

async function send<T>(method: string, path: string, body?: unknown, accessToken?: string): Promise<ApiResponse<T>> {
  let response: Response
  const headers: Record<string, string> = { Accept: 'application/json' }
  if (body !== undefined) headers['Content-Type'] = 'application/json'
  if (accessToken) headers.Authorization = `Bearer ${accessToken}`

  try {
    response = await fetch(`${API_BASE_URL}${path}`, {
      method,
      credentials: 'include',
      headers,
      body: body === undefined ? undefined : JSON.stringify(body),
    })
  } catch {
    throw new Error('Không thể kết nối máy chủ. Vui lòng kiểm tra backend và thử lại.')
  }

  const payload = (await response.json().catch(() => null)) as ApiResponse<T> | null
  if (!response.ok || !payload?.success) {
    const error = new Error(payload?.message || 'Đã xảy ra lỗi. Vui lòng thử lại.') as ApiError
    if (payload?.errors && typeof payload.errors === 'object') {
      error.fieldErrors = payload.errors
    }
    throw error
  }

  return payload
}

export const get = <T,>(path: string, accessToken?: string) => send<T>('GET', path, undefined, accessToken)
export const post = <T,>(path: string, body?: unknown, accessToken?: string) => send<T>('POST', path, body, accessToken)
export const put = <T,>(path: string, body: unknown, accessToken: string) => send<T>('PUT', path, body, accessToken)
export const patch = <T,>(path: string, body: unknown, accessToken: string) => send<T>('PATCH', path, body, accessToken)
export const del = <T,>(path: string, accessToken: string) => send<T>('DELETE', path, undefined, accessToken)

export async function download(path: string, accessToken: string) {
  const response = await fetch(`${API_BASE_URL}${path}`, {
    method: 'GET',
    credentials: 'include',
    headers: { Accept: '*/*', Authorization: `Bearer ${accessToken}` },
  })
  if (!response.ok) {
    const payload = await response.json().catch(() => null) as ApiResponse<unknown> | null
    throw new Error(payload?.message || 'Không thể tải tệp. Vui lòng thử lại.')
  }
  return { blob: await response.blob(), disposition: response.headers.get('Content-Disposition') || '' }
}
