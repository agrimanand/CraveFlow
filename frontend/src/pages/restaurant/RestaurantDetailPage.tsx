import { formatMoney } from '@/utils/pricing';
import { useState, useMemo, useCallback, useEffect } from 'react'
import { useParams, Link } from 'react-router-dom'
import { motion } from 'framer-motion'
import { ChevronRight, Search, X, Copy, Check, Clock, MapPin, Info, Loader2 } from 'lucide-react'
import { Badge, Button } from '@/components/ui'
import { PageTransition } from '@/components/common'
import { CartPreview } from '@/components/cart'
import { staggerContainer, staggerItem } from '@/animations'
import { RestaurantHero } from './RestaurantHero'
import { MenuNavigation } from './MenuNavigation'
import { MenuItemCard } from './MenuItemCard'
import { FoodItemModal } from './FoodItemModal'
import { ReviewsPreview } from './ReviewsPreview'
import type { ReviewData } from './data'
import { restaurantApi } from '@/api/restaurants'
import type { RestaurantDetailResponse, MenuResponse, FoodItemResponse } from '@/types'

export function RestaurantDetailPage() {
  const { id } = useParams<{ id: string }>()
  
  const [restaurant, setRestaurant] = useState<RestaurantDetailResponse | null>(null)
  const [menu, setMenu] = useState<MenuResponse | null>(null)
  const [reviews, setReviews] = useState<ReviewData[]>([])
  const [isLoading, setIsLoading] = useState(true)

  const [activeCategory, setActiveCategory] = useState<string>('All')
  const [menuSearch, setMenuSearch] = useState('')
  const [selectedItem, setSelectedItem] = useState<FoodItemResponse | null>(null)
  const [offerCopied, setOfferCopied] = useState(false)
  const [aboutExpanded, setAboutExpanded] = useState(false)

  const [error, setError] = useState<string | null>(null)

  useEffect(() => {
    if (!id) return
    const fetchData = async () => {
      try {
        setIsLoading(true)
        setError(null)
        const [restData, menuData, reviewsData] = await Promise.all([
          restaurantApi.getRestaurantById(id),
          restaurantApi.getRestaurantMenu(id),
          restaurantApi.getRestaurantReviews(id).catch(() => ({ content: [] })),
        ])
        setRestaurant(restData)
        setMenu(menuData)
        const mappedReviews: ReviewData[] = ((reviewsData as any)?.content || []).map((r: any) => ({
          id: r.id,
          name: r.customerName || 'Anonymous Customer',
          rating: r.rating || 5,
          review: r.comment || 'Great food and timely delivery!',
          date: r.createdAt ? new Date(r.createdAt).toLocaleDateString() : 'Recently',
        }))
        setReviews(mappedReviews)
        setActiveCategory('All')
      } catch (err: any) {
        console.error('Failed to fetch restaurant details', err)
        setError('No restaurant found or invalid ID.')
      } finally {
        setIsLoading(false)
      }
    }
    fetchData()
  }, [id])

  // All category names including 'All'
  const menuCategoryNames = useMemo(() => {
    if (!menu || !menu.categories || menu.categories.length === 0) return []
    return ['All', ...menu.categories.map((c) => c.name)]
  }, [menu])

  // Filtered categories and their items for active category or search
  const displayCategories = useMemo(() => {
    if (!menu || !menu.categories) return []

    // 1. Search across all categories and food items
    if (menuSearch.trim()) {
      const query = menuSearch.toLowerCase().trim()
      return menu.categories
        .map((cat) => ({
          ...cat,
          items: (cat.items || []).filter(
            (item) =>
              item.name.toLowerCase().includes(query) ||
              item.description?.toLowerCase().includes(query)
          ),
        }))
        .filter((cat) => cat.items.length > 0)
    }

    // 2. 'All' tab displays all categories
    if (activeCategory === 'All' || !activeCategory) {
      return menu.categories
    }

    // 3. Specific category tab
    return menu.categories.filter((cat) => cat.name === activeCategory)
  }, [menu, menuSearch, activeCategory])

  const totalMatchingItems = useMemo(() => {
    return displayCategories.reduce((sum, cat) => sum + cat.items.length, 0)
  }, [displayCategories])

  const handleCategoryClick = useCallback((categoryName: string) => {
    setActiveCategory(categoryName)
    setMenuSearch('')
  }, [])

  const handleCopyCode = useCallback(() => {
    if (!restaurant?.offerText) return
    // Assuming offerText might contain code or just mock for now
    navigator.clipboard.writeText('CRAVE50')
    setOfferCopied(true)
    setTimeout(() => setOfferCopied(false), 2000)
  }, [restaurant])

  if (isLoading) {
    return (
      <div className="flex h-screen items-center justify-center">
        <Loader2 className="animate-spin text-primary-500" size={40} />
      </div>
    )
  }

  if (error || !restaurant || !menu) {
    return (
      <div className="flex flex-col h-screen items-center justify-center">
        <h2 className="text-xl font-bold text-[var(--text-primary)] mb-2">No restaurant found</h2>
        <p className="text-[var(--text-secondary)] mb-6">The restaurant you are looking for does not exist.</p>
        <Link to="/restaurants">
          <Button>Browse Restaurants</Button>
        </Link>
      </div>
    )
  }

  return (
    <PageTransition>
      {/* Hero */}
      <RestaurantHero restaurant={restaurant} />

      <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8">
        {/* Breadcrumb */}
        <nav className="flex items-center gap-1.5 text-xs text-[var(--text-muted)] mt-6 mb-4" aria-label="Breadcrumb">
          <Link to="/" className="hover:text-[var(--text-primary)] transition-colors">Home</Link>
          <ChevronRight size={12} />
          <Link to="/restaurants" className="hover:text-[var(--text-primary)] transition-colors">Restaurants</Link>
          <ChevronRight size={12} />
          <span className="text-[var(--text-primary)] font-medium">{restaurant.name}</span>
        </nav>

        {/* Restaurant info */}
        <motion.div
          className="mb-6"
          initial={{ opacity: 0, y: 10 }}
          animate={{ opacity: 1, y: 0 }}
          transition={{ delay: 0.3 }}
        >
          <div className="grid grid-cols-1 sm:grid-cols-3 gap-3 mb-4">
            <div className="flex items-center gap-2.5 p-3 rounded-xl border border-[var(--border-primary)] bg-[var(--surface-elevated)]">
              <Clock size={16} className="text-[var(--text-tertiary)]" />
              <div>
                <p className="text-xs text-[var(--text-muted)]">Opening hours</p>
                <p className="text-sm text-[var(--text-primary)]">{restaurant.openingHours}</p>
              </div>
            </div>
            <div className="flex items-center gap-2.5 p-3 rounded-xl border border-[var(--border-primary)] bg-[var(--surface-elevated)]">
              <MapPin size={16} className="text-[var(--text-tertiary)]" />
              <div>
                <p className="text-xs text-[var(--text-muted)]">Address</p>
                <p className="text-sm text-[var(--text-primary)] truncate">{restaurant.address}</p>
              </div>
            </div>
            <div className="flex items-center gap-2.5 p-3 rounded-xl border border-[var(--border-primary)] bg-[var(--surface-elevated)]">
              <Info size={16} className="text-[var(--text-tertiary)]" />
              <div>
                <p className="text-xs text-[var(--text-muted)]">Delivery fee</p>
                <p className="text-sm text-[var(--text-primary)]">₹{formatMoney(restaurant.deliveryFee)} • {restaurant.estimatedDeliveryMin}-{restaurant.estimatedDeliveryMax} min</p>
              </div>
            </div>
          </div>

          {/* About */}
          <div className="mb-4">
            <button
              type="button"
              onClick={() => setAboutExpanded(!aboutExpanded)}
              className="text-sm text-primary-500 hover:text-primary-600 font-medium transition-colors"
            >
              {aboutExpanded ? 'Show less' : 'About this restaurant'}
            </button>
            {aboutExpanded && (
              <motion.p
                initial={{ opacity: 0, height: 0 }}
                animate={{ opacity: 1, height: 'auto' }}
                className="text-sm text-[var(--text-tertiary)] leading-relaxed mt-2 max-w-2xl"
              >
                {restaurant.description}
              </motion.p>
            )}
          </div>
        </motion.div>

        {/* Offer banner */}
        {restaurant.hasOffer && (
          <motion.div
            className="mb-6 flex items-center justify-between gap-3 p-4 rounded-xl border border-primary-200 dark:border-primary-800 bg-primary-50 dark:bg-primary-950/20"
            initial={{ opacity: 0, y: 10 }}
            animate={{ opacity: 1, y: 0 }}
            transition={{ delay: 0.4 }}
          >
            <div className="flex items-center gap-3">
              <Badge variant="primary">Offer available</Badge>
              <span className="text-sm text-[var(--text-secondary)]">
                {restaurant.offerText}
              </span>
            </div>
            <Button
              variant="ghost"
              size="sm"
              onClick={handleCopyCode}
              leftIcon={offerCopied ? <Check size={14} /> : <Copy size={14} />}
              className="flex-shrink-0"
            >
              {offerCopied ? 'Copied!' : 'Copy Code'}
            </Button>
          </motion.div>
        )}

        {/* Menu search */}
        <div className="mb-2">
          <div className="relative max-w-md">
            <Search size={15} className="absolute left-3 top-1/2 -translate-y-1/2 text-[var(--text-muted)]" />
            <input
              type="text"
              value={menuSearch}
              onChange={(e) => setMenuSearch(e.target.value)}
              placeholder="Search in this menu..."
              className="w-full h-10 pl-9 pr-9 rounded-xl border border-[var(--border-primary)] bg-[var(--surface-elevated)] text-sm text-[var(--text-primary)] placeholder:text-[var(--text-muted)] focus:outline-none focus:ring-2 focus:ring-primary-500/20 focus:border-primary-500 transition-all"
              aria-label="Search menu items"
            />
            {menuSearch && (
              <button
                type="button"
                onClick={() => setMenuSearch('')}
                className="absolute right-3 top-1/2 -translate-y-1/2 text-[var(--text-muted)] hover:text-[var(--text-primary)]"
                aria-label="Clear search"
              >
                <X size={15} />
              </button>
            )}
          </div>
          {menuSearch && (
            <p className="text-xs text-[var(--text-muted)] mt-2">
              {totalMatchingItems} {totalMatchingItems === 1 ? 'item' : 'items'} found
            </p>
          )}
        </div>

        {/* Menu category navigation */}
        {!menuSearch && menuCategoryNames.length > 0 && (
          <MenuNavigation
            categories={menuCategoryNames}
            activeCategory={activeCategory}
            onCategoryClick={handleCategoryClick}
          />
        )}

        {/* Menu items grouped by category */}
        <div className="py-6 space-y-8">
          {displayCategories.length === 0 ? (
            <div className="text-center py-12">
              <p className="text-sm text-[var(--text-tertiary)]">No dishes found</p>
              <p className="text-xs text-[var(--text-muted)] mt-1">Try another search or select a different category.</p>
            </div>
          ) : (
            displayCategories.map((category) => (
              <section key={category.id || category.name} className="space-y-4">
                <div className="flex items-center gap-2 pb-2 border-b border-[var(--border-secondary)]">
                  <h2 className="text-lg font-bold text-[var(--text-primary)]">{category.name}</h2>
                  <span className="text-xs font-medium px-2 py-0.5 rounded-full bg-[var(--surface-secondary)] text-[var(--text-secondary)]">
                    {category.items.length} {category.items.length === 1 ? 'dish' : 'dishes'}
                  </span>
                </div>
                <motion.div
                  className="grid grid-cols-1 lg:grid-cols-2 gap-4"
                  variants={staggerContainer}
                  initial="initial"
                  animate="animate"
                  key={`${category.name}-${menuSearch}`}
                >
                  {category.items.map((item) => (
                    <motion.div key={item.id} variants={staggerItem}>
                      <MenuItemCard
                        item={item}
                        restaurantId={restaurant.id}
                        onOpenDetail={setSelectedItem}
                      />
                    </motion.div>
                  ))}
                </motion.div>
              </section>
            ))
          )}
        </div>

        {/* Reviews */}
        <ReviewsPreview
          reviews={reviews}
          rating={restaurant.rating}
          reviewCount={restaurant.reviewCount}
        />

        {/* Footer info */}
        <section className="py-8 border-t border-[var(--border-secondary)]">
          <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-6 text-sm">
            <div>
              <h3 className="font-semibold text-[var(--text-primary)] mb-2">Address</h3>
              <p className="text-[var(--text-tertiary)] leading-relaxed">{restaurant.address}</p>
            </div>
            <div>
              <h3 className="font-semibold text-[var(--text-primary)] mb-2">Hours</h3>
              <p className="text-[var(--text-tertiary)]">{restaurant.openingHours}</p>
            </div>
            <div>
              <h3 className="font-semibold text-[var(--text-primary)] mb-2">Delivery</h3>
              <p className="text-[var(--text-tertiary)]">₹{formatMoney(restaurant.deliveryFee)} fee • {restaurant.estimatedDeliveryMin}-{restaurant.estimatedDeliveryMax} min</p>
              <p className="text-[var(--text-tertiary)]">Min. order ₹149</p>
            </div>
            <div>
              <h3 className="font-semibold text-[var(--text-primary)] mb-2">Policies</h3>
              <p className="text-[var(--text-tertiary)]">Free delivery over ₹499</p>
              <p className="text-[var(--text-tertiary)]">No-contact delivery available</p>
            </div>
          </div>
        </section>
      </div>

      {/* Food item modal */}
      <FoodItemModal
        item={selectedItem}
        restaurantId={restaurant.id}
        onClose={() => setSelectedItem(null)}
      />

      {/* Cart preview */}
      <CartPreview />
    </PageTransition>
  )
}
