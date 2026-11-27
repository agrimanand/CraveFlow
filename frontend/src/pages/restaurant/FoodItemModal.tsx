import { formatMoney } from '@/utils/pricing';
import { useState, useMemo, useEffect } from 'react'
import { motion, AnimatePresence } from 'framer-motion'
import { X, Star, Leaf, Minus, Plus, Loader2 } from 'lucide-react'
import { Button, Badge } from '@/components/ui'
import { useCart } from '@/context/CartContext'
import { useToast } from '@/components/ui'
import { cn } from '@/utils'
import { fadeInVariants } from '@/animations'
import type { FoodItemResponse, FoodItemDetailResponse } from '@/types'
import { restaurantApi } from '@/api/restaurants'

interface FoodItemModalProps {
  item: FoodItemResponse | null
  restaurantId: string
  onClose: () => void
}

export function FoodItemModal({ item, restaurantId, onClose }: FoodItemModalProps) {
  const { addItem } = useCart()
  const { toast } = useToast()
  
  const [detailItem, setDetailItem] = useState<FoodItemDetailResponse | null>(null)
  const [isLoading, setIsLoading] = useState(false)
  
  const [quantity, setQuantity] = useState(1)
  const [selectedOptions, setSelectedOptions] = useState<Record<string, string[]>>({})

  // Fetch full details when opened
  useEffect(() => {
    if (item && restaurantId) {
      setQuantity(1)
      setSelectedOptions({})
      setIsLoading(true)
      restaurantApi.getFoodItem(restaurantId, item.id)
        .then(data => setDetailItem(data))
        .catch(err => {
          console.error(err)
          toast('error', 'Failed to load item details')
          onClose()
        })
        .finally(() => setIsLoading(false))
    } else {
      setDetailItem(null)
    }
  }, [item, restaurantId, onClose, toast])

  const extraPrice = useMemo(() => {
    if (!detailItem) return 0
    let extra = 0
    for (const customization of detailItem.customizations || []) {
      const selected = selectedOptions[customization.id] || []
      for (const optionId of selected) {
        const option = customization.options.find((o) => o.id === optionId)
        if (option) extra += option.price
      }
    }
    return extra
  }, [detailItem, selectedOptions])

  const totalPrice = item ? (item.price + extraPrice) * quantity : 0

  const handleRadioChange = (customizationId: string, optionId: string) => {
    setSelectedOptions((prev) => ({ ...prev, [customizationId]: [optionId] }))
  }

  const handleCheckboxChange = (customizationId: string, optionId: string) => {
    setSelectedOptions((prev) => {
      const current = prev[customizationId] || []
      const updated = current.includes(optionId)
        ? current.filter((id) => id !== optionId)
        : [...current, optionId]
      return { ...prev, [customizationId]: updated }
    })
  }

  const handleAddToCart = () => {
    if (!item) return
    const customizations = Object.entries(selectedOptions).map(([customizationId, optionIds]) => ({
      customizationId,
      optionIds,
    }))

    addItem({
      menuItemId: item.id,
      restaurantId,
      name: item.name,
      price: item.price + extraPrice,
      image: item.image,
      quantity,
      customizations,
    })

    onClose()
  }

  return (
    <AnimatePresence>
      {item && (
        <div
          className="fixed inset-0 flex items-end sm:items-center justify-center"
          style={{ zIndex: 200 }}
          role="dialog"
          aria-modal="true"
          aria-labelledby="food-modal-title"
          key={item.id}
        >
          {/* Backdrop */}
          <motion.div
            className="absolute inset-0 bg-[var(--surface-overlay)] backdrop-blur-sm"
            variants={fadeInVariants}
            initial="initial"
            animate="animate"
            exit="exit"
            onClick={onClose}
          />

          {/* Modal content */}
          <motion.div
            className="relative w-full max-w-lg max-h-[90dvh] overflow-y-auto rounded-t-3xl sm:rounded-3xl bg-[var(--surface-elevated)] border border-[var(--border-primary)] shadow-2xl"
            initial={{ y: '100%', opacity: 0 }}
            animate={{ y: 0, opacity: 1 }}
            exit={{ y: '100%', opacity: 0 }}
            transition={{ type: 'spring', stiffness: 350, damping: 35 }}
          >
            {/* Image */}
            <div className="relative h-52 sm:h-64 overflow-hidden rounded-t-3xl sm:rounded-t-3xl">
              <img
                src={item.image}
                alt={item.name}
                className="w-full h-full object-cover"
                onError={(e) => {
                  e.currentTarget.src = 'https://images.unsplash.com/photo-1546069901-ba9599a7e63c?w=600&h=400&fit=crop&q=80'
                }}
              />
              <div className="absolute inset-0 bg-gradient-to-t from-black/40 to-transparent" />
              <button
                type="button"
                onClick={onClose}
                className="absolute top-4 right-4 p-2 rounded-full bg-black/40 text-white hover:bg-black/60 transition-colors"
                aria-label="Close"
              >
                <X size={18} />
              </button>
            </div>

            <div className="p-5 sm:p-6">
              {/* Header */}
              <div className="flex items-start justify-between gap-3 mb-3">
                <div>
                  <div className="flex items-center gap-2 mb-1">
                    <span className={cn(
                      'w-3.5 h-3.5 rounded-sm border-2 flex items-center justify-center flex-shrink-0',
                      item.isVegetarian ? 'border-success-500' : 'border-error-500'
                    )}>
                      <span className={cn(
                        'w-1.5 h-1.5 rounded-full',
                        item.isVegetarian ? 'bg-success-500' : 'bg-error-500'
                      )} />
                    </span>
                    {item.isBestseller && <Badge variant="primary" size="sm">Bestseller</Badge>}
                    {item.rating && (
                      <span className="flex items-center gap-0.5 text-xs text-[var(--text-muted)]">
                        <Star size={10} className="text-warning-500 fill-warning-500" />
                        {item.rating}
                      </span>
                    )}
                  </div>
                  <h2 id="food-modal-title" className="text-lg font-bold text-[var(--text-primary)]">
                    {item.name}
                  </h2>
                </div>
                <p className="text-lg font-bold text-[var(--text-primary)]">₹{formatMoney(item.price)}</p>
              </div>

              <p className="text-sm text-[var(--text-tertiary)] leading-relaxed mb-4">
                {item.description}
              </p>

              {/* Dietary info */}
              <div className="flex items-center gap-2 mb-5 text-xs text-[var(--text-tertiary)]">
                {item.isVegetarian && (
                  <span className="flex items-center gap-1 text-success-600">
                    <Leaf size={12} />
                    Vegetarian
                  </span>
                )}
              </div>

              {isLoading ? (
                <div className="flex justify-center py-8">
                  <Loader2 className="animate-spin text-primary-500" size={24} />
                </div>
              ) : detailItem && (
                <>
                  {/* Ingredients */}
                  {detailItem.ingredients?.length > 0 && (
                    <div className="mb-5">
                      <h3 className="text-xs font-semibold text-[var(--text-muted)] uppercase tracking-wide mb-2">
                        Ingredients
                      </h3>
                      <div className="flex flex-wrap gap-1.5">
                        {detailItem.ingredients.map((ing) => (
                          <span key={ing} className="px-2 py-0.5 rounded-md bg-[var(--surface-tertiary)] text-xs text-[var(--text-secondary)]">
                            {ing}
                          </span>
                        ))}
                      </div>
                    </div>
                  )}

                  {/* Customizations */}
                  {detailItem.customizations?.map((customization) => (
                    <div key={customization.id} className="mb-5">
                      <h3 className="text-sm font-semibold text-[var(--text-primary)] mb-2.5">
                        {customization.name}
                        {customization.required && <span className="text-error-500 ml-1">*</span>}
                      </h3>
                      <div className="space-y-2">
                        {customization.options.map((option) => {
                          const selected = (selectedOptions[customization.id] || []).includes(option.id)
                          return (
                            <label
                              key={option.id}
                              className="flex items-center gap-3 px-3 py-2.5 rounded-xl border border-[var(--border-primary)] cursor-pointer hover:bg-[var(--interactive-hover)] transition-colors"
                            >
                              <input
                                type={customization.type}
                                name={customization.id}
                                checked={selected}
                                onChange={() => {
                                  if (customization.type === 'radio') {
                                    handleRadioChange(customization.id, option.id)
                                  } else {
                                    handleCheckboxChange(customization.id, option.id)
                                  }
                                }}
                                className="accent-primary-500"
                              />
                              <span className="flex-1 text-sm text-[var(--text-primary)]">{option.name}</span>
                              {option.price > 0 && (
                                <span className="text-xs text-[var(--text-muted)]">+₹{formatMoney(option.price)}</span>
                              )}
                            </label>
                          )
                        })}
                      </div>
                    </div>
                  ))}
                </>
              )}

              {/* Quantity + Add to cart */}
              <div className="flex items-center gap-4 pt-4 border-t border-[var(--border-secondary)]">
                {/* Quantity */}
                <div className="flex items-center gap-3 border border-[var(--border-primary)] rounded-xl px-2">
                  <button
                    type="button"
                    onClick={() => setQuantity(Math.max(1, quantity - 1))}
                    className="p-2 text-[var(--text-secondary)] hover:text-[var(--text-primary)]"
                    aria-label="Decrease quantity"
                  >
                    <Minus size={14} />
                  </button>
                  <span className="w-6 text-center text-sm font-semibold text-[var(--text-primary)]">{quantity}</span>
                  <button
                    type="button"
                    onClick={() => setQuantity(quantity + 1)}
                    className="p-2 text-[var(--text-secondary)] hover:text-[var(--text-primary)]"
                    aria-label="Increase quantity"
                  >
                    <Plus size={14} />
                  </button>
                </div>

                <Button onClick={handleAddToCart} fullWidth size="lg" disabled={isLoading || !item.isAvailable}>
                  {!item.isAvailable ? 'Item currently unavailable' : `Add to cart · ₹${formatMoney(totalPrice)}`}
                </Button>
              </div>
            </div>
          </motion.div>
        </div>
      )}
    </AnimatePresence>
  )
}
