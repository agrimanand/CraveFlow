import { Outlet } from 'react-router-dom'
import { Navbar, Footer } from '@/components/layout'

export function MainLayout() {
  return (
    <>
      <Navbar />
      <main className="flex-1">
        <Outlet />
      </main>
      <Footer />
    </>
  )
}
