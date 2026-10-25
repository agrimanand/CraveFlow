import { formatMoney } from '@/utils/pricing';
import { Link } from 'react-router-dom'
import { motion, AnimatePresence } from 'framer-motion'
import { ShoppingBag, ArrowRight } from 'lucide-react'
import { useCart } from '@/context/CartContext'

export function CartPreview() {
  const { totalItems, totalPrice } = useCart()

  return (
    <AnimatePresence>
      {totalItems > 0 && (
        <motion.div
          initial={{ y: 100, opacity: 0 }}
          animate={{ y: 0, opacity: 1 }}
          exit={{ y: 100, opacity: 0 }}
          transition={{ type: 'spring', stiffness: 400, damping: 30 }}
          className="fixed bottom-4 left-4 right-4 sm:left-auto sm:right-6 sm:bottom-6 sm:w-auto sm:min-w-[320px]"
          style={{ zIndex: 150 }}
        >
          <Link to="/cart">
            <div className="flex items-center justify-between gap-4 bg-primary-500 hover:bg-primary-600 text-white rounded-2xl px-5 py-3.5 shadow-xl transition-colors">
              <div className="flex items-center gap-3">
                <div className="relative">
                  <ShoppingBag size={20} />
                  <motion.span
                    key={totalItems}
                    initial={{ scale: 0.5 }}
                    animate={{ scale: 1 }}
                    className="absolute -top-1.5 -right-1.5 w-4 h-4 bg-white text-primary-500 text-[10px] font-bold rounded-full flex items-center justify-center"
                  >
                    {totalItems}
                  </motion.span>
                </div>
                <div>
                  <p className="text-sm font-medium">
                    {totalItems} {totalItems === 1 ? 'item' : 'items'}
                  </p>
                  <p className="text-xs text-white/80">₹{formatMoney(totalPrice)}</p>
                </div>
              </div>
              <div className="flex items-center gap-1.5 text-sm font-medium">
                View cart
                <ArrowRight size={16} />
              </div>
            </div>
          </Link>
        </motion.div>
      )}
    </AnimatePresence>
  )
}
