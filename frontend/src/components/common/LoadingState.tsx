import { cn } from '@/utils'

interface LoadingStateProps {
  message?: string
  className?: string
  size?: 'sm' | 'md' | 'lg'
}

const sizeStyles = {
  sm: 'w-5 h-5',
  md: 'w-8 h-8',
  lg: 'w-12 h-12',
}

export function LoadingState({
  message = 'Loading...',
  className,
  size = 'md',
}: LoadingStateProps) {
  return (
    <div
      className={cn(
        'flex flex-col items-center justify-center gap-4 py-16',
        className
      )}
      role="status"
      aria-label={message}
    >
      <div
        className={cn(
          'rounded-full border-2 border-[var(--border-primary)] border-t-primary-500 animate-spin',
          sizeStyles[size]
        )}
      />
      <p className="text-sm text-[var(--text-tertiary)]">{message}</p>
    </div>
  )
}
