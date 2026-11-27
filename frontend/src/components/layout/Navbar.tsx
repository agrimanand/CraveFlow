import { useState, useMemo } from 'react'
import { Link, useLocation, useNavigate } from 'react-router-dom'
import { motion, AnimatePresence } from 'framer-motion'
import {
  Search,
  ShoppingBag,
  User,
  MapPin,
  Sun,
  Moon,
  Menu,
  X
} from 'lucide-react'
import { useTheme } from '@/hooks'
import { useCart } from '@/context/CartContext'
import { useAuth } from '@/context/AuthContext'
import { cn } from '@/utils'

export function Navbar() {
  const { resolvedTheme, toggleTheme } = useTheme()
  const { totalItems } = useCart()
  const { user } = useAuth()
  const location = useLocation()
  const [mobileMenuOpen, setMobileMenuOpen] = useState(false)
  const [searchOpen, setSearchOpen] = useState(false)
  const [searchQuery, setSearchQuery] = useState('')
  const navigate = useNavigate()

  const navLinks = useMemo(() => {
    const links = [
      { label: 'Home', path: '/' },
      { label: 'Restaurants', path: '/restaurants' },
      { label: 'Orders', path: '/orders' },
    ]
    if (['RESTAURANT_OWNER', 'RESTAURANT_ADMIN', 'ADMIN', 'SUPER_ADMIN'].includes(user?.role || '')) {
      links.push({ label: 'Admin Dashboard', path: '/admin/dashboard' })
    }
    if (['DELIVERY_PARTNER', 'ADMIN', 'SUPER_ADMIN'].includes(user?.role || '')) {
      links.push({ label: 'Delivery Portal', path: '/delivery-dashboard' })
    }
    if (['ADMIN', 'SUPER_ADMIN'].includes(user?.role || '')) {
      links.push({ label: 'Platform Ops', path: '/admin' })
    }
    return links
  }, [user?.role])

  const handleSearch = (e: React.FormEvent) => {
    e.preventDefault()
    if (searchQuery.trim()) {
      navigate(`/restaurants?query=${encodeURIComponent(searchQuery.trim())}`)
      setSearchOpen(false)
    }
  }

  return (
    <header className="sticky top-0 bg-[var(--surface-primary)]/80 backdrop-blur-xl border-b border-[var(--border-primary)]" style={{ zIndex: 100 }}>
      <nav className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8">
        <div className="flex items-center justify-between h-16">
          {/* Logo */}
          <Link to="/" className="flex items-center gap-2 flex-shrink-0">
            <div className="w-8 h-8 rounded-lg bg-primary-500 flex items-center justify-center">
              <span className="text-white font-bold text-sm">CF</span>
            </div>
            <span className="text-lg font-bold text-[var(--text-primary)] hidden sm:block">
              CraveFlow
            </span>
          </Link>

          {/* Service Area Badge - Desktop */}
          <div
            className="hidden md:flex items-center gap-1.5 h-9 px-3 rounded-lg bg-[var(--surface-secondary)] border border-[var(--border-secondary)] text-xs text-[var(--text-secondary)] select-none"
            title="Operational Service Area: Shahbad Markanda, Haryana (PIN 136135)"
          >
            <MapPin size={14} className="text-primary-500 flex-shrink-0" />
            <span className="font-semibold text-[var(--text-primary)]">Shahbad Markanda</span>
            <span className="text-[var(--text-muted)]">136135</span>
          </div>

          {/* Search Bar - Desktop */}
          <div className="hidden md:flex flex-1 max-w-md mx-4">
            <form onSubmit={handleSearch} className="relative w-full">
              <Search size={16} className="absolute left-3 top-1/2 -translate-y-1/2 text-[var(--text-muted)]" />
              <input
                type="text"
                value={searchQuery}
                onChange={(e) => setSearchQuery(e.target.value)}
                placeholder="Search restaurants, cuisines..."
                className="w-full h-9 pl-9 pr-4 rounded-xl border border-[var(--border-primary)] bg-[var(--surface-secondary)] text-sm text-[var(--text-primary)] placeholder:text-[var(--text-muted)] focus:outline-none focus:ring-2 focus:ring-primary-500/20 focus:border-primary-500 transition-all"
              />
            </form>
          </div>

          {/* Nav Links - Desktop */}
          <div className="hidden lg:flex items-center gap-1">
            {navLinks.map((link) => (
              <Link
                key={link.path}
                to={link.path}
                className={cn(
                  'px-3 py-1.5 rounded-lg text-sm font-medium transition-colors',
                  location.pathname === link.path
                    ? 'text-primary-500 bg-primary-50 dark:bg-primary-950/20'
                    : 'text-[var(--text-secondary)] hover:text-[var(--text-primary)] hover:bg-[var(--interactive-hover)]'
                )}
              >
                {link.label}
              </Link>
            ))}
          </div>

          {/* Right Actions */}
          <div className="flex items-center gap-1">
            {/* Mobile search toggle */}
            <button
              type="button"
              onClick={() => setSearchOpen(!searchOpen)}
              className="md:hidden p-2 rounded-lg text-[var(--text-secondary)] hover:text-[var(--text-primary)] hover:bg-[var(--interactive-hover)] transition-colors"
              aria-label="Search"
            >
              <Search size={20} />
            </button>

            {/* Theme toggle */}
            <button
              type="button"
              onClick={toggleTheme}
              className="p-2 rounded-lg text-[var(--text-secondary)] hover:text-[var(--text-primary)] hover:bg-[var(--interactive-hover)] transition-colors"
              aria-label={`Switch to ${resolvedTheme === 'dark' ? 'light' : 'dark'} mode`}
            >
              {resolvedTheme === 'dark' ? <Sun size={20} /> : <Moon size={20} />}
            </button>

            {/* Cart */}
            <Link
              to="/cart"
              className="relative p-2 rounded-lg text-[var(--text-secondary)] hover:text-[var(--text-primary)] hover:bg-[var(--interactive-hover)] transition-colors"
              aria-label="Cart"
            >
              <ShoppingBag size={20} />
              {totalItems > 0 && (
                <motion.span
                  key={totalItems}
                  initial={{ scale: 0.5 }}
                  animate={{ scale: 1 }}
                  className="absolute top-1 right-1 w-4 h-4 bg-primary-500 text-white text-[10px] font-bold rounded-full flex items-center justify-center"
                >
                  {totalItems}
                </motion.span>
              )}
            </Link>

            {/* Profile */}
            <Link
              to={user ? '/profile' : '/login'}
              className="hidden sm:flex p-2 rounded-lg text-[var(--text-secondary)] hover:text-[var(--text-primary)] hover:bg-[var(--interactive-hover)] transition-colors"
              aria-label="Profile"
            >
              <User size={20} />
            </Link>

            {/* Mobile menu toggle */}
            <button
              type="button"
              onClick={() => setMobileMenuOpen(!mobileMenuOpen)}
              className="lg:hidden p-2 rounded-lg text-[var(--text-secondary)] hover:text-[var(--text-primary)] hover:bg-[var(--interactive-hover)] transition-colors"
              aria-label="Menu"
              aria-expanded={mobileMenuOpen}
            >
              {mobileMenuOpen ? <X size={20} /> : <Menu size={20} />}
            </button>
          </div>
        </div>

        {/* Mobile Search */}
        <AnimatePresence>
          {searchOpen && (
            <motion.div
              initial={{ height: 0, opacity: 0 }}
              animate={{ height: 'auto', opacity: 1 }}
              exit={{ height: 0, opacity: 0 }}
              transition={{ duration: 0.2 }}
              className="md:hidden overflow-hidden"
            >
              <div className="pb-3">
                <form onSubmit={handleSearch} className="relative w-full">
                  <Search size={16} className="absolute left-3 top-1/2 -translate-y-1/2 text-[var(--text-muted)]" />
                  <input
                    type="text"
                    value={searchQuery}
                    onChange={(e) => setSearchQuery(e.target.value)}
                    placeholder="Search restaurants, cuisines..."
                    className="w-full h-10 pl-9 pr-4 rounded-xl border border-[var(--border-primary)] bg-[var(--surface-secondary)] text-sm text-[var(--text-primary)] placeholder:text-[var(--text-muted)] focus:outline-none focus:ring-2 focus:ring-primary-500/20 focus:border-primary-500 transition-all"
                    autoFocus
                  />
                </form>
              </div>
            </motion.div>
          )}
        </AnimatePresence>
      </nav>

      {/* Mobile Menu */}
      <AnimatePresence>
        {mobileMenuOpen && (
          <motion.div
            initial={{ height: 0, opacity: 0 }}
            animate={{ height: 'auto', opacity: 1 }}
            exit={{ height: 0, opacity: 0 }}
            transition={{ duration: 0.2 }}
            className="lg:hidden overflow-hidden border-t border-[var(--border-primary)]"
          >
            <div className="px-4 py-3 space-y-1">
              {/* Service Area Badge - Mobile */}
              <div
                className="flex items-center gap-2 px-3 py-2 rounded-lg bg-[var(--surface-secondary)] text-xs text-[var(--text-secondary)]"
                title="Operational Service Area: Shahbad Markanda, Haryana (PIN 136135)"
              >
                <MapPin size={14} className="text-primary-500" />
                <span className="font-semibold text-[var(--text-primary)]">Shahbad Markanda</span>
                <span className="text-[var(--text-muted)]">136135</span>
              </div>

              {navLinks.map((link) => (
                <Link
                  key={link.path}
                  to={link.path}
                  onClick={() => setMobileMenuOpen(false)}
                  className={cn(
                    'block px-3 py-2.5 rounded-lg text-sm font-medium transition-colors',
                    location.pathname === link.path
                      ? 'text-primary-500 bg-primary-50 dark:bg-primary-950/20'
                      : 'text-[var(--text-secondary)] hover:text-[var(--text-primary)] hover:bg-[var(--interactive-hover)]'
                  )}
                >
                  {link.label}
                </Link>
              ))}

              <Link
                to={user ? '/profile' : '/login'}
                onClick={() => setMobileMenuOpen(false)}
                className="flex items-center gap-2 px-3 py-2.5 rounded-lg text-sm text-[var(--text-secondary)] hover:bg-[var(--interactive-hover)] transition-colors sm:hidden"
              >
                <User size={16} />
                {user ? `My Account (${user.name})` : 'Sign In'}
              </Link>
            </div>
          </motion.div>
        )}
      </AnimatePresence>
    </header>
  )
}
