import { useRef, useEffect, useState, useCallback } from 'react'
import { Search, X, MapPin } from 'lucide-react'
import { cn } from '@/utils'

interface SearchBarProps {
  value: string
  onChange: (value: string) => void
  className?: string
}

export function SearchBar({ value, onChange, className }: SearchBarProps) {
  const [localValue, setLocalValue] = useState(value)
  const debounceRef = useRef<ReturnType<typeof setTimeout> | null>(null)
  const inputRef = useRef<HTMLInputElement>(null)

  // Sync external value changes
  useEffect(() => {
    setLocalValue(value)
  }, [value])

  const debouncedChange = useCallback(
    (val: string) => {
      if (debounceRef.current) clearTimeout(debounceRef.current)
      debounceRef.current = setTimeout(() => {
        onChange(val)
      }, 300)
    },
    [onChange]
  )

  const handleChange = (e: React.ChangeEvent<HTMLInputElement>) => {
    const val = e.target.value
    setLocalValue(val)
    debouncedChange(val)
  }

  const handleClear = () => {
    setLocalValue('')
    onChange('')
    inputRef.current?.focus()
  }

  return (
    <div className={cn('flex flex-col sm:flex-row gap-2.5', className)}>
      {/* Location */}
      <div className="flex items-center gap-2 h-11 px-4 rounded-xl border border-[var(--border-primary)] bg-[var(--surface-elevated)] flex-shrink-0">
        <MapPin size={16} className="text-primary-500" />
        <span className="text-sm text-[var(--text-muted)] whitespace-nowrap">Deliver to: Your location</span>
      </div>

      {/* Search input */}
      <div className="relative flex-1">
        <Search size={16} className="absolute left-3.5 top-1/2 -translate-y-1/2 text-[var(--text-muted)]" />
        <input
          ref={inputRef}
          type="text"
          value={localValue}
          onChange={handleChange}
          placeholder="Search restaurants, dishes or cuisines..."
          className="w-full h-11 pl-10 pr-10 rounded-xl border border-[var(--border-primary)] bg-[var(--surface-elevated)] text-sm text-[var(--text-primary)] placeholder:text-[var(--text-muted)] focus:outline-none focus:ring-2 focus:ring-primary-500/20 focus:border-primary-500 transition-all"
          aria-label="Search restaurants, dishes or cuisines"
        />
        {localValue && (
          <button
            type="button"
            onClick={handleClear}
            className="absolute right-3 top-1/2 -translate-y-1/2 p-0.5 rounded text-[var(--text-muted)] hover:text-[var(--text-primary)] transition-colors"
            aria-label="Clear search"
          >
            <X size={16} />
          </button>
        )}
      </div>
    </div>
  )
}
