import { Link } from 'react-router-dom'
import { Home } from 'lucide-react'
import { Button } from '@/components/ui'
import { PageTransition } from '@/components/common'

export function NotFound() {
  return (
    <PageTransition>
      <div className="min-h-[calc(100dvh-8rem)] flex items-center justify-center px-4">
        <div className="text-center space-y-4">
          <p className="text-6xl font-bold text-primary-500">404</p>
          <h1 className="text-2xl font-bold text-[var(--text-primary)]">
            Page not found
          </h1>
          <p className="text-sm text-[var(--text-tertiary)] max-w-sm">
            The page you're looking for doesn't exist or has been moved.
          </p>
          <Link to="/">
            <Button variant="secondary" leftIcon={<Home size={16} />}>
              Back to Home
            </Button>
          </Link>
        </div>
      </div>
    </PageTransition>
  )
}
