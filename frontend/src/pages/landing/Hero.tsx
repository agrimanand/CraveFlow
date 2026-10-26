import { useState } from 'react'
import { Link, useNavigate } from 'react-router-dom'
import { motion } from 'framer-motion'
import { MapPin, Search, ArrowRight, Clock, Star } from 'lucide-react'
import { Button } from '@/components/ui'
import { useLocation } from '@/context/LocationContext'

export function Hero() {
  const navigate = useNavigate()
  const { location, requestCurrentLocation, isLocating } = useLocation()
  const [searchQuery, setSearchQuery] = useState('')

  const handleSearchSubmit = (e: React.FormEvent) => {
    e.preventDefault()
    if (searchQuery.trim()) {
      navigate(`/restaurants?query=${encodeURIComponent(searchQuery.trim())}`)
    } else {
      navigate('/restaurants')
    }
  }
  return (
    <section className="relative overflow-hidden">
      {/* Subtle background gradient */}
      <div className="absolute inset-0 bg-gradient-to-b from-primary-50/50 to-transparent dark:from-primary-950/20 dark:to-transparent pointer-events-none" />

      <div className="relative max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 pt-12 sm:pt-16 lg:pt-20 pb-16 sm:pb-20 lg:pb-28">
        <div className="grid lg:grid-cols-2 gap-12 lg:gap-8 items-center">
          {/* Left content */}
          <div className="max-w-xl">
            <motion.h1
              className="text-4xl sm:text-5xl lg:text-[3.5rem] font-bold text-[var(--text-primary)] leading-[1.1] tracking-tight"
              initial={{ opacity: 0, y: 24 }}
              animate={{ opacity: 1, y: 0 }}
              transition={{ duration: 0.6, ease: [0.16, 1, 0.3, 1] }}
            >
              Good food.
              <br />
              <span className="text-primary-500">Right to your door.</span>
            </motion.h1>

            <motion.p
              className="mt-5 text-base sm:text-lg text-[var(--text-tertiary)] leading-relaxed max-w-md"
              initial={{ opacity: 0, y: 20 }}
              animate={{ opacity: 1, y: 0 }}
              transition={{ duration: 0.6, delay: 0.1, ease: [0.16, 1, 0.3, 1] }}
            >
              Discover your favorite meals, order in seconds, and follow your delivery in real time.
            </motion.p>

            {/* Search Bar Form */}
            <motion.form
              onSubmit={handleSearchSubmit}
              className="mt-8 flex flex-col sm:flex-row gap-2.5"
              initial={{ opacity: 0, y: 20 }}
              animate={{ opacity: 1, y: 0 }}
              transition={{ duration: 0.6, delay: 0.2, ease: [0.16, 1, 0.3, 1] }}
            >
              <button
                type="button"
                onClick={() => requestCurrentLocation()}
                disabled={isLocating}
                title="Click to detect current location"
                className="flex items-center gap-2 h-12 px-4 rounded-xl border border-[var(--border-primary)] bg-[var(--surface-elevated)] hover:border-primary-500/40 transition-colors flex-shrink-0 cursor-pointer text-left"
              >
                <MapPin size={18} className={`text-primary-500 ${isLocating ? 'animate-bounce' : ''}`} />
                <span className="text-sm text-[var(--text-secondary)] whitespace-nowrap max-w-[150px] truncate">
                  {isLocating ? 'Locating...' : (location?.addressText || 'Your location')}
                </span>
              </button>
              <div className="relative flex-1">
                <Search size={16} className="absolute left-3.5 top-1/2 -translate-y-1/2 text-[var(--text-muted)]" />
                <input
                  type="text"
                  value={searchQuery}
                  onChange={(e) => setSearchQuery(e.target.value)}
                  placeholder="Search restaurants or dishes"
                  className="w-full h-12 pl-10 pr-24 rounded-xl border border-[var(--border-primary)] bg-[var(--surface-elevated)] text-sm text-[var(--text-primary)] placeholder:text-[var(--text-muted)] focus:outline-none focus:ring-2 focus:ring-primary-500/20 focus:border-primary-500 transition-all"
                />
                <button
                  type="submit"
                  className="absolute right-1.5 top-1/2 -translate-y-1/2 h-9 px-3.5 rounded-lg bg-primary-500 text-white text-xs font-semibold hover:bg-primary-600 transition-colors"
                >
                  Search
                </button>
              </div>
            </motion.form>

            {/* CTAs */}
            <motion.div
              className="mt-6 flex flex-wrap items-center gap-3"
              initial={{ opacity: 0, y: 20 }}
              animate={{ opacity: 1, y: 0 }}
              transition={{ duration: 0.6, delay: 0.3, ease: [0.16, 1, 0.3, 1] }}
            >
              <Link to="/restaurants">
                <Button size="lg" rightIcon={<ArrowRight size={18} />}>
                  Explore restaurants
                </Button>
              </Link>
              <Link to="/orders">
                <Button variant="ghost" size="lg">
                  Track an order
                </Button>
              </Link>
            </motion.div>
          </div>

          {/* Right visual composition */}
          <motion.div
            className="relative hidden lg:block h-[480px]"
            initial={{ opacity: 0 }}
            animate={{ opacity: 1 }}
            transition={{ duration: 0.8, delay: 0.2 }}
          >
            {/* Main food image */}
            <motion.div
              className="absolute top-8 left-8 w-[320px] h-[320px] rounded-3xl overflow-hidden shadow-xl"
              initial={{ opacity: 0, scale: 0.9 }}
              animate={{ opacity: 1, scale: 1 }}
              transition={{ duration: 0.7, delay: 0.3, ease: [0.16, 1, 0.3, 1] }}
            >
              <img
                src="https://images.unsplash.com/photo-1568901346375-23c9450c58cd?w=600&h=600&fit=crop&q=80"
                alt="Delicious gourmet burger"
                className="w-full h-full object-cover"
              />
            </motion.div>

            {/* Secondary food image */}
            <motion.div
              className="absolute bottom-4 right-0 w-[200px] h-[200px] rounded-2xl overflow-hidden shadow-lg"
              initial={{ opacity: 0, scale: 0.9 }}
              animate={{ opacity: 1, scale: 1 }}
              transition={{ duration: 0.7, delay: 0.5, ease: [0.16, 1, 0.3, 1] }}
            >
              <img
                src="https://images.unsplash.com/photo-1565299624946-b28f40a0ae38?w=400&h=400&fit=crop&q=80"
                alt="Fresh pizza"
                className="w-full h-full object-cover"
              />
            </motion.div>

            {/* Floating restaurant card */}
            <motion.div
              className="absolute top-0 right-4 bg-[var(--surface-elevated)] border border-[var(--border-primary)] rounded-xl p-3 shadow-lg"
              animate={{ y: [0, -6, 0] }}
              transition={{ duration: 4, repeat: Infinity, ease: 'easeInOut' }}
            >
              <div className="flex items-center gap-2.5">
                <div className="w-9 h-9 rounded-lg bg-primary-100 dark:bg-primary-950/40 flex items-center justify-center">
                  <Star size={16} className="text-primary-500 fill-primary-500" />
                </div>
                <div>
                  <p className="text-xs font-semibold text-[var(--text-primary)]">The Burger House</p>
                  <div className="flex items-center gap-1">
                    <Star size={10} className="text-warning-500 fill-warning-500" />
                    <span className="text-[11px] text-[var(--text-secondary)]">4.9</span>
                  </div>
                </div>
              </div>
            </motion.div>

            {/* Floating ETA card */}
            <motion.div
              className="absolute bottom-20 left-0 bg-[var(--surface-elevated)] border border-[var(--border-primary)] rounded-xl p-3 shadow-lg"
              animate={{ y: [0, 6, 0] }}
              transition={{ duration: 5, repeat: Infinity, ease: 'easeInOut', delay: 1 }}
            >
              <div className="flex items-center gap-2.5">
                <div className="w-9 h-9 rounded-lg bg-success-100 dark:bg-success-500/10 flex items-center justify-center">
                  <Clock size={16} className="text-success-600" />
                </div>
                <div>
                  <p className="text-[11px] text-[var(--text-tertiary)]">Arriving in</p>
                  <p className="text-sm font-bold text-[var(--text-primary)]">18 min</p>
                </div>
              </div>
            </motion.div>

            {/* Rating badge */}
            <motion.div
              className="absolute top-48 right-24 bg-[var(--surface-elevated)] border border-[var(--border-primary)] rounded-full px-3 py-1.5 shadow-md"
              animate={{ y: [0, -4, 0] }}
              transition={{ duration: 3.5, repeat: Infinity, ease: 'easeInOut', delay: 0.5 }}
            >
              <div className="flex items-center gap-1">
                <Star size={12} className="text-warning-500 fill-warning-500" />
                <span className="text-xs font-semibold text-[var(--text-primary)]">4.8</span>
              </div>
            </motion.div>

            {/* Decorative dots */}
            <div className="absolute top-16 right-40 w-2 h-2 rounded-full bg-primary-300 dark:bg-primary-700 opacity-60" />
            <div className="absolute bottom-32 right-48 w-1.5 h-1.5 rounded-full bg-primary-400 dark:bg-primary-600 opacity-40" />
          </motion.div>
        </div>

        {/* Scroll indicator */}
        <motion.div
          className="hidden sm:flex justify-center mt-12 lg:mt-16"
          initial={{ opacity: 0 }}
          animate={{ opacity: 1 }}
          transition={{ delay: 1, duration: 0.6 }}
        >
          <motion.div
            className="flex flex-col items-center gap-2 text-[var(--text-muted)]"
            animate={{ y: [0, 4, 0] }}
            transition={{ duration: 2, repeat: Infinity, ease: 'easeInOut' }}
          >
            <span className="text-xs">Scroll to explore</span>
            <div className="w-5 h-8 rounded-full border-2 border-[var(--text-muted)] flex justify-center pt-1.5">
              <motion.div
                className="w-1 h-1.5 rounded-full bg-[var(--text-muted)]"
                animate={{ y: [0, 8, 0], opacity: [1, 0.3, 1] }}
                transition={{ duration: 2, repeat: Infinity, ease: 'easeInOut' }}
              />
            </div>
          </motion.div>
        </motion.div>
      </div>
    </section>
  )
}
