import { formatMoney } from '@/utils/pricing';
import { MapPin, QrCode, Banknote, MessageSquare, Store } from 'lucide-react'
import { useCart } from '@/context/CartContext'
import type { PaymentMethod } from './PaymentMethods'

interface OrderReviewProps {
  addressLabel: string
  addressText: string
  paymentMethod: PaymentMethod
  instructions: string
}

const paymentLabels: Record<PaymentMethod, string> = {
  upi: 'Razorpay UPI & QR Code',
  cash: 'Cash on Delivery',
}

export function OrderReview({ addressLabel, addressText, paymentMethod, instructions }: OrderReviewProps) {
  const { items, restaurantName } = useCart()

  return (
    <div className="space-y-5">
      <h3 className="text-base font-semibold text-[var(--text-primary)]">Review your order</h3>

      {/* Restaurant + Items */}
      <div className="p-4 rounded-xl border border-[var(--border-primary)] bg-[var(--surface-elevated)] space-y-3">
        <div className="flex items-center gap-2 text-sm font-medium text-[var(--text-primary)]">
          <Store size={14} className="text-[var(--text-tertiary)]" />
          {restaurantName || 'Restaurant'}
        </div>
        <div className="border-t border-[var(--border-secondary)]" />
        {items.map((item) => (
          <div key={item.id} className="flex items-center justify-between gap-2">
            <div className="flex items-center gap-2 min-w-0">
              <span className="text-xs text-[var(--text-muted)] w-5">{item.quantity}×</span>
              <span className="text-sm text-[var(--text-primary)] truncate">{item.name}</span>
            </div>
            <span className="text-sm text-[var(--text-primary)] flex-shrink-0">₹{formatMoney(item.price * item.quantity)}</span>
          </div>
        ))}
      </div>

      {/* Delivery */}
      <div className="p-4 rounded-xl border border-[var(--border-primary)] bg-[var(--surface-elevated)]">
        <div className="flex items-start gap-3">
          <MapPin size={16} className="text-[var(--text-tertiary)] mt-0.5 flex-shrink-0" />
          <div>
            <p className="text-sm font-medium text-[var(--text-primary)]">{addressLabel}</p>
            <p className="text-xs text-[var(--text-tertiary)] mt-0.5">{addressText}</p>
          </div>
        </div>
      </div>

      {/* Payment */}
      <div className="p-4 rounded-xl border border-[var(--border-primary)] bg-[var(--surface-elevated)]">
        <div className="flex items-center gap-3">
          {paymentMethod === 'upi' ? (
            <QrCode size={16} className="text-primary-500" />
          ) : (
            <Banknote size={16} className="text-emerald-500" />
          )}
          <p className="text-sm font-medium text-[var(--text-primary)]">{paymentLabels[paymentMethod]}</p>
        </div>
      </div>

      {/* Instructions */}
      {instructions && (
        <div className="p-4 rounded-xl border border-[var(--border-primary)] bg-[var(--surface-elevated)]">
          <div className="flex items-start gap-3">
            <MessageSquare size={16} className="text-[var(--text-tertiary)] mt-0.5 flex-shrink-0" />
            <div>
              <p className="text-xs text-[var(--text-muted)]">Delivery instructions</p>
              <p className="text-sm text-[var(--text-primary)] mt-0.5">{instructions}</p>
            </div>
          </div>
        </div>
      )}
    </div>
  )
}
