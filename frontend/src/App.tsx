import AppRoutes from './routes/AppRoutes'
import { lazy, Suspense } from 'react'
import { useAuthSession } from './hooks/useAuthSession'

const AiChatWidget = lazy(() => import('./components/patient/AiChatWidget'))

export default function App() {
  const { session } = useAuthSession()
  return <>
    <AppRoutes />
    {session?.user.role === 'PATIENT' && <Suspense fallback={null}>
      <AiChatWidget key={session.user.id} token={session.accessToken} />
    </Suspense>}
  </>
}
