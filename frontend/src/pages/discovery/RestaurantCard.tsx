import { formatMoney } from '@/utils/pricing';
import { useState, useEffect } from 'react'
import { Link, useNavigate } from 'react-router-dom'
import { motion } from 'framer-motion'
import { Star, Clock, Heart, MapPin } from 'lucide-react'
import { cn } from '@/utils'
import { staggerItem } from '@/animations'
import type { RestaurantResponse } from '@/types'
import { favoriteApi } from '@/api/favorites'
import { useAuth } from '@/context/AuthContext'
import { useToast } from '@/components/ui'

interface RestaurantCardProps {
  restaurant: RestaurantResponse
}

function formatReviewCount(count: number): string {
  if (count >= 1000) return `${(count / 1000).toFixed(1)}k`
  return count.toString()
}

export function RestaurantCard({ restaurant }: RestaurantCardProps) {
  const [isFavorite, setIsFavorite] = useState(false)
  const { user } = useAuth()
  const navigate = useNavigate()
  const { toast } = useToast()

  useEffect(() => {
    if (user && restaurant.id) {
      favoriteApi.isFavorite(restaurant.id)
        .then(setIsFavorite)
        .catch(() => {})
    }
  }, [user, restaurant.id])

  const handleToggleFavorite = async (e: React.MouseEvent) => {
    e.preventDefault()
    e.stopPropagation()
    if (!user) {
      navigate('/login')
      return
    }
    const previous = isFavorite
    setIsFavorite(!previous)
    try {
      await favoriteApi.toggleFavorite(restaurant.id)
    } catch (err) {
      setIsFavorite(previous)
      toast('error', 'Failed to update favorite status')
    }
  }

  return (
    <motion.div variants={staggerItem}>
      <Link to={`/restaurant/${restaurant.id}`}>
        <motion.article
          whileHover={{ y: -4 }}
          transition={{ duration: 0.2 }}
          className="group rounded-2xl border border-[var(--border-primary)] bg-[var(--surface-elevated)] overflow-hidden shadow-sm hover:shadow-lg transition-shadow duration-300"
        >
          {/* Image */}
          <div className="relative h-48 sm:h-44 overflow-hidden">
            <img
              src={restaurant.coverImage}
              alt={restaurant.name}
              className="w-full h-full object-cover transition-transform duration-500 group-hover:scale-105"
              loading="lazy"
            />

            {/* Overlay gradient */}
            <div className="absolute inset-0 bg-gradient-to-t from-black/20 to-transparent opacity-0 group-hover:opacity-100 transition-opacity duration-300" />

            {/* Offer badge */}
            {restaurant.hasOffer && (
              <div className="absolute top-3 left-3 px-2.5 py-1 rounded-lg bg-primary-500 text-white text-xs font-semibold shadow-sm">
                {restaurant.offerText}
              </div>
            )}

            {/* Favorite button */}
            <button
              type="button"
              onClick={handleToggleFavorite}
              className={cn(
                'absolute top-3 right-3 w-8 h-8 rounded-full flex items-center justify-center shadow-sm transition-all duration-200',
                'sm:opacity-0 sm:group-hover:opacity-100',
                isFavorite
                  ? 'bg-primary-500 text-white'
                  : 'bg-white/90 dark:bg-neutral-900/90 text-[var(--text-secondary)] hover:text-primary-500'
              )}
              aria-label={isFavorite ? 'Remove from favorites' : 'Add to favorites'}
            >
              <Heart size={14} className={cn(isFavorite && 'fill-current')} />
            </button>

            {/* Delivery time */}
            <div className="absolute bottom-3 right-3 flex items-center gap-1 px-2 py-1 rounded-md bg-white/90 dark:bg-neutral-900/90 backdrop-blur-sm text-xs font-medium text-[var(--text-primary)]">
              <Clock size={11} />
              {restaurant.estimatedDeliveryMin}-{restaurant.estimatedDeliveryMax} min
            </div>
          </div>

          {/* Content */}
          <div className="p-4">
            <div className="flex items-start justify-between gap-2">
              <div className="min-w-0 flex-1">
                <h3 className="text-sm font-semibold text-[var(--text-primary)] truncate">
                  {restaurant.name}
                </h3>
                <p className="text-xs text-[var(--text-tertiary)] mt-0.5 truncate">
                  {restaurant.categories?.join(', ')}
                </p>
              </div>
              <div className="flex items-center gap-1 flex-shrink-0 px-2 py-0.5 rounded-md bg-success-50 dark:bg-success-500/10">
                <Star size={11} className="text-success-600 fill-success-600" />
                <span className="text-xs font-semibold text-success-700 dark:text-success-500">
                  {restaurant.rating}
                </span>
                <span className="text-[10px] text-[var(--text-muted)]">
                  ({formatReviewCount(restaurant.reviewCount)})
                </span>
              </div>
            </div>

            <div className="flex items-center flex-wrap gap-x-3 gap-y-1 mt-3 text-xs text-[var(--text-muted)]">
              <span className="flex items-center gap-1">
                <MapPin size={11} />
                {restaurant.address ? restaurant.address.split(',')[0] : 'Shahbad'}
              </span>
              <span className="w-0.5 h-0.5 rounded-full bg-[var(--text-muted)]" />
              <span>₹{formatMoney(restaurant.deliveryFee)} delivery</span>
              <span className="w-0.5 h-0.5 rounded-full bg-[var(--text-muted)]" />
              <span>{restaurant.priceRange}</span>
            </div>
          </div>
        </motion.article>
      </Link>
    </motion.div>
  )
}
