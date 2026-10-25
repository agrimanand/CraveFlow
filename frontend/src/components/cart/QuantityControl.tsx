import { motion, AnimatePresence } from 'framer-motion'
import { Minus, Plus } from 'lucide-react'
import { cn } from '@/utils'

interface QuantityControlProps {
  quantity: number
  onIncrease: () => void
  onDecrease: () => void
  size?: 'sm' | 'md'
  className?: string
}

export function QuantityControl({
  quantity,
  onIncrease,
  onDecrease,
  size = 'md',
  className,
}: QuantityControlProps) {
  const isSmall = size === 'sm'

  return (
    <div
      className={cn(
        'inline-flex items-center rounded-lg border border-primary-500 overflow-hidden',
        className
      )}
    >
      <button
        type="button"
        onClick={onDecrease}
        className={cn(
          'flex items-center justify-center text-primary-500 hover:bg-primary-50 dark:hover:bg-primary-950/20 transition-colors',
          isSmall ? 'w-7 h-7' : 'w-8 h-8'
        )}
        aria-label="Decrease quantity"
      >
        <Minus size={isSmall ? 12 : 14} />
      </button>

      <AnimatePresence mode="popLayout">
        <motion.span
          key={quantity}
          initial={{ y: -8, opacity: 0 }}
          animate={{ y: 0, opacity: 1 }}
          exit={{ y: 8, opacity: 0 }}
          transition={{ duration: 0.15 }}
          className={cn(
            'font-semibold text-primary-500 text-center select-none',
            isSmall ? 'w-6 text-xs' : 'w-8 text-sm'
          )}
        >
          {quantity}
        </motion.span>
      </AnimatePresence>

      <button
        type="button"
        onClick={onIncrease}
        className={cn(
          'flex items-center justify-center text-primary-500 hover:bg-primary-50 dark:hover:bg-primary-950/20 transition-colors',
          isSmall ? 'w-7 h-7' : 'w-8 h-8'
        )}
        aria-label="Increase quantity"
      >
        <Plus size={isSmall ? 12 : 14} />
      </button>
    </div>
  )
}
