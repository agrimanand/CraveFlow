import React from 'react'
import { Navigate, useLocation, Link } from 'react-router-dom'
import { useAuth } from '@/context/AuthContext'
import { ShieldAlert } from 'lucide-react'
import { Button } from '@/components/ui'
import { PageTransition } from './PageTransition'

interface ProtectedRouteProps {
  children: React.ReactNode
  allowedRoles?: string[]
}

export function ProtectedRoute({ children, allowedRoles }: ProtectedRouteProps) {
  const { user, token } = useAuth()
  const location = useLocation()

  if (!token || !user) {
    // Preserve requested path for seamless redirect after login
    return <Navigate to="/login" state={{ from: location }} replace />
  }

  if (allowedRoles && allowedRoles.length > 0 && !allowedRoles.includes(user.role)) {
    return (
      <PageTransition>
        <div className="max-w-md mx-auto px-4 py-20 text-center">
          <div className="w-16 h-16 mx-auto mb-4 rounded-2xl bg-error-50 dark:bg-error-500/10 flex items-center justify-center text-error-500">
            <ShieldAlert size={32} />
          </div>
          <h2 className="text-xl font-bold text-[var(--text-primary)] mb-2">Access Denied</h2>
          <p className="text-sm text-[var(--text-tertiary)] mb-6">
            Your account ({user.role}) does not have permission to access this area.
          </p>
          <div className="flex gap-3 justify-center">
            <Link to="/">
              <Button variant="outline">Back to Home</Button>
            </Link>
            <Link to="/profile">
              <Button>My Profile</Button>
            </Link>
          </div>
        </div>
      </PageTransition>
    )
  }

  return <>{children}</>
}
