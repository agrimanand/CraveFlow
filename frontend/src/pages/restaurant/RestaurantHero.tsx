import { formatMoney } from '@/utils/pricing';
import { useState, useEffect } from 'react'
import { useNavigate } from 'react-router-dom'
import { motion } from 'framer-motion'
import { Star, Clock, MapPin, Heart, Share2, Leaf } from 'lucide-react'
import { Badge, useToast } from '@/components/ui'
import { cn } from '@/utils'
import type { RestaurantDetailResponse } from '@/types'
import { favoriteApi } from '@/api/favorites'
import { useAuth } from '@/context/AuthContext'

function formatReviewCount(count: number): string {
  if (count >= 1000) return `${(count / 1000).toFixed(1)}k`
  return count.toString()
}

interface RestaurantHeroProps {
  restaurant: RestaurantDetailResponse
}

export function RestaurantHero({ restaurant }: RestaurantHeroProps) {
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

  const handleToggleFavorite = async () => {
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
    <motion.section
      initial={{ opacity: 0 }}
      animate={{ opacity: 1 }}
      transition={{ duration: 0.5 }}
      className="relative"
    >
      {/* Cover image */}
      <div className="relative h-48 sm:h-64 lg:h-72 overflow-hidden">
        <img
          src={restaurant.coverImage}
          alt={restaurant.name}
          className="w-full h-full object-cover"
        />
        <div className="absolute inset-0 bg-gradient-to-t from-black/70 via-black/30 to-transparent" />
      </div>

      {/* Content overlay */}
      <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8">
        <div className="relative -mt-16 sm:-mt-20">
          <motion.div
            className="flex flex-col sm:flex-row gap-4 sm:gap-5"
            initial={{ opacity: 0, y: 20 }}
            animate={{ opacity: 1, y: 0 }}
            transition={{ duration: 0.5, delay: 0.2 }}
          >
            {/* Logo */}
            <div className="w-20 h-20 sm:w-24 sm:h-24 rounded-2xl border-4 border-[var(--surface-primary)] overflow-hidden shadow-lg flex-shrink-0 bg-[var(--surface-elevated)]">
              {/* Fallback to coverImage if logo doesn't exist */}
              <img
                src={restaurant.coverImage}
                alt={`${restaurant.name} logo`}
                className="w-full h-full object-cover"
              />
            </div>

            {/* Info */}
            <div className="flex-1 pt-1">
              <div className="flex items-start justify-between gap-3">
                <div>
                  <h1 className="text-xl sm:text-2xl font-bold text-[var(--text-primary)]">
                    {restaurant.name}
                  </h1>
                  <p className="text-sm text-[var(--text-tertiary)] mt-0.5">
                    {restaurant.categories?.join(', ')}
                  </p>
                </div>

                {/* Action buttons */}
                <div className="flex items-center gap-2">
                  <button
                    type="button"
                    onClick={handleToggleFavorite}
                    className={cn(
                      'p-2.5 rounded-xl border transition-all duration-200',
                      isFavorite
                        ? 'bg-primary-50 dark:bg-primary-950/20 text-primary-500 border-primary-200 dark:border-primary-800'
                        : 'bg-[var(--surface-elevated)] text-[var(--text-secondary)] border-[var(--border-primary)] hover:text-primary-500'
                    )}
                    aria-label={isFavorite ? 'Remove from favorites' : 'Add to favorites'}
                  >
                    <Heart size={18} className={cn(isFavorite && 'fill-current')} />
                  </button>
                  <button
                    type="button"
                    className="p-2.5 rounded-xl border border-[var(--border-primary)] bg-[var(--surface-elevated)] text-[var(--text-secondary)] hover:text-[var(--text-primary)] transition-colors"
                    aria-label="Share restaurant"
                  >
                    <Share2 size={18} />
                  </button>
                </div>
              </div>

              {/* Stats */}
              <div className="flex flex-wrap items-center gap-3 mt-3">
                <div className="flex items-center gap-1 px-2 py-1 rounded-md bg-success-50 dark:bg-success-500/10">
                  <Star size={13} className="text-success-600 fill-success-600" />
                  <span className="text-sm font-semibold text-success-700 dark:text-success-500">{restaurant.rating}</span>
                  <span className="text-xs text-[var(--text-muted)]">({formatReviewCount(restaurant.reviewCount)})</span>
                </div>

                <span className="flex items-center gap-1 text-sm text-[var(--text-secondary)]">
                  <Clock size={14} />
                  {restaurant.estimatedDeliveryMin}-{restaurant.estimatedDeliveryMax} min
                </span>

                <span className="flex items-center gap-1 text-sm text-[var(--text-secondary)]">
                  <MapPin size={14} />
                  {restaurant.address || 'Shahbad Markanda'}
                </span>

                <span className="text-sm text-[var(--text-secondary)]">
                  ₹{formatMoney(restaurant.deliveryFee)} delivery
                </span>

                <span className="text-sm text-[var(--text-muted)]">{restaurant.priceRange}</span>

                {restaurant.isVegetarian && (
                  <Badge variant="success" size="sm">
                    <Leaf size={11} className="mr-1" />
                    Pure Veg
                  </Badge>
                )}

                <Badge variant={restaurant.isOpen ? 'success' : 'error'} size="sm">
                  {restaurant.isOpen ? 'Open now' : 'Closed'}
                </Badge>
              </div>
            </div>
          </motion.div>
        </div>
      </div>
    </motion.section>
  )
}
