import { useEffect, useState } from 'react'
import { formatMoney } from '@/utils/pricing'
import { motion } from 'framer-motion'
import { Plus, Star } from 'lucide-react'
import { Button } from '@/components/ui'
import { useCart } from '@/context/CartContext'
import { useToast } from '@/components/ui'
import { staggerContainer, staggerItem } from '@/animations'
import { restaurantApi } from '@/api/restaurants'
import type { FoodItemResponse } from '@/types'

export function RecommendedItems() {
  const { items, addItem } = useCart()
  const { toast } = useToast()
  const [recommendations, setRecommendations] = useState<FoodItemResponse[]>([])
  const [restaurantId, setRestaurantId] = useState<string | null>(null)

  useEffect(() => {
    if (items.length === 0) {
      setRecommendations([])
      setRestaurantId(null)
      return
    }

    const currentRestId = items[0].restaurantId
    if (!currentRestId) return
    setRestaurantId(currentRestId)

    let isMounted = true

    restaurantApi
      .getRestaurantMenu(currentRestId)
      .then((menu) => {
        if (!isMounted || !menu?.categories) return

        const inCartIds = new Set(items.map((i) => i.menuItemId))
        const allItems = menu.categories.flatMap((cat) => cat.items || [])
        const availableItems = allItems.filter(
          (item) => item && !inCartIds.has(item.id) && item.isAvailable !== false
        )

        // Sort by bestseller first, then rating
        const sorted = availableItems.sort((a, b) => {
          if (a.isBestseller && !b.isBestseller) return -1
          if (!a.isBestseller && b.isBestseller) return 1
          return (b.rating || 0) - (a.rating || 0)
        })

        setRecommendations(sorted.slice(0, 4))
      })
      .catch((err) => {
        console.warn('Failed to fetch recommendations:', err)
        if (isMounted) setRecommendations([])
      })

    return () => {
      isMounted = false
    }
  }, [items])

  if (recommendations.length === 0 || !restaurantId) {
    return null
  }

  const handleAdd = (item: FoodItemResponse) => {
    addItem({
      menuItemId: item.id,
      restaurantId: restaurantId,
      name: item.name,
      price: item.price,
      image: item.image,
      quantity: 1,
      customizations: [],
    })
    toast('success', `${item.name} added to cart`)
  }

  return (
    <section className="mt-8 pt-6 border-t border-[var(--border-secondary)]">
      <div className="mb-4">
        <h3 className="text-sm font-semibold text-[var(--text-secondary)]">Recommended with your order (Optional)</h3>
        <p className="text-xs text-[var(--text-muted)] mt-0.5">Click + Add to include any of these popular dishes in your cart</p>
      </div>
      <motion.div
        className="grid grid-cols-2 sm:grid-cols-4 gap-3"
        variants={staggerContainer}
        initial="initial"
        animate="animate"
      >
        {recommendations.map((item) => (
          <motion.div
            key={item.id}
            variants={staggerItem}
            className="rounded-xl border border-[var(--border-primary)] bg-[var(--surface-elevated)] overflow-hidden group flex flex-col justify-between"
          >
            <div>
              <div className="aspect-square overflow-hidden bg-[var(--surface-tertiary)]">
                {item.image ? (
                  <img
                    src={item.image}
                    alt={item.name}
                    className="w-full h-full object-cover transition-transform duration-300 group-hover:scale-105"
                    loading="lazy"
                  />
                ) : (
                  <div className="w-full h-full flex items-center justify-center text-xs text-[var(--text-tertiary)]">
                    No image
                  </div>
                )}
              </div>
              <div className="p-3">
                <h4 className="text-xs font-semibold text-[var(--text-primary)] truncate">{item.name}</h4>
                {item.description && (
                  <p className="text-[10px] text-[var(--text-tertiary)] line-clamp-1 mt-0.5">
                    {item.description}
                  </p>
                )}
              </div>
            </div>
            <div className="px-3 pb-3 pt-0 flex items-center justify-between">
              <div>
                <p className="text-xs font-medium text-[var(--text-primary)]">₹{formatMoney(item.price)}</p>
                {item.rating != null && item.rating > 0 && (
                  <span className="flex items-center gap-0.5 text-[10px] text-[var(--text-muted)]">
                    <Star size={9} className="text-warning-500 fill-warning-500" />
                    {item.rating.toFixed(1)}
                  </span>
                )}
              </div>
              <Button
                variant="outline"
                size="sm"
                onClick={() => handleAdd(item)}
                className="!h-7 !px-2 text-xs"
                leftIcon={<Plus size={11} />}
              >
                Add
              </Button>
            </div>
          </motion.div>
        ))}
      </motion.div>
    </section>
  )
}
