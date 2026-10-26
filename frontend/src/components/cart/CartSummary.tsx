import { formatMoney } from '@/utils/pricing';
import { Link } from 'react-router-dom'
import { Truck } from 'lucide-react'
import { Button } from '@/components/ui'
import { cn } from '@/utils'

interface CartSummaryProps {
  subtotal: number
  deliveryFee: number
  platformFee?: number
  taxes: number
  discount: number
  total: number
  showCheckoutButton?: boolean
  className?: string
}

export function CartSummary({
  subtotal,
  deliveryFee,
  platformFee = 5.0,
  taxes,
  discount,
  total,
  showCheckoutButton = true,
  className,
}: CartSummaryProps) {
  return (
    <div className={cn('rounded-2xl border border-[var(--border-primary)] bg-[var(--surface-elevated)] p-5', className)}>
      <h3 className="text-base font-semibold text-[var(--text-primary)] mb-4">Order summary</h3>

      <div className="space-y-2.5 text-sm">
        <div className="flex justify-between">
          <span className="text-[var(--text-secondary)]">Subtotal</span>
          <span className="text-[var(--text-primary)]">₹{formatMoney(subtotal)}</span>
        </div>
        <div className="flex justify-between">
          <span className="text-[var(--text-secondary)] flex items-center gap-1.5">
            <Truck size={13} />
            Delivery
          </span>
          <span className={cn('text-[var(--text-primary)]', deliveryFee === 0 && 'text-success-600')}>
            {deliveryFee === 0 ? 'Free' : `₹${deliveryFee}`}
          </span>
        </div>
        <div className="flex justify-between">
          <span className="text-[var(--text-secondary)]">Platform fee</span>
          <span className="text-[var(--text-primary)]">₹{formatMoney(platformFee)}</span>
        </div>
        <div className="flex justify-between">
          <span className="text-[var(--text-secondary)]">Taxes (GST)</span>
          <span className="text-[var(--text-primary)]">₹{formatMoney(taxes)}</span>
        </div>
        {discount > 0 && (
          <div className="flex justify-between text-success-600">
            <span>Discount</span>
            <span>-₹{formatMoney(discount)}</span>
          </div>
        )}
      </div>

      <div className="border-t border-[var(--border-primary)] my-4" />

      <div className="flex justify-between items-center">
        <span className="text-base font-semibold text-[var(--text-primary)]">Total</span>
        <span className="text-lg font-bold text-[var(--text-primary)]">₹{formatMoney(total)}</span>
      </div>

      {deliveryFee === 0 && (
        <p className="text-xs text-success-600 mt-2">You saved ₹30 on delivery!</p>
      )}

      {showCheckoutButton && (
        <Link to="/checkout" className="block mt-5">
          <Button fullWidth size="lg">
            Proceed to checkout
          </Button>
        </Link>
      )}
    </div>
  )
}
