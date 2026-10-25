import { useState } from 'react'
import { motion, AnimatePresence } from 'framer-motion'
import { Tag, X, Check } from 'lucide-react'
import { Button } from '@/components/ui'
import { useToast } from '@/components/ui'
import { validateCoupon, type Coupon } from '@/utils/pricing'
import { cn } from '@/utils'

interface CouponInputProps {
  subtotal: number
  appliedCoupon: Coupon | null
  onApply: (coupon: Coupon) => void
  onRemove: () => void
}

export function CouponInput({ subtotal, appliedCoupon, onApply, onRemove }: CouponInputProps) {
  const [code, setCode] = useState('')
  const [error, setError] = useState('')
  const { toast } = useToast()

  const handleApply = () => {
    if (!code.trim()) return
    setError('')
    const result = validateCoupon(code.trim(), subtotal)
    if (result.valid && result.coupon) {
      onApply(result.coupon)
      setCode('')
      toast('success', `Coupon ${result.coupon.code} applied successfully!`)
    } else {
      setError(result.error || 'Invalid coupon')
    }
  }

  if (appliedCoupon) {
    return (
      <motion.div
        initial={{ opacity: 0, y: -8 }}
        animate={{ opacity: 1, y: 0 }}
        className="flex items-center gap-3 p-3 rounded-xl border border-success-200 dark:border-success-800 bg-success-50 dark:bg-success-500/10"
      >
        <div className="w-8 h-8 rounded-lg bg-success-100 dark:bg-success-500/20 flex items-center justify-center">
          <Check size={16} className="text-success-600" />
        </div>
        <div className="flex-1 min-w-0">
          <p className="text-sm font-medium text-success-700 dark:text-success-400">
            {appliedCoupon.code}
          </p>
          <p className="text-xs text-[var(--text-tertiary)]">
            {appliedCoupon.type === 'percentage'
              ? `${appliedCoupon.value}% off (up to ₹${appliedCoupon.maxDiscount})`
              : `₹${appliedCoupon.value} off`}
          </p>
        </div>
        <button
          type="button"
          onClick={onRemove}
          className="p-1.5 rounded-lg text-[var(--text-muted)] hover:text-error-500 hover:bg-[var(--interactive-hover)] transition-colors"
          aria-label="Remove coupon"
        >
          <X size={14} />
        </button>
      </motion.div>
    )
  }

  return (
    <div>
      <div className="flex gap-2">
        <div className="relative flex-1">
          <Tag size={14} className="absolute left-3 top-1/2 -translate-y-1/2 text-[var(--text-muted)]" />
          <input
            type="text"
            value={code}
            onChange={(e) => { setCode(e.target.value); setError('') }}
            placeholder="Enter promo code"
            className={cn(
              'w-full h-10 pl-9 pr-3 rounded-xl border bg-[var(--surface-primary)] text-sm text-[var(--text-primary)] placeholder:text-[var(--text-muted)] focus:outline-none focus:ring-2 focus:ring-primary-500/20 focus:border-primary-500 transition-all',
              error ? 'border-error-500' : 'border-[var(--border-primary)]'
            )}
            onKeyDown={(e) => e.key === 'Enter' && handleApply()}
            aria-label="Promo code"
            aria-invalid={!!error}
          />
        </div>
        <Button variant="secondary" onClick={handleApply} disabled={!code.trim()}>
          Apply
        </Button>
      </div>
      <AnimatePresence>
        {error && (
          <motion.p
            initial={{ opacity: 0, height: 0 }}
            animate={{ opacity: 1, height: 'auto' }}
            exit={{ opacity: 0, height: 0 }}
            className="text-xs text-error-500 mt-1.5"
            role="alert"
          >
            {error}
          </motion.p>
        )}
      </AnimatePresence>
    </div>
  )
}
