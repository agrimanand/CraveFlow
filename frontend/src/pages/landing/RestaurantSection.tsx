import { useState, useEffect } from 'react'
import { Link } from 'react-router-dom'
import { motion, AnimatePresence } from 'framer-motion'
import { ArrowRight } from 'lucide-react'
import { Button } from '@/components/ui'
import { staggerContainer } from '@/animations'
import { cn } from '@/utils'
import { restaurantApi } from '@/api/restaurants'
import type { RestaurantResponse } from '@/types'
import { RestaurantCard } from '../discovery/RestaurantCard'
import { RestaurantGridSkeleton } from '../discovery/RestaurantSkeleton'

export function RestaurantSection() {
  const [restaurants, setRestaurants] = useState<RestaurantResponse[]>([])
  const [isLoading, setIsLoading] = useState(true)

  useEffect(() => {
    const fetchPopular = async () => {
      try {
        setIsLoading(true)
        const res = await restaurantApi.getRestaurants({ sort: 'recommended', size: 6 })
        setRestaurants(res.content)
      } catch (error) {
        console.error('Failed to fetch popular restaurants', error)
      } finally {
        setIsLoading(false)
      }
    }
    fetchPopular()
  }, [])

  return (
    <section className={cn(
      'max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 py-16 sm:py-20',
      'border-t border-[var(--border-secondary)]'
    )}>
      <motion.div
        className="flex items-end justify-between gap-4 mb-8"
        initial={{ opacity: 0, y: 20 }}
        whileInView={{ opacity: 1, y: 0 }}
        viewport={{ once: true, margin: '-80px' }}
        transition={{ duration: 0.5, ease: [0.16, 1, 0.3, 1] }}
      >
        <div>
          <h2 className="text-2xl sm:text-3xl font-bold text-[var(--text-primary)]">
            Popular near you
          </h2>
          <p className="text-sm text-[var(--text-tertiary)] mt-1.5">
            Top-rated places delivering right now.
          </p>
        </div>
        <Link to="/restaurants" className="hidden sm:block">
          <Button variant="ghost" size="sm" rightIcon={<ArrowRight size={14} />}>
            View all restaurants
          </Button>
        </Link>
      </motion.div>

      {isLoading ? (
        <RestaurantGridSkeleton />
      ) : (
        <motion.div
          className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-3 gap-5"
          variants={staggerContainer}
          initial="initial"
          whileInView="animate"
          viewport={{ once: true, margin: '-50px' }}
        >
          <AnimatePresence mode="popLayout">
            {restaurants.map((restaurant) => (
              <RestaurantCard key={restaurant.id} restaurant={restaurant} />
            ))}
          </AnimatePresence>
        </motion.div>
      )}

      <div className="sm:hidden mt-6 text-center">
        <Link to="/restaurants">
          <Button variant="outline" size="sm" rightIcon={<ArrowRight size={14} />}>
            View all restaurants
          </Button>
        </Link>
      </div>
    </section>
  )
}
