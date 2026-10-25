import type { HTMLAttributes } from 'react'
import { cn } from '@/utils'
import type { BadgeVariant, BadgeSize } from '@/types'

interface BadgeProps extends HTMLAttributes<HTMLSpanElement> {
  variant?: BadgeVariant
  size?: BadgeSize
}

const variantStyles: Record<BadgeVariant, string> = {
  default: 'bg-[var(--surface-tertiary)] text-[var(--text-secondary)]',
  primary: 'bg-primary-100 text-primary-700 dark:bg-primary-950/30 dark:text-primary-400',
  success: 'bg-success-100 text-success-700 dark:bg-success-500/10 dark:text-success-500',
  warning: 'bg-warning-100 text-warning-700 dark:bg-warning-500/10 dark:text-warning-500',
  error: 'bg-error-100 text-error-700 dark:bg-error-500/10 dark:text-error-500',
  info: 'bg-info-100 text-info-600 dark:bg-info-500/10 dark:text-info-500',
}

const sizeStyles: Record<BadgeSize, string> = {
  sm: 'px-2 py-0.5 text-xs',
  md: 'px-2.5 py-1 text-xs',
}

export function Badge({
  className,
  variant = 'default',
  size = 'md',
  children,
  ...props
}: BadgeProps) {
  return (
    <span
      className={cn(
        'inline-flex items-center font-medium rounded-full whitespace-nowrap',
        variantStyles[variant],
        sizeStyles[size],
        className
      )}
      {...props}
    >
      {children}
    </span>
  )
}
