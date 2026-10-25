import { useState, useRef, useEffect, type ReactNode } from 'react'
import { motion, AnimatePresence } from 'framer-motion'
import { ChevronDown } from 'lucide-react'
import { cn } from '@/utils'
import { scaleVariants } from '@/animations'

interface DropdownItem {
  label: string
  value: string
  icon?: ReactNode
}

interface DropdownProps {
  items: DropdownItem[]
  value?: string
  onSelect: (value: string) => void
  placeholder?: string
  className?: string
  triggerClassName?: string
}

export function Dropdown({
  items,
  value,
  onSelect,
  placeholder = 'Select...',
  className,
  triggerClassName,
}: DropdownProps) {
  const [isOpen, setIsOpen] = useState(false)
  const containerRef = useRef<HTMLDivElement>(null)

  const selected = items.find((item) => item.value === value)

  // Close on outside click
  useEffect(() => {
    if (!isOpen) return
    const handleClick = (e: MouseEvent) => {
      if (containerRef.current && !containerRef.current.contains(e.target as Node)) {
        setIsOpen(false)
      }
    }
    document.addEventListener('mousedown', handleClick)
    return () => document.removeEventListener('mousedown', handleClick)
  }, [isOpen])

  // Close on Escape
  useEffect(() => {
    if (!isOpen) return
    const handleKey = (e: KeyboardEvent) => {
      if (e.key === 'Escape') setIsOpen(false)
    }
    document.addEventListener('keydown', handleKey)
    return () => document.removeEventListener('keydown', handleKey)
  }, [isOpen])

  return (
    <div ref={containerRef} className={cn('relative', className)}>
      <button
        type="button"
        onClick={() => setIsOpen(!isOpen)}
        className={cn(
          'flex items-center gap-2 h-10 px-3.5 rounded-xl border border-[var(--border-primary)] bg-[var(--surface-primary)] text-sm transition-all duration-200',
          'hover:border-[var(--text-tertiary)]',
          isOpen && 'ring-2 ring-primary-500/20 border-primary-500',
          triggerClassName
        )}
        aria-expanded={isOpen}
        aria-haspopup="listbox"
      >
        <span className={cn(
          'flex-1 text-left truncate',
          selected ? 'text-[var(--text-primary)]' : 'text-[var(--text-muted)]'
        )}>
          {selected?.label || placeholder}
        </span>
        <ChevronDown
          size={16}
          className={cn(
            'text-[var(--text-tertiary)] transition-transform duration-200',
            isOpen && 'rotate-180'
          )}
        />
      </button>

      <AnimatePresence>
        {isOpen && (
          <motion.div
            className="absolute top-full left-0 mt-1.5 w-full min-w-[160px] rounded-xl border border-[var(--border-primary)] bg-[var(--surface-elevated)] shadow-lg overflow-hidden"
            style={{ zIndex: 50 }}
            variants={scaleVariants}
            initial="initial"
            animate="animate"
            exit="exit"
            role="listbox"
          >
            <div className="py-1.5 max-h-60 overflow-y-auto">
              {items.map((item) => (
                <button
                  key={item.value}
                  type="button"
                  onClick={() => {
                    onSelect(item.value)
                    setIsOpen(false)
                  }}
                  className={cn(
                    'flex items-center gap-2.5 w-full px-3.5 py-2 text-sm text-left transition-colors',
                    'hover:bg-[var(--interactive-hover)]',
                    item.value === value
                      ? 'text-primary-500 font-medium'
                      : 'text-[var(--text-primary)]'
                  )}
                  role="option"
                  aria-selected={item.value === value}
                >
                  {item.icon && <span className="flex-shrink-0">{item.icon}</span>}
                  {item.label}
                </button>
              ))}
            </div>
          </motion.div>
        )}
      </AnimatePresence>
    </div>
  )
}
