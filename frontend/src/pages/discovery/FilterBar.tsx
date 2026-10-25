import { useState, useRef, useEffect } from 'react'
import { motion, AnimatePresence } from 'framer-motion'
import { SlidersHorizontal, ChevronDown, X, Star, Clock, MapPin } from 'lucide-react'
import { Button } from '@/components/ui'
import { cn } from '@/utils'
import { scaleVariants, fadeInVariants } from '@/animations'
import { sortOptions, type SortOption, type Filters, defaultFilters } from './data'

interface FilterBarProps {
  sort: SortOption
  onSortChange: (sort: SortOption) => void
  filters: Filters
  onFiltersChange: (filters: Filters) => void
  resultCount: number
}

function SortDropdown({ value, onChange }: { value: SortOption; onChange: (v: SortOption) => void }) {
  const [open, setOpen] = useState(false)
  const ref = useRef<HTMLDivElement>(null)

  useEffect(() => {
    if (!open) return
    const handler = (e: MouseEvent) => {
      if (ref.current && !ref.current.contains(e.target as Node)) setOpen(false)
    }
    document.addEventListener('mousedown', handler)
    return () => document.removeEventListener('mousedown', handler)
  }, [open])

  const selectedLabel = sortOptions.find((o) => o.value === value)?.label

  return (
    <div ref={ref} className="relative">
      <button
        type="button"
        onClick={() => setOpen(!open)}
        className={cn(
          'flex items-center gap-2 h-9 px-3 rounded-lg border border-[var(--border-primary)] bg-[var(--surface-elevated)] text-sm transition-all duration-200',
          'hover:border-[var(--text-muted)]',
          open && 'ring-2 ring-primary-500/20 border-primary-500'
        )}
        aria-expanded={open}
        aria-haspopup="listbox"
      >
        <span className="text-[var(--text-secondary)]">Sort:</span>
        <span className="text-[var(--text-primary)] font-medium">{selectedLabel}</span>
        <ChevronDown size={14} className={cn('text-[var(--text-tertiary)] transition-transform', open && 'rotate-180')} />
      </button>

      <AnimatePresence>
        {open && (
          <motion.div
            className="absolute top-full left-0 mt-1.5 w-52 rounded-xl border border-[var(--border-primary)] bg-[var(--surface-elevated)] shadow-lg overflow-hidden"
            style={{ zIndex: 50 }}
            variants={scaleVariants}
            initial="initial"
            animate="animate"
            exit="exit"
            role="listbox"
          >
            <div className="py-1.5">
              {sortOptions.map((option) => (
                <button
                  key={option.value}
                  type="button"
                  onClick={() => { onChange(option.value); setOpen(false) }}
                  className={cn(
                    'w-full px-3.5 py-2 text-sm text-left transition-colors',
                    'hover:bg-[var(--interactive-hover)]',
                    option.value === value
                      ? 'text-primary-500 font-medium'
                      : 'text-[var(--text-primary)]'
                  )}
                  role="option"
                  aria-selected={option.value === value}
                >
                  {option.label}
                </button>
              ))}
            </div>
          </motion.div>
        )}
      </AnimatePresence>
    </div>
  )
}

function FilterChip({
  label,
  active,
  onClick,
  icon,
}: {
  label: string
  active: boolean
  onClick: () => void
  icon?: React.ReactNode
}) {
  return (
    <button
      type="button"
      onClick={onClick}
      className={cn(
        'flex items-center gap-1.5 h-9 px-3 rounded-lg border text-sm font-medium transition-all duration-200 whitespace-nowrap',
        active
          ? 'bg-primary-50 dark:bg-primary-950/20 text-primary-600 dark:text-primary-400 border-primary-200 dark:border-primary-800'
          : 'bg-[var(--surface-elevated)] text-[var(--text-secondary)] border-[var(--border-primary)] hover:border-[var(--text-muted)]'
      )}
    >
      {icon}
      {label}
    </button>
  )
}

export function FilterBar({ sort, onSortChange, filters, onFiltersChange, resultCount }: FilterBarProps) {
  const [mobileOpen, setMobileOpen] = useState(false)

  const activeFilterCount = [
    filters.minRating !== null,
    filters.maxDeliveryTime !== null,
    filters.maxDistance !== null,
    filters.priceRange.length > 0,
    filters.vegetarianOnly,
    filters.offersOnly,
  ].filter(Boolean).length

  const toggleRating = () => {
    onFiltersChange({
      ...filters,
      minRating: filters.minRating === 4.5 ? null : 4.5,
    })
  }

  const toggleDeliveryTime = () => {
    onFiltersChange({
      ...filters,
      maxDeliveryTime: filters.maxDeliveryTime === 30 ? null : 30,
    })
  }

  const toggleDistance = () => {
    onFiltersChange({
      ...filters,
      maxDistance: filters.maxDistance === 3 ? null : 3,
    })
  }

  const toggleVegetarian = () => {
    onFiltersChange({ ...filters, vegetarianOnly: !filters.vegetarianOnly })
  }

  const toggleOffers = () => {
    onFiltersChange({ ...filters, offersOnly: !filters.offersOnly })
  }

  const clearFilters = () => {
    onFiltersChange(defaultFilters)
  }

  const filterContent = (
    <>
      <FilterChip
        label="Rating 4.5+"
        active={filters.minRating === 4.5}
        onClick={toggleRating}
        icon={<Star size={13} />}
      />
      <FilterChip
        label="Under 30 min"
        active={filters.maxDeliveryTime === 30}
        onClick={toggleDeliveryTime}
        icon={<Clock size={13} />}
      />
      <FilterChip
        label="Within 3 km"
        active={filters.maxDistance === 3}
        onClick={toggleDistance}
        icon={<MapPin size={13} />}
      />
      <FilterChip
        label="Vegetarian"
        active={filters.vegetarianOnly}
        onClick={toggleVegetarian}
      />
      <FilterChip
        label="Offers"
        active={filters.offersOnly}
        onClick={toggleOffers}
      />
    </>
  )

  return (
    <>
      {/* Desktop/Tablet filter bar */}
      <div className="flex items-center justify-between gap-4 flex-wrap">
        <div className="flex items-center gap-2 flex-wrap">
          <SortDropdown value={sort} onChange={onSortChange} />

          {/* Desktop filters */}
          <div className="hidden sm:flex items-center gap-2">
            {filterContent}
          </div>

          {/* Mobile filter button */}
          <button
            type="button"
            onClick={() => setMobileOpen(true)}
            className="sm:hidden flex items-center gap-1.5 h-9 px-3 rounded-lg border border-[var(--border-primary)] bg-[var(--surface-elevated)] text-sm font-medium text-[var(--text-secondary)] transition-colors hover:border-[var(--text-muted)]"
          >
            <SlidersHorizontal size={14} />
            Filters
            {activeFilterCount > 0 && (
              <span className="w-5 h-5 rounded-full bg-primary-500 text-white text-[10px] font-bold flex items-center justify-center">
                {activeFilterCount}
              </span>
            )}
          </button>

          {activeFilterCount > 0 && (
            <button
              type="button"
              onClick={clearFilters}
              className="text-xs text-primary-500 hover:text-primary-600 font-medium transition-colors"
            >
              Clear all
            </button>
          )}
        </div>

        <p className="text-sm text-[var(--text-tertiary)]">
          <span className="font-medium text-[var(--text-primary)]">{resultCount}</span> restaurants found
        </p>
      </div>

      {/* Mobile bottom sheet */}
      <AnimatePresence>
        {mobileOpen && (
          <>
            <motion.div
              className="fixed inset-0 bg-[var(--surface-overlay)] sm:hidden"
              style={{ zIndex: 200 }}
              variants={fadeInVariants}
              initial="initial"
              animate="animate"
              exit="exit"
              onClick={() => setMobileOpen(false)}
            />
            <motion.div
              className="fixed bottom-0 left-0 right-0 bg-[var(--surface-elevated)] border-t border-[var(--border-primary)] rounded-t-2xl p-6 sm:hidden"
              style={{ zIndex: 201 }}
              initial={{ y: '100%' }}
              animate={{ y: 0 }}
              exit={{ y: '100%' }}
              transition={{ type: 'spring', stiffness: 400, damping: 35 }}
            >
              <div className="flex items-center justify-between mb-5">
                <h3 className="text-lg font-semibold text-[var(--text-primary)]">Filters</h3>
                <button
                  type="button"
                  onClick={() => setMobileOpen(false)}
                  className="p-1.5 rounded-lg text-[var(--text-tertiary)] hover:bg-[var(--interactive-hover)]"
                  aria-label="Close filters"
                >
                  <X size={18} />
                </button>
              </div>

              <div className="flex flex-wrap gap-2.5 mb-6">
                {filterContent}
              </div>

              <div className="flex gap-3">
                <Button variant="ghost" onClick={clearFilters} fullWidth>
                  Clear
                </Button>
                <Button onClick={() => setMobileOpen(false)} fullWidth>
                  Show results ({resultCount})
                </Button>
              </div>
            </motion.div>
          </>
        )}
      </AnimatePresence>
    </>
  )
}
