import { motion } from 'framer-motion'
import { QrCode, Banknote } from 'lucide-react'
import { cn } from '@/utils'

export type PaymentMethod = 'upi' | 'cash'

interface PaymentMethodsProps {
  selected: PaymentMethod
  onSelect: (method: PaymentMethod) => void
}

const methods = [
  {
    id: 'upi' as const,
    label: 'Razorpay UPI & QR Code',
    description: 'Instant payment via Google Pay, PhonePe, Paytm or scan QR',
    icon: QrCode,
    badge: 'Fast & Secure',
  },
  {
    id: 'cash' as const,
    label: 'Cash on Delivery (COD)',
    description: 'Pay cash when food is delivered to your doorstep',
    icon: Banknote,
    badge: 'Exact change appreciated',
  },
]

export function PaymentMethods({ selected, onSelect }: PaymentMethodsProps) {
  return (
    <div className="space-y-4">
      <div>
        <h3 className="text-base font-semibold text-[var(--text-primary)]">Select Payment Method</h3>
        <p className="text-xs text-[var(--text-tertiary)] mt-0.5">
          Choose Razorpay UPI / QR for instant digital payments or Cash on Delivery.
        </p>
      </div>

      <div className="space-y-3">
        {methods.map((method) => {
          const Icon = method.icon
          const isSelected = selected === method.id
          return (
            <div key={method.id}>
              <motion.button
                type="button"
                onClick={() => onSelect(method.id)}
                whileTap={{ scale: 0.98 }}
                className={cn(
                  'w-full flex items-center gap-3.5 p-4 rounded-xl border text-left transition-all duration-200 cursor-pointer',
                  isSelected
                    ? 'border-primary-500 bg-primary-50/70 dark:bg-primary-950/20 ring-2 ring-primary-500/20'
                    : 'border-[var(--border-primary)] bg-[var(--surface-elevated)] hover:border-[var(--border-hover)]'
                )}
                role="radio"
                aria-checked={isSelected}
              >
                <div
                  className={cn(
                    'w-11 h-11 rounded-xl flex items-center justify-center flex-shrink-0 transition-colors',
                    isSelected
                      ? 'bg-primary-500 text-white shadow-sm'
                      : 'bg-[var(--surface-secondary)] text-[var(--text-secondary)]'
                  )}
                >
                  <Icon size={20} />
                </div>

                <div className="flex-1 min-w-0">
                  <div className="flex items-center gap-2">
                    <p
                      className={cn(
                        'text-sm font-semibold truncate',
                        isSelected ? 'text-primary-600 dark:text-primary-400' : 'text-[var(--text-primary)]'
                      )}
                    >
                      {method.label}
                    </p>
                    <span className="text-[10px] font-medium px-2 py-0.5 rounded-full bg-emerald-50 text-emerald-700 dark:bg-emerald-950/40 dark:text-emerald-300">
                      {method.badge}
                    </span>
                  </div>
                  <p className="text-xs text-[var(--text-muted)] mt-0.5">{method.description}</p>
                </div>

                <div
                  className={cn(
                    'w-5 h-5 rounded-full border-2 flex items-center justify-center flex-shrink-0',
                    isSelected ? 'border-primary-500' : 'border-[var(--border-primary)]'
                  )}
                >
                  {isSelected && <div className="w-2.5 h-2.5 rounded-full bg-primary-500" />}
                </div>
              </motion.button>

              {/* UPI Guidance */}
              {isSelected && method.id === 'upi' && (
                <motion.div
                  initial={{ opacity: 0, height: 0 }}
                  animate={{ opacity: 1, height: 'auto' }}
                  className="mt-2.5 pl-4 sm:pl-14"
                >
                  <div className="p-3 rounded-xl bg-primary-50/50 dark:bg-primary-950/30 border border-primary-200/50 dark:border-primary-800/30 text-xs text-primary-800 dark:text-primary-200 flex items-center gap-2">
                    <QrCode size={16} className="text-primary-500 flex-shrink-0" />
                    <span>
                      Clicking <strong>Place Order</strong> will open Razorpay. You can scan the UPI QR code with any UPI app or pay with your installed app.
                    </span>
                  </div>
                </motion.div>
              )}

              {/* Cash on Delivery guidance */}
              {isSelected && method.id === 'cash' && (
                <motion.div
                  initial={{ opacity: 0, height: 0 }}
                  animate={{ opacity: 1, height: 'auto' }}
                  className="mt-2.5 pl-4 sm:pl-14"
                >
                  <div className="p-3 rounded-xl bg-[var(--surface-secondary)] border border-[var(--border-secondary)] text-xs text-[var(--text-tertiary)] flex items-center gap-2">
                    <Banknote size={16} className="text-emerald-500 flex-shrink-0" />
                    <span>Please keep exact cash ready upon arrival. No card needed.</span>
                  </div>
                </motion.div>
              )}
            </div>
          )
        })}
      </div>
    </div>
  )
}
