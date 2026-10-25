import { motion } from 'framer-motion'
import { cn } from '@/utils'

interface MenuNavigationProps {
  categories: string[]
  activeCategory: string
  onCategoryClick: (category: string) => void
}

export function MenuNavigation({ categories, activeCategory, onCategoryClick }: MenuNavigationProps) {
  return (
    <div className="sticky top-16 bg-[var(--surface-primary)]/95 backdrop-blur-md border-b border-[var(--border-secondary)] py-3 -mx-4 px-4 sm:-mx-6 sm:px-6 lg:-mx-8 lg:px-8" style={{ zIndex: 40 }}>
      <nav
        className="flex gap-1 overflow-x-auto scrollbar-hide"
        role="tablist"
        aria-label="Menu categories"
      >
        {categories.map((category) => {
          const isActive = category === activeCategory
          return (
            <button
              key={category}
              type="button"
              role="tab"
              aria-selected={isActive}
              onClick={() => onCategoryClick(category)}
              className={cn(
                'relative flex-shrink-0 px-4 py-2 rounded-lg text-sm font-medium transition-colors duration-200 whitespace-nowrap',
                isActive
                  ? 'text-primary-500'
                  : 'text-[var(--text-secondary)] hover:text-[var(--text-primary)]'
              )}
            >
              {category}
              {isActive && (
                <motion.div
                  layoutId="menu-category-active"
                  className="absolute inset-0 rounded-lg bg-primary-50 dark:bg-primary-950/20 -z-10"
                  transition={{ type: 'spring', stiffness: 500, damping: 35 }}
                />
              )}
            </button>
          )
        })}
      </nav>
    </div>
  )
}
