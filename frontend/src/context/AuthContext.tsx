import { createContext, useCallback, useEffect, useMemo, useRef, useState } from 'react'
import type { ReactNode } from 'react'
import { authService } from '../services/authService'
import type { AuthData } from '../services/authService'

const LOGOUT_MARKER = 'clinic.auth.logged-out'

interface AuthContextValue {
  session: AuthData | null
  ready: boolean
  login: (identifier: string, password: string) => Promise<AuthData>
  logout: () => Promise<void>
}

export const AuthContext = createContext<AuthContextValue | null>(null)

export function AuthProvider({ children }: { children: ReactNode }) {
  const [session, setSession] = useState<AuthData | null>(null)
  const [ready, setReady] = useState(false)
  const refreshStarted = useRef(false)

  useEffect(() => {
    if (refreshStarted.current) return
    refreshStarted.current = true
    if (localStorage.getItem(LOGOUT_MARKER) === '1') {
      setReady(true)
      return
    }
    authService.refresh()
      .then((response) => {
        if (response.data) setSession(response.data)
      })
      .catch(() => undefined)
      .finally(() => setReady(true))
  }, [])

  const login = useCallback(async (identifier: string, password: string) => {
    const response = await authService.login(identifier, password)
    if (!response.data) throw new Error('Máy chủ không trả về thông tin phiên đăng nhập.')
    localStorage.removeItem(LOGOUT_MARKER)
    setSession(response.data)
    return response.data
  }, [])

  const logout = useCallback(async () => {
    localStorage.setItem(LOGOUT_MARKER, '1')
    try {
      await authService.logout()
    } catch {
      // A failed server request must not keep an expired local session active.
    } finally {
      setSession(null)
    }
  }, [])

  const value = useMemo(() => ({ session, ready, login, logout }), [session, ready, login, logout])
  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>
}
