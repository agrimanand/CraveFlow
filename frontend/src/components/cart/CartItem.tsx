import { formatMoney } from '@/utils/pricing';
import { motion } from 'framer-motion'
import { Trash2 } from 'lucide-react'
import { QuantityControl } from './QuantityControl'
import { useCart, type CartItem as CartItemType } from '@/context/CartContext'

interface CartItemProps {
  item: CartItemType
}

export function CartItemCard({ item }: CartItemProps) {
  const { updateQuantity, removeItem } = useCart()

  return (
    <motion.div
      layout
      initial={{ opacity: 0, x: -20 }}
      animate={{ opacity: 1, x: 0 }}
      exit={{ opacity: 0, x: -20, height: 0, marginBottom: 0 }}
      transition={{ duration: 0.2 }}
      className="flex gap-3 sm:gap-4 p-3 sm:p-4 rounded-xl border border-[var(--border-primary)] bg-[var(--surface-elevated)]"
    >
      {/* Image */}
      <div className="w-16 h-16 sm:w-20 sm:h-20 rounded-xl overflow-hidden flex-shrink-0 bg-[var(--surface-tertiary)]">
        <img
          src={item.image}
          alt={item.name}
          className="w-full h-full object-cover"
          loading="lazy"
        />
      </div>

      {/* Content */}
      <div className="flex-1 min-w-0">
        <div className="flex items-start justify-between gap-2">
          <div className="min-w-0">
            <h3 className="text-sm font-semibold text-[var(--text-primary)] truncate">
              {item.name}
            </h3>
            {item.customizations.length > 0 && (
              <p className="text-xs text-[var(--text-muted)] mt-0.5 truncate">
                {item.customizations.map((c) => c.optionIds.join(', ')).join(' • ')}
              </p>
            )}
          </div>
          <button
            type="button"
            onClick={() => removeItem(item.id)}
            className="p-1.5 rounded-lg text-[var(--text-muted)] hover:text-error-500 hover:bg-error-50 dark:hover:bg-error-500/10 transition-colors flex-shrink-0"
            aria-label={`Remove ${item.name}`}
          >
            <Trash2 size={14} />
          </button>
        </div>

        <div className="flex items-center justify-between mt-2.5">
          <p className="text-sm font-semibold text-[var(--text-primary)]">
            ₹{formatMoney(item.price * item.quantity)}
          </p>
          <QuantityControl
            quantity={item.quantity}
            onIncrease={() => updateQuantity(item.id, item.quantity + 1)}
            onDecrease={() => updateQuantity(item.id, item.quantity - 1)}
            size="sm"
          />
        </div>
      </div>
    </motion.div>
  )
}
