import { motion } from 'framer-motion'
import { CheckCircle, Clock, ShieldCheck, HeartHandshake, MapPin } from 'lucide-react'

const features = [
  'Freshly prepared meals from top Shahbad Markanda eateries',
  'Prompt doorstep delivery across all local colonies & sectors',
  'Clear, real-time order status timeline from kitchen to door',
  'Strict zero-trust pricing with honest local rates',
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
          <div className="inline-flex items-center gap-2 px-3 py-1 rounded-full bg-primary-50 dark:bg-primary-950/40 text-primary-600 dark:text-primary-400 text-xs font-semibold uppercase tracking-wider mb-3">
            <MapPin size={13} />
            Serving Shahbad Markanda
          </div>

          <h2 className="text-2xl sm:text-3xl lg:text-4xl font-bold text-[var(--text-primary)] leading-tight">
            Delicious food from Shahbad's favorite kitchens.
          </h2>
          <p className="mt-4 text-base text-[var(--text-tertiary)] leading-relaxed max-w-md">
            From GT Road dhabas to Model Town cafes and Sadar Bazar sweets, enjoy authentic flavors delivered hot and fresh without hassle.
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

        {/* Right - Quality Promise Showcase */}
        <motion.div
          className="relative"
          initial={{ opacity: 0, x: 20 }}
          whileInView={{ opacity: 1, x: 0 }}
          viewport={{ once: true, margin: '-80px' }}
          transition={{ duration: 0.6, delay: 0.1, ease: [0.16, 1, 0.3, 1] }}
        >
          <div className="relative w-full rounded-3xl overflow-hidden bg-gradient-to-br from-primary-500/10 via-orange-500/5 to-transparent border border-[var(--border-primary)] p-8 sm:p-10 shadow-lg space-y-6">
            <div className="flex items-center justify-between pb-4 border-b border-[var(--border-secondary)]">
              <div>
                <p className="text-xs font-semibold uppercase tracking-wider text-primary-600 dark:text-primary-400">
                  Town Delivery Radius
                </p>
                <h3 className="text-lg font-bold text-[var(--text-primary)]">Shahbad Markanda (PIN 136135)</h3>
              </div>
              <div className="w-12 h-12 rounded-2xl bg-primary-100 dark:bg-primary-950/40 text-primary-600 dark:text-primary-400 flex items-center justify-center font-bold">
                <Clock size={24} />
              </div>
            </div>

            <div className="grid grid-cols-2 gap-4">
              <div className="p-4 rounded-2xl bg-[var(--surface-elevated)] border border-[var(--border-primary)] space-y-1">
                <ShieldCheck size={20} className="text-primary-500" />
                <p className="text-xs text-[var(--text-muted)]">Hygiene Verified</p>
                <p className="text-sm font-bold text-[var(--text-primary)]">100% Quality Checked</p>
              </div>

              <div className="p-4 rounded-2xl bg-[var(--surface-elevated)] border border-[var(--border-primary)] space-y-1">
                <HeartHandshake size={20} className="text-emerald-500" />
                <p className="text-xs text-[var(--text-muted)]">Local Partners</p>
                <p className="text-sm font-bold text-[var(--text-primary)]">Supporting Local Food</p>
              </div>
            </div>

            <div className="p-4 rounded-2xl bg-[var(--surface-elevated)] border border-[var(--border-primary)]">
              <p className="text-xs text-[var(--text-muted)] mb-2">Coverage Areas</p>
              <div className="flex flex-wrap gap-1.5">
                {['Ladwa Road', 'Model Town', 'GT Road', 'Subhash Nagar', 'Barara Road', 'Sadar Bazar', 'Mohan Nagar'].map((loc) => (
                  <span
                    key={loc}
                    className="px-2.5 py-1 rounded-full bg-[var(--surface-tertiary)] text-[11px] font-medium text-[var(--text-secondary)]"
                  >
                    {loc}
                  </span>
                ))}
              </div>
            </div>
          </div>
        </motion.div>
      </div>
    </section>
  )
}
