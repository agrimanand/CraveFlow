import { useState, useCallback, useEffect } from 'react'
import { Link, useSearchParams } from 'react-router-dom'
import { motion, AnimatePresence } from 'framer-motion'
import { ChevronRight, MapPin } from 'lucide-react'
import { Button } from '@/components/ui'
import { PageTransition } from '@/components/common'
import { staggerContainer } from '@/animations'
import { SearchBar } from './SearchBar'
import { CategoryFilter } from './CategoryFilter'
import { FilterBar } from './FilterBar'
import { RestaurantCard } from './RestaurantCard'
import { RestaurantGridSkeleton } from './RestaurantSkeleton'
import { EmptySearchState } from './EmptySearchState'
import { defaultFilters, normalizeCategory, type CategoryName, type SortOption, type Filters } from './data'
import { restaurantApi } from '@/api/restaurants'
import type { RestaurantResponse } from '@/types'

const ITEMS_PER_PAGE = 12

export function RestaurantsPage() {
  const [searchParams, setSearchParams] = useSearchParams()
  const initialQuery = searchParams.get('query') || ''
  const initialCategory = normalizeCategory(searchParams.get('category'))

  const [search, setSearch] = useState(initialQuery)
  const [category, setCategory] = useState<CategoryName>(initialCategory)
  const [sort, setSort] = useState<SortOption>('recommended')
  const [filters, setFilters] = useState<Filters>(defaultFilters)
  
  const [restaurants, setRestaurants] = useState<RestaurantResponse[]>([])
  const [page, setPage] = useState(0)
  const [hasMore, setHasMore] = useState(false)
  const [isLoading, setIsLoading] = useState(true)
  const [totalElements, setTotalElements] = useState(0)

  const fetchRestaurants = async (resetPage = false) => {
    try {
      const currentPage = resetPage ? 0 : page
      if (resetPage) {
        setIsLoading(true)
        setRestaurants([])
      }

      const params: any = {
        page: currentPage,
        size: ITEMS_PER_PAGE,
      }

      // Add text search if present
      if (search.trim()) params.query = search.trim()

      // Add cuisine/category filter if not 'All'
      if (category !== 'All') params.cuisine = category
      
      switch (sort) {
        case 'rating': params.sort = 'rating'; break;
        case 'fastest': params.sort = 'fastest'; break;
        case 'nearest': params.sort = 'nearest'; break;
        case 'price-low': params.sort = 'price'; break;
      }

      if (filters.minRating) params.rating = filters.minRating
      if (filters.maxDeliveryTime) params.maxDeliveryTime = filters.maxDeliveryTime
      if (filters.vegetarianOnly) params.vegetarianOnly = true

      // Always use getRestaurants — it supports both query and cuisine simultaneously.
      // searchRestaurants (/search endpoint) doesn't support cuisine filtering.
      const res = await restaurantApi.getRestaurants(params)

      setRestaurants(prev => resetPage ? res.content : [...prev, ...res.content])
      setHasMore(res.hasNext)
      setTotalElements(res.totalElements)
      setPage(currentPage + 1)
    } catch (error) {
      console.error('Failed to fetch restaurants', error)
    } finally {
      setIsLoading(false)
    }
  }

  // Sync incoming URL search params change into state
  useEffect(() => {
    const paramCat = searchParams.get('category')
    const paramQ = searchParams.get('query')
    if (paramCat !== null) {
      setCategory(normalizeCategory(paramCat))
    }
    if (paramQ !== null) {
      setSearch(paramQ)
    }
  }, [searchParams])

  // Effect to reset and fetch when filters change
  useEffect(() => {
    const timer = setTimeout(() => {
      fetchRestaurants(true)
    }, 300) // debounce
    return () => clearTimeout(timer)
  }, [search, category, sort, filters])

  // Sync state to URL params if needed
  useEffect(() => {
    const params = new URLSearchParams()
    if (search) params.set('query', search)
    if (category !== 'All') params.set('category', category)
    setSearchParams(params, { replace: true })
  }, [search, category, setSearchParams])

  const handleLoadMore = useCallback(() => {
    fetchRestaurants(false)
  }, [page, search, category, sort, filters])

  const handleClearSearch = useCallback(() => {
    setSearch('')
    setCategory('All')
    setFilters(defaultFilters)
  }, [])

  return (
    <PageTransition>
      <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 py-6 sm:py-8">
        {/* Breadcrumb */}
        <nav className="flex items-center gap-1.5 text-xs text-[var(--text-muted)] mb-6" aria-label="Breadcrumb">
          <Link to="/" className="hover:text-[var(--text-primary)] transition-colors">Home</Link>
          <ChevronRight size={12} />
          <span className="text-[var(--text-primary)] font-medium">Restaurants</span>
        </nav>

        {/* Header */}
        <div className="mb-6 flex flex-col sm:flex-row sm:items-center justify-between gap-4">
          <div>
            <h1 className="text-2xl sm:text-3xl font-bold text-[var(--text-primary)]">
              Restaurants in Shahbad Markanda
            </h1>
            <p className="text-sm text-[var(--text-tertiary)] mt-1.5 flex items-center gap-1.5">
              <span>Serving</span>
              <span className="font-semibold text-primary-600 dark:text-primary-400 flex items-center gap-1">
                <MapPin size={14} />
                Shahbad Markanda, Haryana (136135)
              </span>
            </p>
          </div>
        </div>

        {/* Search */}
        <SearchBar value={search} onChange={setSearch} className="mb-6" />

        {/* Category navigation */}
        <div className="mb-6">
          <CategoryFilter active={category} onChange={setCategory} />
        </div>

        {/* Filter bar */}
        <div className="mb-6 sticky top-16 bg-[var(--surface-primary)]/95 backdrop-blur-md py-3 -mx-4 px-4 sm:-mx-6 sm:px-6 lg:-mx-8 lg:px-8 border-b border-[var(--border-secondary)]" style={{ zIndex: 40 }}>
          <FilterBar
            sort={sort}
            onSortChange={setSort}
            filters={filters}
            onFiltersChange={setFilters}
            resultCount={totalElements}
          />
        </div>

        {/* Content */}
        {isLoading && restaurants.length === 0 ? (
          <RestaurantGridSkeleton />
        ) : restaurants.length === 0 ? (
          <EmptySearchState query={search || category} onClear={handleClearSearch} />
        ) : (
          <>
            <motion.div
              className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-3 gap-5"
              variants={staggerContainer}
              initial="initial"
              animate="animate"
              key={`${search}-${category}-${sort}-${JSON.stringify(filters)}`}
            >
              <AnimatePresence mode="popLayout">
                {restaurants.map((restaurant) => (
                  <RestaurantCard key={restaurant.id} restaurant={restaurant} />
                ))}
              </AnimatePresence>
            </motion.div>

            {/* Load more */}
            {hasMore && (
              <motion.div
                className="text-center mt-10"
                initial={{ opacity: 0 }}
                animate={{ opacity: 1 }}
                transition={{ delay: 0.3 }}
              >
                <Button variant="secondary" onClick={handleLoadMore} isLoading={isLoading}>
                  Load more restaurants
                </Button>
              </motion.div>
            )}
          </>
        )}
      </div>
    </PageTransition>
  )
}
