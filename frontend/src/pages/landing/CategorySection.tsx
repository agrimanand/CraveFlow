import { motion } from 'framer-motion'
import { staggerContainer, staggerItem } from '@/animations'

const categories = [
  {
    name: 'Burgers',
    emoji: '🍔',
    image: 'https://images.unsplash.com/photo-1568901346375-23c9450c58cd?w=300&h=300&fit=crop&q=80',
  },
  {
    name: 'Pizza',
    emoji: '🍕',
    image: 'https://images.unsplash.com/photo-1565299624946-b28f40a0ae38?w=300&h=300&fit=crop&q=80',
  },
  {
    name: 'Asian',
    emoji: '🍜',
    image: 'https://images.unsplash.com/photo-1569718212165-3a8278d5f624?w=300&h=300&fit=crop&q=80',
  },
  {
    name: 'Mexican',
    emoji: '🌮',
    image: 'https://images.unsplash.com/photo-1565299585323-38d6b0865b47?w=300&h=300&fit=crop&q=80',
  },
  {
    name: 'Sushi',
    emoji: '🍣',
    image: 'https://images.unsplash.com/photo-1579871494447-9811cf80d66c?w=300&h=300&fit=crop&q=80',
  },
  {
    name: 'Healthy',
    emoji: '🥗',
    image: 'https://images.unsplash.com/photo-1512621776951-a57141f2eefd?w=300&h=300&fit=crop&q=80',
  },
  {
    name: 'Desserts',
    emoji: '🍰',
    image: 'https://images.unsplash.com/photo-1551024601-bec78aea704b?w=300&h=300&fit=crop&q=80',
  },
  {
    name: 'Coffee',
    emoji: '☕',
    image: 'https://images.unsplash.com/photo-1509042239860-f550ce710b93?w=300&h=300&fit=crop&q=80',
  },
]

import { useNavigate } from 'react-router-dom'

function CategoryCard({ category }: { category: typeof categories[0] }) {
  const navigate = useNavigate()

  return (
    <motion.div
      variants={staggerItem}
      whileHover={{ y: -4 }}
      transition={{ duration: 0.2 }}
      className="group cursor-pointer"
      onClick={() => navigate(`/restaurants?category=${encodeURIComponent(category.name)}`)}
    >
      <div className="relative w-full aspect-square rounded-2xl overflow-hidden mb-3 bg-[var(--surface-tertiary)]">
        <img
          src={category.image}
          alt={category.name}
          className="w-full h-full object-cover transition-transform duration-300 group-hover:scale-110"
          loading="lazy"
        />
        <div className="absolute inset-0 bg-black/0 group-hover:bg-black/20 transition-colors duration-300" />
        <div className="absolute inset-0 flex items-center justify-center opacity-0 group-hover:opacity-100 transition-opacity duration-300">
          <span className="text-3xl">{category.emoji}</span>
        </div>
      </div>
      <p className="text-sm font-medium text-[var(--text-primary)] text-center">
        {category.name}
      </p>
    </motion.div>
  )
}

export function CategorySection() {
  return (
    <section className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 py-16 sm:py-20">
      <motion.div
        initial={{ opacity: 0, y: 20 }}
        whileInView={{ opacity: 1, y: 0 }}
        viewport={{ once: true, margin: '-80px' }}
        transition={{ duration: 0.5, ease: [0.16, 1, 0.3, 1] }}
      >
        <h2 className="text-2xl sm:text-3xl font-bold text-[var(--text-primary)]">
          What's on your mind?
        </h2>
      </motion.div>

      <motion.div
        className="mt-8 grid grid-cols-4 sm:grid-cols-4 md:grid-cols-8 gap-4 sm:gap-5"
        variants={staggerContainer}
        initial="initial"
        whileInView="animate"
        viewport={{ once: true, margin: '-50px' }}
      >
        {categories.map((category) => (
          <CategoryCard key={category.name} category={category} />
        ))}
      </motion.div>
    </section>
  )
}
