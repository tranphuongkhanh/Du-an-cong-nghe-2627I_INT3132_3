import { useContext } from 'react'
import { AuthContext } from '../context/AuthContext'

export function useAuthSession() {
  const context = useContext(AuthContext)
  if (!context) throw new Error('useAuthSession phải được dùng bên trong AuthProvider.')
  return context
}
