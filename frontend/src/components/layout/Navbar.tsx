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
  X,
  ScanLine
} from 'lucide-react'
import { useTheme } from '@/hooks'
import { useCart } from '@/context/CartContext'
import { useAuth } from '@/context/AuthContext'
import { useLocation as useLocationContext } from '@/context/LocationContext'
import { cn } from '@/utils'
import { QRScannerMock } from '@/components/common'

export function Navbar() {
  const { resolvedTheme, toggleTheme } = useTheme()
  const { totalItems } = useCart()
  const { user } = useAuth()
  const { location: locationCtx, requestCurrentLocation } = useLocationContext()
  const location = useLocation()
  const [mobileMenuOpen, setMobileMenuOpen] = useState(false)
  const [searchOpen, setSearchOpen] = useState(false)
  const [scannerOpen, setScannerOpen] = useState(false)
  const [searchQuery, setSearchQuery] = useState('')
  const navigate = useNavigate()

  const navLinks = useMemo(() => {
    const links = [
      { label: 'Home', path: '/' },
      { label: 'Restaurants', path: '/restaurants' },
      { label: 'Orders', path: '/orders' },
    ]
    if (user?.role === 'RESTAURANT_OWNER' || user?.role === 'ADMIN') {
      links.push({ label: 'Store Portal', path: '/restaurant-dashboard' })
    }
    if (user?.role === 'DELIVERY_PARTNER' || user?.role === 'ADMIN') {
      links.push({ label: 'Delivery Portal', path: '/delivery-dashboard' })
    }
    if (user?.role === 'ADMIN') {
      links.push({ label: 'Admin Ops', path: '/admin' })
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
    <>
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

            {/* Location Selector - Desktop */}
            <button
              type="button"
              onClick={() => requestCurrentLocation().catch(console.error)}
              className="hidden md:flex items-center gap-2 h-9 px-3 rounded-lg hover:bg-[var(--interactive-hover)] transition-colors text-sm text-[var(--text-secondary)]"
            >
              <MapPin size={16} className="text-primary-500" />
              <span className="max-w-[140px] truncate" title={locationCtx?.addressText}>
                {locationCtx?.addressText || 'Select location'}
              </span>
            </button>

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

              {/* Scanner toggle */}
              <button
                type="button"
                onClick={() => setScannerOpen(true)}
                className="p-2 rounded-lg text-[var(--text-secondary)] hover:text-[var(--text-primary)] hover:bg-[var(--interactive-hover)] transition-colors"
                aria-label="Scan QR Code"
              >
                <ScanLine size={20} />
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
                {/* Location */}
                <button
                  type="button"
                  className="flex items-center gap-2 w-full px-3 py-2.5 rounded-lg hover:bg-[var(--interactive-hover)] transition-colors text-sm text-[var(--text-secondary)]"
                >
                  <MapPin size={16} className="text-primary-500" />
                  Select location
                </button>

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
                  to="/profile"
                  onClick={() => setMobileMenuOpen(false)}
                  className="flex items-center gap-2 px-3 py-2.5 rounded-lg text-sm text-[var(--text-secondary)] hover:bg-[var(--interactive-hover)] transition-colors sm:hidden"
                >
                  <User size={16} />
                  Profile
                </Link>
              </div>
            </motion.div>
          )}
        </AnimatePresence>
      </header>
      
      <QRScannerMock isOpen={scannerOpen} onClose={() => setScannerOpen(false)} />
    </>
  )
}
