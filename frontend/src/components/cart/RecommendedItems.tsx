import { formatMoney } from '@/utils/pricing';
import { motion } from 'framer-motion'
import { Plus, Star } from 'lucide-react'
import { Button } from '@/components/ui'
import { useCart } from '@/context/CartContext'
import { useToast } from '@/components/ui'
import { staggerContainer, staggerItem } from '@/animations'

const recommended = [
  {
    id: 'truffle-fries',
    name: 'Truffle Fries',
    price: 179,
    rating: 4.8,
    image: 'https://images.unsplash.com/photo-1630384060421-cb20d0e0649d?w=300&h=300&fit=crop&q=80',
    restaurantId: 'the-burger-house',
  },
  {
    id: 'chocolate-shake',
    name: 'Chocolate Milkshake',
    price: 179,
    rating: 4.6,
    image: 'https://images.unsplash.com/photo-1572490122747-3968b75cc699?w=300&h=300&fit=crop&q=80',
    restaurantId: 'the-burger-house',
  },
  {
    id: 'brownie-sundae',
    name: 'Brownie Sundae',
    price: 229,
    rating: 4.9,
    image: 'https://images.unsplash.com/photo-1606313564200-e75d5e30476c?w=300&h=300&fit=crop&q=80',
    restaurantId: 'the-burger-house',
  },
  {
    id: 'onion-rings',
    name: 'Onion Rings',
    price: 149,
    rating: 4.3,
    image: 'https://images.unsplash.com/photo-1639024471283-03518883512d?w=300&h=300&fit=crop&q=80',
    restaurantId: 'the-burger-house',
  },
]

export function RecommendedItems() {
  const { addItem } = useCart()
  const { toast } = useToast()

  const handleAdd = (item: typeof recommended[0]) => {
    addItem({
      menuItemId: item.id,
      restaurantId: item.restaurantId,
      name: item.name,
      price: item.price,
      image: item.image,
      quantity: 1,
      customizations: [],
    })
    toast('success', `${item.name} added to cart`)
  }

  return (
    <section className="mt-8">
      <h3 className="text-base font-semibold text-[var(--text-primary)] mb-4">You might also like</h3>
      <motion.div
        className="grid grid-cols-2 sm:grid-cols-4 gap-3"
        variants={staggerContainer}
        initial="initial"
        animate="animate"
      >
        {recommended.map((item) => (
          <motion.div
            key={item.id}
            variants={staggerItem}
            className="rounded-xl border border-[var(--border-primary)] bg-[var(--surface-elevated)] overflow-hidden group"
          >
            <div className="aspect-square overflow-hidden">
              <img
                src={item.image}
                alt={item.name}
                className="w-full h-full object-cover transition-transform duration-300 group-hover:scale-105"
                loading="lazy"
              />
            </div>
            <div className="p-3">
              <h4 className="text-xs font-semibold text-[var(--text-primary)] truncate">{item.name}</h4>
              <div className="flex items-center justify-between mt-1.5">
                <div>
                  <p className="text-xs font-medium text-[var(--text-primary)]">₹{formatMoney(item.price)}</p>
                  <span className="flex items-center gap-0.5 text-[10px] text-[var(--text-muted)]">
                    <Star size={9} className="text-warning-500 fill-warning-500" />
                    {item.rating}
                  </span>
                </div>
                <Button
                  variant="outline"
                  size="sm"
                  onClick={() => handleAdd(item)}
                  className="!h-7 !px-2 text-xs"
                  leftIcon={<Plus size={11} />}
                >
                  Add
                </Button>
              </div>
            </div>
          </motion.div>
        ))}
      </motion.div>
    </section>
  )
}
