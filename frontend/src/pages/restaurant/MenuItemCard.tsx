import { formatMoney } from '@/utils/pricing';
import { motion } from 'framer-motion'
import { Star, Plus } from 'lucide-react'
import { Badge, Button } from '@/components/ui'
import { QuantityControl } from '@/components/cart'
import { useCart } from '@/context/CartContext'
import { cn } from '@/utils'
import type { FoodItemResponse } from '@/types'

interface MenuItemCardProps {
  item: FoodItemResponse
  restaurantId: string
  onOpenDetail: (item: FoodItemResponse) => void
}

export function MenuItemCard({ item, restaurantId, onOpenDetail }: MenuItemCardProps) {
  const { addItem, getItemQuantity, items, updateQuantity, removeItem } = useCart()

  const quantity = getItemQuantity(item.id)
  const cartItem = items.find((ci) => ci.menuItemId === item.id)

  const handleAdd = () => {
    addItem({
      menuItemId: item.id,
      restaurantId,
      name: item.name,
      price: item.price,
      image: item.image,
      quantity: 1,
      customizations: [],
    })
  }

  const handleIncrease = () => {
    if (cartItem) {
      updateQuantity(cartItem.id, cartItem.quantity + 1)
    } else {
      handleAdd()
    }
  }

  const handleDecrease = () => {
    if (cartItem) {
      if (cartItem.quantity <= 1) {
        removeItem(cartItem.id)
      } else {
        updateQuantity(cartItem.id, cartItem.quantity - 1)
      }
    }
  }

  return (
    <motion.div
      className="group flex gap-4 p-4 rounded-xl border border-[var(--border-primary)] bg-[var(--surface-elevated)] hover:shadow-sm transition-shadow duration-200"
      whileHover={{ y: -1 }}
      transition={{ duration: 0.15 }}
    >
      {/* Content */}
      <div className="flex-1 min-w-0">
        {/* Badges */}
        <div className="flex items-center gap-2 mb-1.5 flex-wrap">
          <span className={cn(
            'w-3.5 h-3.5 rounded-sm border-2 flex items-center justify-center flex-shrink-0',
            item.isVegetarian
              ? 'border-success-500'
              : 'border-error-500'
          )}>
            <span className={cn(
              'w-1.5 h-1.5 rounded-full',
              item.isVegetarian ? 'bg-success-500' : 'bg-error-500'
            )} />
          </span>
          {item.isBestseller && (
            <Badge variant="primary" size="sm">Bestseller</Badge>
          )}
          {!item.isAvailable && (
            <Badge variant="default" size="sm" className="text-gray-500">Unavailable</Badge>
          )}
          {item.rating && (
            <span className="flex items-center gap-0.5 text-xs text-[var(--text-muted)]">
              <Star size={10} className="text-warning-500 fill-warning-500" />
              {item.rating}
            </span>
          )}
        </div>

        {/* Name & description */}
        <button
          type="button"
          onClick={() => onOpenDetail(item)}
          className="text-left"
        >
          <h3 className="text-sm font-semibold text-[var(--text-primary)] group-hover:text-primary-500 transition-colors">
            {item.name}
          </h3>
        </button>
        <p className="text-xs text-[var(--text-tertiary)] mt-1 line-clamp-2 leading-relaxed">
          {item.description}
        </p>

        {/* Price */}
        <p className="text-sm font-semibold text-[var(--text-primary)] mt-2">
          ₹{formatMoney(item.price)}
        </p>
      </div>

      {/* Image + Add button */}
      <div className="relative flex-shrink-0 w-28 sm:w-32">
        <button
          type="button"
          onClick={() => onOpenDetail(item)}
          className="w-full aspect-square rounded-xl overflow-hidden bg-[var(--surface-tertiary)]"
        >
          <img
            src={item.image}
            alt={item.name}
            className="w-full h-full object-cover transition-transform duration-300 group-hover:scale-105"
            loading="lazy"
            onError={(e) => {
              e.currentTarget.src = 'https://images.unsplash.com/photo-1546069901-ba9599a7e63c?w=400&h=400&fit=crop&q=80'
            }}
          />
        </button>

        {/* Add / Quantity control */}
        <div className="absolute -bottom-3 left-1/2 -translate-x-1/2">
          {!item.isAvailable ? (
            <span className="bg-[var(--surface-elevated)] text-[var(--text-muted)] text-[11px] font-medium px-2 py-1 rounded-md border border-[var(--border-secondary)] shadow-sm whitespace-nowrap">
              Unavailable
            </span>
          ) : quantity > 0 ? (
            <QuantityControl
              quantity={quantity}
              onIncrease={handleIncrease}
              onDecrease={handleDecrease}
              size="sm"
              className="bg-[var(--surface-elevated)] shadow-md"
            />
          ) : (
            <Button
              size="sm"
              variant="outline"
              onClick={handleAdd}
              leftIcon={<Plus size={12} />}
              className="bg-[var(--surface-elevated)] shadow-md text-xs px-3 h-7"
            >
              Add
            </Button>
          )}
        </div>
      </div>
    </motion.div>
  )
}
