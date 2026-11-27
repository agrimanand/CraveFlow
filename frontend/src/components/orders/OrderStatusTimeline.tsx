import { Check, Clock, ChefHat, Package, Bike, CheckCircle2, XCircle } from 'lucide-react'
import { motion } from 'framer-motion'
import { cn } from '@/utils'
import type { OrderStatus } from '@/types'

interface OrderStatusTimelineProps {
  status: OrderStatus
  placedAt?: string
  updatedAt?: string
  estimatedDeliveryMin?: number
  estimatedDeliveryMax?: number
}

const STAGES: { key: OrderStatus; label: string; description: string; icon: React.ComponentType<{ size?: number; className?: string }> }[] = [
  {
    key: 'PLACED',
    label: 'Order Placed',
    description: 'Received & awaiting restaurant confirmation',
    icon: Clock,
  },
  {
    key: 'CONFIRMED',
    label: 'Order Confirmed',
    description: 'Restaurant has accepted your order',
    icon: Check,
  },
  {
    key: 'PREPARING',
    label: 'Preparing Food',
    description: 'Chef is cooking your fresh meal in the kitchen',
    icon: ChefHat,
  },
  {
    key: 'READY_FOR_PICKUP',
    label: 'Ready for Pickup',
    description: 'Food is packed and waiting for delivery partner',
    icon: Package,
  },
  {
    key: 'OUT_FOR_DELIVERY',
    label: 'Out for Delivery',
    description: 'Delivery partner is en route to your doorstep',
    icon: Bike,
  },
  {
    key: 'DELIVERED',
    label: 'Delivered',
    description: 'Order handed over. Enjoy your delicious food!',
    icon: CheckCircle2,
  },
]

const STATUS_ORDER: Record<OrderStatus, number> = {
  PLACED: 0,
  CONFIRMED: 1,
  PREPARING: 2,
  READY_FOR_PICKUP: 3,
  PICKED_UP: 3,
  OUT_FOR_DELIVERY: 4,
  DELIVERED: 5,
  CANCELLED: -1,
}

export function OrderStatusTimeline({
  status,
  placedAt,
  updatedAt,
  estimatedDeliveryMin = 25,
  estimatedDeliveryMax = 35,
}: OrderStatusTimelineProps) {
  if (status === 'CANCELLED') {
    return (
      <div className="p-6 rounded-2xl border border-red-200 dark:border-red-900/40 bg-red-50 dark:bg-red-950/20 text-center space-y-3">
        <div className="w-12 h-12 rounded-full bg-red-100 dark:bg-red-900/40 text-red-600 dark:text-red-400 flex items-center justify-center mx-auto">
          <XCircle size={28} />
        </div>
        <h3 className="text-lg font-bold text-red-700 dark:text-red-400">Order Cancelled</h3>
        <p className="text-sm text-red-600/80 dark:text-red-400/80 max-w-md mx-auto">
          This order was cancelled. If amount was deducted, a refund will be processed back to your original payment method.
        </p>
      </div>
    )
  }

  const currentIndex = STATUS_ORDER[status] ?? 0
  const progressPercent = Math.min(100, Math.max(0, (currentIndex / (STAGES.length - 1)) * 100))

  return (
    <div className="p-6 sm:p-8 rounded-2xl border border-[var(--border-primary)] bg-[var(--surface-elevated)] space-y-6">
      {/* Header with ETA */}
      <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-3 pb-5 border-b border-[var(--border-secondary)]">
        <div>
          <span className="text-xs font-semibold uppercase tracking-wider text-primary-600 dark:text-primary-400">
            Live Order Status
          </span>
          <h2 className="text-xl sm:text-2xl font-bold text-[var(--text-primary)] mt-0.5">
            {STAGES[currentIndex]?.label || status}
          </h2>
          <div className="flex items-center gap-2 mt-0.5 flex-wrap">
            <p className="text-xs sm:text-sm text-[var(--text-secondary)]">
              {STAGES[currentIndex]?.description}
            </p>
            {placedAt && (
              <span className="text-xs text-[var(--text-muted)] font-mono">
                • Placed at {new Date(placedAt).toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' })}
                {updatedAt && status !== 'PLACED' && ` • Updated at ${new Date(updatedAt).toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' })}`}
              </span>
            )}
          </div>
        </div>

        {status !== 'DELIVERED' && (
          <div className="flex items-center gap-2.5 px-4 py-2.5 rounded-xl bg-primary-50 dark:bg-primary-950/30 border border-primary-200 dark:border-primary-800/40 self-start sm:self-auto">
            <Clock size={18} className="text-primary-600 dark:text-primary-400" />
            <div>
              <p className="text-[11px] font-medium text-primary-600 dark:text-primary-400 uppercase tracking-wider">Estimated Time</p>
              <p className="text-sm font-bold text-[var(--text-primary)]">
                {estimatedDeliveryMin}–{estimatedDeliveryMax} mins
              </p>
            </div>
          </div>
        )}
      </div>

      {/* Visual Timeline Steps */}
      <div className="relative pt-2">
        {/* Progress Track Line (Desktop / Tablet) */}
        <div className="hidden md:block absolute top-[28px] left-[5%] right-[5%] h-1 bg-[var(--surface-tertiary)] rounded-full -z-0">
          <motion.div
            className="h-full bg-primary-500 rounded-full"
            initial={{ width: 0 }}
            animate={{ width: `${progressPercent}%` }}
            transition={{ duration: 0.8, ease: 'easeOut' }}
          />
        </div>

        {/* Steps Grid */}
        <div className="grid grid-cols-1 md:grid-cols-6 gap-5 md:gap-2">
          {STAGES.map((stage, idx) => {
            const Icon = stage.icon
            const isCompleted = idx < currentIndex
            const isCurrent = idx === currentIndex
            const isPending = idx > currentIndex

            return (
              <div
                key={stage.key}
                className={cn(
                  'flex md:flex-col items-center md:items-center text-left md:text-center gap-3.5 md:gap-2 relative z-10 transition-all',
                  isPending && 'opacity-40'
                )}
              >
                {/* Step Circle Icon */}
                <div
                  className={cn(
                    'w-11 h-11 rounded-full flex items-center justify-center flex-shrink-0 transition-all border-2',
                    isCompleted && 'bg-primary-500 border-primary-500 text-white shadow-md shadow-primary-500/20',
                    isCurrent && 'bg-white dark:bg-gray-900 border-primary-500 text-primary-500 ring-4 ring-primary-500/20 animate-pulse',
                    isPending && 'bg-[var(--surface-tertiary)] border-[var(--border-secondary)] text-[var(--text-muted)]'
                  )}
                >
                  <Icon size={18} />
                </div>

                {/* Text Label */}
                <div className="space-y-0.5">
                  <p
                    className={cn(
                      'text-xs sm:text-sm font-semibold',
                      isCurrent && 'text-primary-600 dark:text-primary-400',
                      isCompleted && 'text-[var(--text-primary)]',
                      isPending && 'text-[var(--text-muted)]'
                    )}
                  >
                    {stage.label}
                  </p>
                  <p className="text-[11px] text-[var(--text-muted)] leading-tight hidden sm:block md:hidden lg:block">
                    {stage.description}
                  </p>
                  <p
                    className={cn(
                      'text-[10px] font-mono mt-0.5',
                      isCurrent && 'text-primary-600 dark:text-primary-400 font-bold',
                      isCompleted && 'text-success-600 dark:text-success-400 font-medium',
                      isPending && 'text-[var(--text-muted)]'
                    )}
                  >
                    {isCompleted
                      ? idx === 0 && placedAt
                        ? `✓ ${new Date(placedAt).toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' })}`
                        : '✓ Done'
                      : isCurrent
                        ? '● In Progress'
                        : '○ Pending'}
                  </p>
                </div>
              </div>
            )
          })}
        </div>
      </div>
    </div>
  )
}
