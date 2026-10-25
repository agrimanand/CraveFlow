import { useRef } from 'react'
import { motion } from 'framer-motion'
import { cn } from '@/utils'
import { categoryList, type CategoryName } from './data'

interface CategoryFilterProps {
  active: CategoryName
  onChange: (category: CategoryName) => void
}

const categoryImages: Record<string, string> = {
  All: '',
  Burgers: 'https://images.unsplash.com/photo-1568901346375-23c9450c58cd?w=80&h=80&fit=crop&q=60',
  Pizza: 'https://images.unsplash.com/photo-1565299624946-b28f40a0ae38?w=80&h=80&fit=crop&q=60',
  Asian: 'https://images.unsplash.com/photo-1569718212165-3a8278d5f624?w=80&h=80&fit=crop&q=60',
  Indian: 'https://images.unsplash.com/photo-1585937421612-70a008356fbe?w=80&h=80&fit=crop&q=60',
  Mexican: 'https://images.unsplash.com/photo-1565299585323-38d6b0865b47?w=80&h=80&fit=crop&q=60',
  Sushi: 'https://images.unsplash.com/photo-1579871494447-9811cf80d66c?w=80&h=80&fit=crop&q=60',
  Healthy: 'https://images.unsplash.com/photo-1512621776951-a57141f2eefd?w=80&h=80&fit=crop&q=60',
  Desserts: 'https://images.unsplash.com/photo-1551024601-bec78aea704b?w=80&h=80&fit=crop&q=60',
  Coffee: 'https://images.unsplash.com/photo-1509042239860-f550ce710b93?w=80&h=80&fit=crop&q=60',
}

export function CategoryFilter({ active, onChange }: CategoryFilterProps) {
  const scrollRef = useRef<HTMLDivElement>(null)

  return (
    <div
      ref={scrollRef}
      className="flex gap-3 overflow-x-auto pb-2 scrollbar-hide -mx-4 px-4 sm:mx-0 sm:px-0"
      role="tablist"
      aria-label="Filter by category"
    >
      {categoryList.map((category) => {
        const isActive = category === active
        const image = categoryImages[category]

        return (
          <button
            key={category}
            type="button"
            role="tab"
            aria-selected={isActive}
            onClick={() => onChange(category)}
            className={cn(
              'relative flex-shrink-0 flex items-center gap-2 px-4 py-2.5 rounded-xl text-sm font-medium transition-all duration-200 whitespace-nowrap border',
              isActive
                ? 'bg-primary-500 text-white border-primary-500 shadow-sm'
                : 'bg-[var(--surface-elevated)] text-[var(--text-secondary)] border-[var(--border-primary)] hover:border-[var(--text-muted)] hover:text-[var(--text-primary)]'
            )}
          >
            {image && (
              <img
                src={image}
                alt=""
                className="w-6 h-6 rounded-full object-cover"
                loading="lazy"
              />
            )}
            {category}
            {isActive && (
              <motion.div
                layoutId="active-category"
                className="absolute inset-0 rounded-xl bg-primary-500 -z-10"
                transition={{ type: 'spring', stiffness: 500, damping: 35 }}
              />
            )}
          </button>
        )
      })}
    </div>
  )
}
