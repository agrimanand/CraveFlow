import { useState } from 'react'
import { motion } from 'framer-motion'
import { Smartphone, CreditCard, Banknote } from 'lucide-react'
import { Input } from '@/components/ui'
import { cn } from '@/utils'

export type PaymentMethod = 'upi' | 'card' | 'cash'

interface PaymentMethodsProps {
  selected: PaymentMethod
  onSelect: (method: PaymentMethod) => void
}

const methods = [
  { id: 'upi' as const, label: 'UPI', description: 'Pay with any UPI app', icon: Smartphone },
  { id: 'card' as const, label: 'Credit / Debit Card', description: 'Visa, Mastercard, RuPay', icon: CreditCard },
  { id: 'cash' as const, label: 'Cash on Delivery', description: 'Pay when order arrives', icon: Banknote },
]

export function PaymentMethods({ selected, onSelect }: PaymentMethodsProps) {
  const [upiId, setUpiId] = useState('')
  const [cardNumber, setCardNumber] = useState('')
  const [cardExpiry, setCardExpiry] = useState('')
  const [cardCvv, setCardCvv] = useState('')
  const [cardName, setCardName] = useState('')

  return (
    <div className="space-y-3">
      <h3 className="text-base font-semibold text-[var(--text-primary)]">Payment method</h3>
      <div className="space-y-2.5">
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
                  'w-full flex items-center gap-3 p-4 rounded-xl border text-left transition-all duration-200',
                  isSelected
                    ? 'border-primary-500 bg-primary-50 dark:bg-primary-950/20 ring-2 ring-primary-500/20'
                    : 'border-[var(--border-primary)] bg-[var(--surface-elevated)] hover:border-[var(--text-muted)]'
                )}
                role="radio"
                aria-checked={isSelected}
              >
                <div className={cn(
                  'w-10 h-10 rounded-xl flex items-center justify-center flex-shrink-0',
                  isSelected ? 'bg-primary-100 dark:bg-primary-900/30 text-primary-500' : 'bg-[var(--surface-tertiary)] text-[var(--text-tertiary)]'
                )}>
                  <Icon size={18} />
                </div>
                <div className="flex-1">
                  <p className={cn('text-sm font-medium', isSelected ? 'text-primary-600 dark:text-primary-400' : 'text-[var(--text-primary)]')}>
                    {method.label}
                  </p>
                  <p className="text-xs text-[var(--text-muted)]">{method.description}</p>
                </div>
                <div className={cn(
                  'w-5 h-5 rounded-full border-2 flex items-center justify-center flex-shrink-0',
                  isSelected ? 'border-primary-500' : 'border-[var(--border-primary)]'
                )}>
                  {isSelected && <div className="w-2.5 h-2.5 rounded-full bg-primary-500" />}
                </div>
              </motion.button>

              {/* UPI form */}
              {isSelected && method.id === 'upi' && (
                <motion.div
                  initial={{ opacity: 0, height: 0 }}
                  animate={{ opacity: 1, height: 'auto' }}
                  className="mt-3 pl-4 sm:pl-14"
                >
                  <Input
                    value={upiId}
                    onChange={(e) => setUpiId(e.target.value)}
                    placeholder="yourname@upi"
                    label="UPI ID"
                  />
                </motion.div>
              )}

              {/* Card form */}
              {isSelected && method.id === 'card' && (
                <motion.div
                  initial={{ opacity: 0, height: 0 }}
                  animate={{ opacity: 1, height: 'auto' }}
                  className="mt-3 pl-4 sm:pl-14 space-y-3"
                >
                  <Input
                    value={cardNumber}
                    onChange={(e) => setCardNumber(e.target.value.replace(/\D/g, '').slice(0, 16))}
                    placeholder="1234 5678 9012 3456"
                    label="Card number"
                    maxLength={16}
                    inputMode="numeric"
                  />
                  <div className="grid grid-cols-2 gap-3">
                    <Input
                      value={cardExpiry}
                      onChange={(e) => setCardExpiry(e.target.value.replace(/[^\d/]/g, '').slice(0, 5))}
                      placeholder="MM/YY"
                      label="Expiry"
                      maxLength={5}
                    />
                    <Input
                      value={cardCvv}
                      onChange={(e) => setCardCvv(e.target.value.replace(/\D/g, '').slice(0, 4))}
                      placeholder="123"
                      label="CVV"
                      maxLength={4}
                      inputMode="numeric"
                      type="password"
                    />
                  </div>
                  <Input
                    value={cardName}
                    onChange={(e) => setCardName(e.target.value)}
                    placeholder="John Doe"
                    label="Name on card"
                  />
                </motion.div>
              )}

              {/* Cash confirmation */}
              {isSelected && method.id === 'cash' && (
                <motion.div
                  initial={{ opacity: 0, height: 0 }}
                  animate={{ opacity: 1, height: 'auto' }}
                  className="mt-3 pl-4 sm:pl-14"
                >
                  <p className="text-xs text-[var(--text-tertiary)] p-3 rounded-lg bg-[var(--surface-secondary)] border border-[var(--border-secondary)]">
                    Please keep the exact amount ready. Our delivery partner may not carry change.
                  </p>
                </motion.div>
              )}
            </div>
          )
        })}
      </div>
    </div>
  )
}
