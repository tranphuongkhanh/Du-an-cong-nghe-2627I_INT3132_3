import type { ReactNode } from 'react'
import BrandMark from '../components/BrandMark'
import { ROUTES } from '../constants/routes'

export default function AuthLayout({ children, wide = false }: { children: ReactNode; wide?: boolean }) {
  return (
    <main className="auth-page">
      <div className="ambient ambient-one" aria-hidden="true" />
      <div className="ambient ambient-two" aria-hidden="true" />
      <header className="page-header">
        <BrandMark to={ROUTES.PUBLIC_HOME} />
      </header>
      <section className={`auth-card${wide ? ' auth-card-wide' : ''}`}>
        {children}
      </section>
    </main>
  )
}
