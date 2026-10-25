import { cn } from '@/utils'

const suggestions = [
  'Leave at the door',
  'Call when outside',
  'Do not ring the bell',
]

interface DeliveryInstructionsProps {
  value: string
  onChange: (value: string) => void
}

export function DeliveryInstructions({ value, onChange }: DeliveryInstructionsProps) {
  return (
    <div className="space-y-3">
      <h3 className="text-base font-semibold text-[var(--text-primary)]">Delivery instructions</h3>
      <textarea
        value={value}
        onChange={(e) => onChange(e.target.value)}
        placeholder="Add instructions for your delivery partner"
        className="w-full h-20 p-3 rounded-xl border border-[var(--border-primary)] bg-[var(--surface-primary)] text-sm text-[var(--text-primary)] placeholder:text-[var(--text-muted)] focus:outline-none focus:ring-2 focus:ring-primary-500/20 focus:border-primary-500 resize-none transition-all"
        aria-label="Delivery instructions"
      />
      <div className="flex flex-wrap gap-2">
        {suggestions.map((s) => (
          <button
            key={s}
            type="button"
            onClick={() => onChange(value ? `${value}\n${s}` : s)}
            className={cn(
              'px-3 py-1.5 rounded-lg text-xs font-medium border transition-colors',
              value.includes(s)
                ? 'bg-primary-50 dark:bg-primary-950/20 text-primary-600 dark:text-primary-400 border-primary-200 dark:border-primary-800'
                : 'bg-[var(--surface-elevated)] text-[var(--text-secondary)] border-[var(--border-primary)] hover:border-[var(--text-muted)]'
            )}
          >
            {s}
          </button>
        ))}
      </div>
    </div>
  )
}
