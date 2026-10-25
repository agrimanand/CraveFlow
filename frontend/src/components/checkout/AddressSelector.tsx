import { motion } from 'framer-motion'
import { Home, Briefcase, MapPin, Plus } from 'lucide-react'
import { cn } from '@/utils'
import type { AddressResponseDto } from '@/types'

const iconMap = {
  home: Home,
  work: Briefcase,
  other: MapPin,
}

interface AddressSelectorProps {
  addresses: AddressResponseDto[]
  selected: string
  onSelect: (id: string) => void
  onAddNew?: () => void
}

export function AddressSelector({ addresses, selected, onSelect, onAddNew }: AddressSelectorProps) {
  type IconKey = keyof typeof iconMap

  // Simple heuristic to determine icon based on street/address content, as we don't store icon in DB right now
  const getIcon = (): IconKey => {
    return 'home'
  }

  return (
    <div className="space-y-3">
      <h3 className="text-base font-semibold text-[var(--text-primary)]">Delivery address</h3>
      
      {addresses.length === 0 ? (
        <div className="p-4 rounded-xl border border-dashed border-[var(--border-secondary)] text-center">
          <p className="text-sm text-[var(--text-tertiary)] mb-2">No saved addresses</p>
        </div>
      ) : (
        <div className="space-y-2.5">
          {addresses.map((addr) => {
            const Icon = iconMap[getIcon()]
            const isSelected = selected === addr.id
            const fullAddress = `${addr.addressLine1}, ${addr.city}, ${addr.state} ${addr.postalCode}`
            
            return (
              <motion.button
                key={addr.id}
                type="button"
                onClick={() => onSelect(addr.id)}
                whileTap={{ scale: 0.98 }}
                className={cn(
                  'w-full flex items-start gap-3 p-4 rounded-xl border text-left transition-all duration-200',
                  isSelected
                    ? 'border-primary-500 bg-primary-50 dark:bg-primary-950/20 ring-2 ring-primary-500/20'
                    : 'border-[var(--border-primary)] bg-[var(--surface-elevated)] hover:border-[var(--text-muted)]'
                )}
                role="radio"
                aria-checked={isSelected}
              >
                <div className={cn(
                  'w-10 h-10 rounded-xl flex items-center justify-center flex-shrink-0',
                  isSelected ? 'bg-primary-100 dark:bg-primary-900/30 text-primary-500' : 'bg-[var(--surface-tertiary)] text-[var(--text-tertiary)]'
                )}>
                  <Icon size={18} />
                </div>
                <div className="flex-1 min-w-0">
                  <p className={cn('text-sm font-medium flex items-center gap-2', isSelected ? 'text-primary-600 dark:text-primary-400' : 'text-[var(--text-primary)]')}>
                    {addr.label && <span className="font-semibold">{addr.label}</span>}
                    {addr.isDefault && <span className="px-1.5 py-0.5 rounded text-[10px] font-bold bg-primary-100 text-primary-700 dark:bg-primary-900/50 dark:text-primary-300 uppercase tracking-wider">Default</span>}
                  </p>
                  <p className="text-xs text-[var(--text-tertiary)] mt-0.5 truncate">{fullAddress}</p>
                </div>
                <div className={cn(
                  'w-5 h-5 rounded-full border-2 flex items-center justify-center flex-shrink-0 mt-0.5',
                  isSelected ? 'border-primary-500' : 'border-[var(--border-primary)]'
                )}>
                  {isSelected && <div className="w-2.5 h-2.5 rounded-full bg-primary-500" />}
                </div>
              </motion.button>
            )
          })}
        </div>
      )}
      
      <button
        type="button"
        onClick={onAddNew}
        className="flex items-center gap-2 px-4 py-2.5 text-sm font-medium text-primary-500 hover:text-primary-600 transition-colors"
      >
        <Plus size={14} />
        Add new address
      </button>
    </div>
  )
}
