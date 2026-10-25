import { cn } from '@/utils'

interface SkeletonProps {
  className?: string
  variant?: 'rectangular' | 'circular' | 'text'
  width?: string | number
  height?: string | number
}

export function Skeleton({
  className,
  variant = 'rectangular',
  width,
  height,
}: SkeletonProps) {
  return (
    <div
      className={cn(
        'animate-pulse bg-[var(--interactive-hover)]',
        variant === 'circular' && 'rounded-full',
        variant === 'rectangular' && 'rounded-xl',
        variant === 'text' && 'rounded-md h-4',
        className
      )}
      style={{ width, height }}
      aria-hidden="true"
    />
  )
}

/** Pre-composed skeleton for card layouts */
export function CardSkeleton({ className }: { className?: string }) {
  return (
    <div
      className={cn(
        'rounded-2xl border border-[var(--border-primary)] bg-[var(--surface-elevated)] p-5 space-y-4',
        className
      )}
    >
      <Skeleton variant="rectangular" className="w-full h-40" />
      <Skeleton variant="text" className="w-3/4" />
      <Skeleton variant="text" className="w-1/2" />
      <div className="flex items-center gap-3 pt-2">
        <Skeleton variant="circular" className="w-8 h-8" />
        <Skeleton variant="text" className="w-24" />
      </div>
    </div>
  )
}
