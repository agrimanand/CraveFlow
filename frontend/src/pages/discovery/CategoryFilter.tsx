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
  'North Indian and Mughlai': 'https://images.unsplash.com/photo-1585937421612-70a008356fbe?w=80&h=80&fit=crop&q=60',
  'Punjabi and Tandoori': 'https://images.unsplash.com/photo-1626777552726-4a6b54c97e46?w=80&h=80&fit=crop&q=60',
  Biryani: 'https://images.unsplash.com/photo-1563379091339-03b21ab4a4f8?w=80&h=80&fit=crop&q=60',
  'South Indian': 'https://images.unsplash.com/photo-1610192244261-3f33de3f55e4?w=80&h=80&fit=crop&q=60',
  Pizza: 'https://images.unsplash.com/photo-1513104890138-7c749659a591?w=80&h=80&fit=crop&q=60',
  'Italian and Pasta': 'https://images.unsplash.com/photo-1551183053-bf91a1d81141?w=80&h=80&fit=crop&q=60',
  'Burgers and American Fast Food': 'https://images.unsplash.com/photo-1568901346375-23c9450c58cd?w=80&h=80&fit=crop&q=60',
  Chinese: 'https://images.unsplash.com/photo-1525755662778-989d0524087e?w=80&h=80&fit=crop&q=60',
  'Asian and Sushi': 'https://images.unsplash.com/photo-1579871494447-9811cf80d66c?w=80&h=80&fit=crop&q=60',
  'Momos and Tibetan': 'https://images.unsplash.com/photo-1625398407796-82650a8c135f?w=80&h=80&fit=crop&q=60',
  'Rolls and Wraps': 'https://images.unsplash.com/photo-1626777552726-4a6b54c97e46?w=80&h=80&fit=crop&q=60',
  'Street Food and Chaat': 'https://images.unsplash.com/photo-1601050690597-df0568f70950?w=80&h=80&fit=crop&q=60',
  'Dhaba and Thali': 'https://images.unsplash.com/photo-1546833999-b9f581a1996d?w=80&h=80&fit=crop&q=60',
  'Kebab and Grill': 'https://images.unsplash.com/photo-1544025162-d76694265947?w=80&h=80&fit=crop&q=60',
  'Café and Sandwiches': 'https://images.unsplash.com/photo-1501339847302-ac426a4a7cbb?w=80&h=80&fit=crop&q=60',
  Bakery: 'https://images.unsplash.com/photo-1509440159596-0249088772ff?w=80&h=80&fit=crop&q=60',
  'Desserts and Ice Cream': 'https://images.unsplash.com/photo-1551024709-8f23befc6f87?w=80&h=80&fit=crop&q=60',
  'Healthy Food and Beverages': 'https://images.unsplash.com/photo-1540420773420-3366772f4999?w=80&h=80&fit=crop&q=60',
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
