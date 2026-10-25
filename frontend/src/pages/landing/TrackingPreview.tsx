import { motion } from 'framer-motion'
import { CheckCircle, Navigation, Clock } from 'lucide-react'

const features = [
  'Live delivery tracking',
  'Accurate ETA',
  'Real-time order updates',
]

export function TrackingPreview() {
  return (
    <section className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 py-16 sm:py-24 border-t border-[var(--border-secondary)]">
      <div className="grid lg:grid-cols-2 gap-12 lg:gap-16 items-center">
        {/* Left content */}
        <motion.div
          initial={{ opacity: 0, x: -20 }}
          whileInView={{ opacity: 1, x: 0 }}
          viewport={{ once: true, margin: '-80px' }}
          transition={{ duration: 0.6, ease: [0.16, 1, 0.3, 1] }}
        >
          <h2 className="text-2xl sm:text-3xl lg:text-4xl font-bold text-[var(--text-primary)] leading-tight">
            Know exactly where your food is.
          </h2>
          <p className="mt-4 text-base text-[var(--text-tertiary)] leading-relaxed max-w-md">
            From the moment your order leaves the restaurant, follow it all the way to your door.
          </p>

          <div className="mt-8 space-y-3.5">
            {features.map((feature) => (
              <div key={feature} className="flex items-center gap-3">
                <CheckCircle size={18} className="text-success-500 flex-shrink-0" />
                <span className="text-sm font-medium text-[var(--text-primary)]">{feature}</span>
              </div>
            ))}
          </div>
        </motion.div>

        {/* Right - Map mockup */}
        <motion.div
          className="relative"
          initial={{ opacity: 0, x: 20 }}
          whileInView={{ opacity: 1, x: 0 }}
          viewport={{ once: true, margin: '-80px' }}
          transition={{ duration: 0.6, delay: 0.1, ease: [0.16, 1, 0.3, 1] }}
        >
          <div className="relative w-full aspect-[4/3] rounded-3xl overflow-hidden bg-[var(--surface-tertiary)] border border-[var(--border-primary)] shadow-lg">
            {/* Map background pattern */}
            <div className="absolute inset-0 opacity-20">
              <svg width="100%" height="100%" className="text-[var(--text-muted)]">
                <pattern id="grid" width="40" height="40" patternUnits="userSpaceOnUse">
                  <path d="M 40 0 L 0 0 0 40" fill="none" stroke="currentColor" strokeWidth="0.5" />
                </pattern>
                <rect width="100%" height="100%" fill="url(#grid)" />
              </svg>
            </div>

            {/* Simplified road */}
            <div className="absolute inset-0 flex items-center justify-center">
              <svg viewBox="0 0 400 300" className="w-full h-full p-8" fill="none">
                {/* Route path */}
                <motion.path
                  d="M 60 220 C 120 220 140 140 200 130 C 260 120 280 60 340 60"
                  stroke="var(--color-primary-500)"
                  strokeWidth="3"
                  strokeDasharray="8 4"
                  initial={{ pathLength: 0, opacity: 0 }}
                  whileInView={{ pathLength: 1, opacity: 1 }}
                  viewport={{ once: true }}
                  transition={{ duration: 2, delay: 0.5, ease: 'easeInOut' }}
                />

                {/* Restaurant marker */}
                <circle cx="60" cy="220" r="8" fill="var(--color-primary-500)" />
                <circle cx="60" cy="220" r="12" fill="var(--color-primary-500)" opacity="0.2" />

                {/* Customer marker */}
                <circle cx="340" cy="60" r="8" fill="var(--color-success-500)" />
                <circle cx="340" cy="60" r="12" fill="var(--color-success-500)" opacity="0.2" />

                {/* Delivery partner - animated */}
                <motion.g
                  animate={{ offsetDistance: ['20%', '80%'] }}
                  transition={{ duration: 6, repeat: Infinity, ease: 'linear', repeatType: 'reverse' }}
                  style={{ offsetPath: "path('M 60 220 C 120 220 140 140 200 130 C 260 120 280 60 340 60')" }}
                >
                  <circle r="6" fill="var(--color-info-500)" />
                  <circle r="10" fill="var(--color-info-500)" opacity="0.3" />
                </motion.g>
              </svg>
            </div>

            {/* Restaurant label */}
            <div className="absolute bottom-6 left-6 bg-[var(--surface-elevated)] border border-[var(--border-primary)] rounded-lg px-2.5 py-1.5 shadow-sm">
              <p className="text-[10px] text-[var(--text-muted)]">Restaurant</p>
            </div>

            {/* Customer label */}
            <div className="absolute top-6 right-6 bg-[var(--surface-elevated)] border border-[var(--border-primary)] rounded-lg px-2.5 py-1.5 shadow-sm">
              <p className="text-[10px] text-[var(--text-muted)]">Your location</p>
            </div>
          </div>

          {/* Floating status card */}
          <motion.div
            className="absolute -bottom-4 left-4 sm:left-8 bg-[var(--surface-elevated)] border border-[var(--border-primary)] rounded-xl p-4 shadow-lg max-w-[220px]"
            animate={{ y: [0, -4, 0] }}
            transition={{ duration: 4, repeat: Infinity, ease: 'easeInOut' }}
          >
            <div className="flex items-center gap-3">
              <div className="w-10 h-10 rounded-xl bg-primary-100 dark:bg-primary-950/30 flex items-center justify-center">
                <Navigation size={18} className="text-primary-500" />
              </div>
              <div>
                <p className="text-xs font-semibold text-[var(--text-primary)]">Your order is on the way</p>
                <div className="flex items-center gap-1 mt-0.5">
                  <Clock size={10} className="text-[var(--text-muted)]" />
                  <span className="text-[11px] text-[var(--text-tertiary)]">Arriving in 12 min</span>
                </div>
              </div>
            </div>
          </motion.div>
        </motion.div>
      </div>
    </section>
  )
}
