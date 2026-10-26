import { formatMoney } from '@/utils/pricing';
import { useState, useMemo } from 'react'
import { Link } from 'react-router-dom'
import { AnimatePresence, motion } from 'framer-motion'
import { ShoppingBag, Truck, Clock } from 'lucide-react'
import { Button } from '@/components/ui'
import { PageTransition } from '@/components/common'
import { CartItemCard, CartSummary, CouponInput, RecommendedItems } from '@/components/cart'
import { useCart } from '@/context/CartContext'
import { getTotal, type Coupon } from '@/utils/pricing'

export function Cart() {
  const { items, totalItems, restaurantName } = useCart()
  const [appliedCoupon, setAppliedCoupon] = useState<Coupon | null>(null)

  const pricing = useMemo(() => getTotal(items, appliedCoupon), [items, appliedCoupon])

  if (totalItems === 0) {
    return (
      <PageTransition>
        <div className="max-w-3xl mx-auto px-4 sm:px-6 lg:px-8 py-16">
          <div className="flex flex-col items-center justify-center text-center gap-5">
            <motion.div
              initial={{ scale: 0.8, opacity: 0 }}
              animate={{ scale: 1, opacity: 1 }}
              transition={{ duration: 0.4, ease: [0.16, 1, 0.3, 1] }}
              className="w-24 h-24 rounded-3xl bg-[var(--surface-tertiary)] flex items-center justify-center"
            >
              <ShoppingBag size={40} className="text-[var(--text-muted)]" />
            </motion.div>
            <div className="space-y-2">
              <h1 className="text-2xl font-bold text-[var(--text-primary)]">
                Your cart is feeling a little empty.
              </h1>
              <p className="text-sm text-[var(--text-tertiary)] max-w-sm mx-auto">
                Discover something delicious to get started.
              </p>
            </div>
            <Link to="/restaurants">
              <Button size="lg">Explore restaurants</Button>
            </Link>
          </div>
        </div>
      </PageTransition>
    )
  }

  return (
    <PageTransition>
      <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 py-6 sm:py-8">
        <h1 className="text-2xl font-bold text-[var(--text-primary)] mb-6">Your cart</h1>

        <div className="grid grid-cols-1 lg:grid-cols-3 gap-6">
          {/* Left - Cart items */}
          <div className="lg:col-span-2 space-y-4">
            {/* Restaurant info */}
            <div className="flex items-center gap-3 p-3 rounded-xl border border-[var(--border-primary)] bg-[var(--surface-elevated)]">
              <div className="w-10 h-10 rounded-lg overflow-hidden flex-shrink-0 bg-[var(--surface-tertiary)]">
                <img
                  src={items[0]?.image}
                  alt=""
                  className="w-full h-full object-cover"
                />
              </div>
              <div className="flex-1 min-w-0">
                <p className="text-sm font-medium text-[var(--text-primary)] truncate">
                  {restaurantName || 'Restaurant'}
                </p>
                <div className="flex items-center gap-3 text-xs text-[var(--text-muted)]">
                  <span className="flex items-center gap-1"><Clock size={11} />25–30 min</span>
                  <span className="text-[var(--text-primary)] font-medium">
                    {pricing.deliveryFee === 0 ? <span className="text-success-600">Free</span> : formatMoney(Number(pricing.deliveryFee))}
                  </span>
                </div>
              </div>
            </div>

            {/* Items */}
            <div className="space-y-3">
              <AnimatePresence mode="popLayout">
                {items.map((item) => (
                  <CartItemCard key={item.id} item={item} />
                ))}
              </AnimatePresence>
            </div>

            {/* Coupon */}
            <div className="pt-2">
              <CouponInput
                subtotal={pricing.subtotal}
                appliedCoupon={appliedCoupon}
                onApply={setAppliedCoupon}
                onRemove={() => setAppliedCoupon(null)}
              />
            </div>

            {/* Delivery estimate */}
            <div className="flex items-center gap-3 p-3 rounded-xl bg-[var(--surface-secondary)] border border-[var(--border-secondary)]">
              <div className="w-9 h-9 rounded-lg bg-primary-100 dark:bg-primary-950/30 flex items-center justify-center">
                <Truck size={16} className="text-primary-500" />
              </div>
              <div>
                <p className="text-sm font-medium text-[var(--text-primary)]">Estimated delivery</p>
                <p className="text-xs text-[var(--text-tertiary)]">25–35 min</p>
              </div>
            </div>

            {/* Recommendations */}
            <RecommendedItems />
          </div>

          {/* Right - Summary */}
          <div className="lg:col-span-1">
            <div className="lg:sticky lg:top-24">
              <CartSummary
                subtotal={pricing.subtotal}
                deliveryFee={pricing.deliveryFee}
                platformFee={pricing.platformFee}
                taxes={pricing.taxes}
                discount={pricing.discount}
                total={pricing.total}
              />
            </div>
          </div>
        </div>
      </div>
    </PageTransition>
  )
}
