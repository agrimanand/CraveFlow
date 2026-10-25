import { Link } from 'react-router-dom'
import { motion } from 'framer-motion'
import { Sparkles } from 'lucide-react'
import { Button } from '@/components/ui'

export function PromoBanner() {
  return (
    <section className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 py-16 sm:py-20">
      <motion.div
        className="relative overflow-hidden rounded-3xl bg-gradient-to-r from-primary-500 to-primary-600 p-8 sm:p-12 lg:p-16"
        initial={{ opacity: 0, y: 20 }}
        whileInView={{ opacity: 1, y: 0 }}
        viewport={{ once: true, margin: '-80px' }}
        transition={{ duration: 0.6, ease: [0.16, 1, 0.3, 1] }}
      >
        {/* Background decoration */}
        <div className="absolute top-0 right-0 w-1/2 h-full opacity-10">
          <svg viewBox="0 0 400 400" className="w-full h-full">
            <circle cx="300" cy="100" r="150" fill="white" />
            <circle cx="350" cy="300" r="100" fill="white" />
          </svg>
        </div>

        {/* Food image */}
        <div className="absolute -right-4 -bottom-4 w-48 h-48 sm:w-64 sm:h-64 rounded-2xl overflow-hidden opacity-20 sm:opacity-30">
          <img
            src="https://images.unsplash.com/photo-1504674900247-0877df9cc836?w=400&h=400&fit=crop&q=80"
            alt=""
            className="w-full h-full object-cover"
            aria-hidden="true"
          />
        </div>

        <div className="relative z-10 max-w-lg">
          <div className="flex items-center gap-2 mb-4">
            <Sparkles size={20} className="text-white/90" />
            <span className="text-sm font-medium text-white/80">Limited offer</span>
          </div>

          <h2 className="text-2xl sm:text-3xl lg:text-4xl font-bold text-white leading-tight">
            Your first order is on us.
          </h2>
          <p className="mt-3 text-base text-white/80 leading-relaxed">
            Get up to ₹150 off your first CraveFlow order.
          </p>

          <Link to="/register" className="mt-6 inline-block">
            <Button
              size="lg"
              className="bg-white text-primary-600 hover:bg-white/90 hover:shadow-lg shadow-md"
            >
              Claim offer
            </Button>
          </Link>
        </div>
      </motion.div>
    </section>
  )
}
