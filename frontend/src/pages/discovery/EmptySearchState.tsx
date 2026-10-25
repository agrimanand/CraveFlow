import { SearchX } from 'lucide-react'
import { Button } from '@/components/ui'

interface EmptySearchStateProps {
  query: string
  onClear: () => void
}

export function EmptySearchState({ query, onClear }: EmptySearchStateProps) {
  return (
    <div className="flex flex-col items-center justify-center text-center py-20 px-4">
      <div className="w-16 h-16 rounded-2xl bg-[var(--surface-tertiary)] flex items-center justify-center text-[var(--text-muted)] mb-5">
        <SearchX size={28} />
      </div>
      <h3 className="text-lg font-semibold text-[var(--text-primary)] mb-1.5">
        No restaurants found
      </h3>
      <p className="text-sm text-[var(--text-tertiary)] max-w-sm mb-5">
        {query
          ? `We couldn't find any results for "${query}". Try a different search term.`
          : 'No restaurants match your current filters. Try adjusting them.'}
      </p>
      <Button variant="secondary" size="sm" onClick={onClear}>
        Clear search
      </Button>
    </div>
  )
}
