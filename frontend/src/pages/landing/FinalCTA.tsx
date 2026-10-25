import { Link } from 'react-router-dom'
import { motion } from 'framer-motion'
import { ArrowRight } from 'lucide-react'
import { Button } from '@/components/ui'

export function FinalCTA() {
  return (
    <section className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 py-16 sm:py-24">
      <motion.div
        className="relative text-center py-16 sm:py-20 px-6 rounded-3xl bg-[var(--surface-secondary)] border border-[var(--border-secondary)] overflow-hidden"
        initial={{ opacity: 0, y: 20 }}
        whileInView={{ opacity: 1, y: 0 }}
        viewport={{ once: true, margin: '-80px' }}
        transition={{ duration: 0.6, ease: [0.16, 1, 0.3, 1] }}
      >
        {/* Subtle background elements */}
        <div className="absolute inset-0 pointer-events-none">
          <motion.div
            className="absolute top-8 left-12 w-3 h-3 rounded-full bg-primary-300 dark:bg-primary-700 opacity-40"
            animate={{ y: [0, -8, 0], x: [0, 4, 0] }}
            transition={{ duration: 5, repeat: Infinity, ease: 'easeInOut' }}
          />
          <motion.div
            className="absolute bottom-12 right-16 w-2 h-2 rounded-full bg-primary-400 dark:bg-primary-600 opacity-30"
            animate={{ y: [0, 6, 0], x: [0, -3, 0] }}
            transition={{ duration: 4, repeat: Infinity, ease: 'easeInOut', delay: 1 }}
          />
          <motion.div
            className="absolute top-1/3 right-1/4 w-2 h-2 rounded-full bg-success-400 dark:bg-success-700 opacity-25"
            animate={{ y: [0, -5, 0] }}
            transition={{ duration: 6, repeat: Infinity, ease: 'easeInOut', delay: 2 }}
          />
        </div>

        <div className="relative">
          <h2 className="text-3xl sm:text-4xl lg:text-5xl font-bold text-[var(--text-primary)] tracking-tight">
            Ready when you are.
          </h2>
          <p className="mt-4 text-base text-[var(--text-tertiary)] max-w-md mx-auto">
            Great food is just a few clicks away.
          </p>
          <Link to="/restaurants" className="mt-8 inline-block">
            <Button size="lg" rightIcon={<ArrowRight size={18} />}>
              Start ordering
            </Button>
          </Link>
        </div>
      </motion.div>
    </section>
  )
}
