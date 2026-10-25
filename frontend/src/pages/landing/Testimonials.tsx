import { motion } from 'framer-motion'
import { Star } from 'lucide-react'
import { Avatar } from '@/components/ui'
import { staggerContainer, staggerItem } from '@/animations'

const testimonials = [
  {
    name: 'Aarushi Patel',
    rating: 5,
    review: 'Tracking my delivery in real time is actually addictive. The whole experience feels premium.',
    avatar: undefined,
  },
  {
    name: 'Karan Mehta',
    rating: 5,
    review: 'Fast delivery, great restaurant selection, and the app is buttery smooth. My go-to for ordering food.',
    avatar: undefined,
  },
  {
    name: 'Priya Sharma',
    rating: 4,
    review: 'Finally a delivery app that doesn\'t feel cluttered. Clean design, reliable service, and no surprises on pricing.',
    avatar: undefined,
  },
]

function TestimonialCard({ testimonial }: { testimonial: typeof testimonials[0] }) {
  return (
    <motion.div
      variants={staggerItem}
      className="rounded-2xl border border-[var(--border-primary)] bg-[var(--surface-elevated)] p-6 shadow-sm"
    >
      {/* Stars */}
      <div className="flex gap-0.5 mb-4">
        {Array.from({ length: testimonial.rating }).map((_, i) => (
          <Star key={i} size={14} className="text-warning-500 fill-warning-500" />
        ))}
        {Array.from({ length: 5 - testimonial.rating }).map((_, i) => (
          <Star key={`empty-${i}`} size={14} className="text-[var(--border-primary)]" />
        ))}
      </div>

      {/* Review */}
      <p className="text-sm text-[var(--text-secondary)] leading-relaxed mb-5">
        "{testimonial.review}"
      </p>

      {/* Author */}
      <div className="flex items-center gap-3">
        <Avatar name={testimonial.name} size="sm" />
        <span className="text-sm font-medium text-[var(--text-primary)]">
          {testimonial.name}
        </span>
      </div>
    </motion.div>
  )
}

export function Testimonials() {
  return (
    <section className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 py-16 sm:py-20 border-t border-[var(--border-secondary)]">
      <motion.div
        className="text-center mb-10"
        initial={{ opacity: 0, y: 20 }}
        whileInView={{ opacity: 1, y: 0 }}
        viewport={{ once: true, margin: '-80px' }}
        transition={{ duration: 0.5, ease: [0.16, 1, 0.3, 1] }}
      >
        <h2 className="text-2xl sm:text-3xl font-bold text-[var(--text-primary)]">
          Loved by food enthusiasts
        </h2>
        <p className="text-sm text-[var(--text-tertiary)] mt-2">
          Here's what our users have to say.
        </p>
      </motion.div>

      <motion.div
        className="grid grid-cols-1 md:grid-cols-3 gap-5"
        variants={staggerContainer}
        initial="initial"
        whileInView="animate"
        viewport={{ once: true, margin: '-50px' }}
      >
        {testimonials.map((testimonial) => (
          <TestimonialCard key={testimonial.name} testimonial={testimonial} />
        ))}
      </motion.div>
    </section>
  )
}
