import { AlertTriangle } from 'lucide-react'
import { Button } from '@/components/ui'
import { cn } from '@/utils'

interface ErrorStateProps {
  title?: string
  message?: string
  onRetry?: () => void
  className?: string
}

export function ErrorState({
  title = 'Something went wrong',
  message = 'An unexpected error occurred. Please try again.',
  onRetry,
  className,
}: ErrorStateProps) {
  return (
    <div
      className={cn(
        'flex flex-col items-center justify-center text-center gap-4 py-16 px-4',
        className
      )}
      role="alert"
    >
      <div className="w-16 h-16 rounded-2xl bg-error-50 dark:bg-error-500/10 flex items-center justify-center">
        <AlertTriangle size={28} className="text-error-500" />
      </div>
      <div className="space-y-1.5">
        <h3 className="text-lg font-semibold text-[var(--text-primary)]">
          {title}
        </h3>
        <p className="text-sm text-[var(--text-tertiary)] max-w-sm">{message}</p>
      </div>
      {onRetry && (
        <Button variant="secondary" size="sm" onClick={onRetry}>
          Try Again
        </Button>
      )}
    </div>
  )
}
