import { Link } from 'react-router-dom'
import { motion } from 'framer-motion'
import { Store, Bike, ArrowRight } from 'lucide-react'
import { Button } from '@/components/ui'
import { staggerContainer, staggerItem } from '@/animations'

export function PartnerSection() {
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
          Grow with CraveFlow
        </h2>
      </motion.div>

      <motion.div
        className="grid grid-cols-1 md:grid-cols-2 gap-5"
        variants={staggerContainer}
        initial="initial"
        whileInView="animate"
        viewport={{ once: true, margin: '-50px' }}
      >
        {/* Restaurant partner */}
        <motion.div
          variants={staggerItem}
          className="relative rounded-2xl border border-[var(--border-primary)] bg-[var(--surface-elevated)] p-8 sm:p-10 overflow-hidden"
        >
          <div className="absolute top-0 right-0 w-32 h-32 opacity-5">
            <Store size={128} />
          </div>
          <div className="relative">
            <div className="w-12 h-12 rounded-xl bg-primary-100 dark:bg-primary-950/30 flex items-center justify-center text-primary-500 mb-5">
              <Store size={22} />
            </div>
            <h3 className="text-xl font-semibold text-[var(--text-primary)] mb-2">
              For restaurants
            </h3>
            <p className="text-sm text-[var(--text-tertiary)] mb-6 leading-relaxed max-w-sm">
              Reach more hungry customers and grow your business with our platform.
            </p>
            <Link to="/restaurant-dashboard">
              <Button variant="outline" size="sm" rightIcon={<ArrowRight size={14} />}>
                Partner with us
              </Button>
            </Link>
          </div>
        </motion.div>

        {/* Delivery partner */}
        <motion.div
          variants={staggerItem}
          className="relative rounded-2xl border border-[var(--border-primary)] bg-[var(--surface-elevated)] p-8 sm:p-10 overflow-hidden"
        >
          <div className="absolute top-0 right-0 w-32 h-32 opacity-5">
            <Bike size={128} />
          </div>
          <div className="relative">
            <div className="w-12 h-12 rounded-xl bg-success-100 dark:bg-success-500/10 flex items-center justify-center text-success-600 mb-5">
              <Bike size={22} />
            </div>
            <h3 className="text-xl font-semibold text-[var(--text-primary)] mb-2">
              For delivery partners
            </h3>
            <p className="text-sm text-[var(--text-tertiary)] mb-6 leading-relaxed max-w-sm">
              Earn on your schedule. Flexible hours, weekly payouts, and full support.
            </p>
            <Link to="/delivery-dashboard">
              <Button variant="outline" size="sm" rightIcon={<ArrowRight size={14} />}>
                Become a rider
              </Button>
            </Link>
          </div>
        </motion.div>
      </motion.div>
    </section>
  )
}
