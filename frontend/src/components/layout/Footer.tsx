import { Link } from 'react-router-dom'
import { Heart } from 'lucide-react'

const footerLinks = {
  discover: [
    { label: 'Browse Restaurants', path: '/restaurants' },
    { label: 'Featured Dishes', path: '/restaurants' },
    { label: 'Order Tracking', path: '/orders' },
  ],
  account: [
    { label: 'My Profile', path: '/profile' },
    { label: 'Order History', path: '/orders' },
    { label: 'Shopping Cart', path: '/cart' },
  ],
  partners: [
    { label: 'Restaurant Dashboard', path: '/restaurant-dashboard' },
    { label: 'Delivery Dashboard', path: '/delivery-dashboard' },
    { label: 'System Admin', path: '/admin' },
  ],
}

export function Footer() {
  return (
    <footer className="border-t border-[var(--border-primary)] bg-[var(--surface-secondary)]">
      <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8">
        {/* Main footer content */}
        <div className="py-12 grid grid-cols-2 md:grid-cols-4 gap-8">
          {/* Brand */}
          <div className="col-span-2 md:col-span-1">
            <Link to="/" className="flex items-center gap-2 mb-4">
              <div className="w-8 h-8 rounded-lg bg-primary-500 flex items-center justify-center">
                <span className="text-white font-bold text-sm">CF</span>
              </div>
              <span className="text-lg font-bold text-[var(--text-primary)]">
                CraveFlow
              </span>
            </Link>
            <p className="text-sm text-[var(--text-tertiary)] leading-relaxed max-w-xs">
              Premium food delivery with real-time tracking. Fresh meals from your favorite restaurants, delivered fast.
            </p>
          </div>

          {/* Discover */}
          <div>
            <h3 className="text-sm font-semibold text-[var(--text-primary)] mb-3">
              Discover
            </h3>
            <ul className="space-y-2.5">
              {footerLinks.discover.map((link) => (
                <li key={link.label}>
                  <Link
                    to={link.path}
                    className="text-sm text-[var(--text-tertiary)] hover:text-[var(--text-primary)] transition-colors"
                  >
                    {link.label}
                  </Link>
                </li>
              ))}
            </ul>
          </div>

          {/* Account */}
          <div>
            <h3 className="text-sm font-semibold text-[var(--text-primary)] mb-3">
              Account
            </h3>
            <ul className="space-y-2.5">
              {footerLinks.account.map((link) => (
                <li key={link.label}>
                  <Link
                    to={link.path}
                    className="text-sm text-[var(--text-tertiary)] hover:text-[var(--text-primary)] transition-colors"
                  >
                    {link.label}
                  </Link>
                </li>
              ))}
            </ul>
          </div>

          {/* Partners */}
          <div>
            <h3 className="text-sm font-semibold text-[var(--text-primary)] mb-3">
              Partners
            </h3>
            <ul className="space-y-2.5">
              {footerLinks.partners.map((link) => (
                <li key={link.label}>
                  <Link
                    to={link.path}
                    className="text-sm text-[var(--text-tertiary)] hover:text-[var(--text-primary)] transition-colors"
                  >
                    {link.label}
                  </Link>
                </li>
              ))}
            </ul>
          </div>
        </div>

        {/* Bottom bar */}
        <div className="py-5 border-t border-[var(--border-primary)] flex flex-col sm:flex-row items-center justify-between gap-3">
          <p className="text-xs text-[var(--text-muted)]">
            &copy; {new Date().getFullYear()} CraveFlow. All rights reserved.
          </p>
          <p className="text-xs text-[var(--text-muted)] flex items-center gap-1">
            Made with <Heart size={12} className="text-primary-500" /> for food lovers
          </p>
        </div>
      </div>
    </footer>
  )
}
