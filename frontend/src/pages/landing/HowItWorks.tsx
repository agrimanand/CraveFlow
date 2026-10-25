import { motion } from 'framer-motion'
import { Search, ShoppingBag, MapPin } from 'lucide-react'
import { staggerContainer, staggerItem } from '@/animations'

const steps = [
  {
    number: '01',
    title: 'Discover',
    description: 'Find restaurants and dishes near you.',
    icon: <Search size={24} />,
    color: 'bg-primary-100 dark:bg-primary-950/30 text-primary-500',
  },
  {
    number: '02',
    title: 'Order',
    description: 'Customize your meal and checkout in seconds.',
    icon: <ShoppingBag size={24} />,
    color: 'bg-success-100 dark:bg-success-500/10 text-success-600',
  },
  {
    number: '03',
    title: 'Track',
    description: 'Follow your delivery in real time.',
    icon: <MapPin size={24} />,
    color: 'bg-info-100 dark:bg-info-500/10 text-info-600',
  },
]

export function HowItWorks() {
  return (
    <section className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 py-16 sm:py-20 border-t border-[var(--border-secondary)]">
      <motion.div
        className="text-center mb-12"
        initial={{ opacity: 0, y: 20 }}
        whileInView={{ opacity: 1, y: 0 }}
        viewport={{ once: true, margin: '-80px' }}
        transition={{ duration: 0.5, ease: [0.16, 1, 0.3, 1] }}
      >
        <h2 className="text-2xl sm:text-3xl font-bold text-[var(--text-primary)]">
          How it works
        </h2>
        <p className="text-sm text-[var(--text-tertiary)] mt-2">
          Three simple steps to delicious food at your door.
        </p>
      </motion.div>

      <motion.div
        className="grid grid-cols-1 md:grid-cols-3 gap-8 md:gap-12"
        variants={staggerContainer}
        initial="initial"
        whileInView="animate"
        viewport={{ once: true, margin: '-50px' }}
      >
        {steps.map((step) => (
          <motion.div
            key={step.number}
            variants={staggerItem}
            className="text-center"
          >
            {/* Step number */}
            <div className="text-xs font-bold text-[var(--text-muted)] tracking-widest uppercase mb-4">
              Step {step.number}
            </div>

            {/* Icon */}
            <div className={`w-16 h-16 rounded-2xl ${step.color} flex items-center justify-center mx-auto mb-5`}>
              {step.icon}
            </div>

            {/* Content */}
            <h3 className="text-lg font-semibold text-[var(--text-primary)] mb-2">
              {step.title}
            </h3>
            <p className="text-sm text-[var(--text-tertiary)] max-w-xs mx-auto leading-relaxed">
              {step.description}
            </p>
          </motion.div>
        ))}
      </motion.div>
    </section>
  )
}
