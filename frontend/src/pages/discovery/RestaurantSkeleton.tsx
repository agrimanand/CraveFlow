import { Skeleton } from '@/components/ui'

export function RestaurantSkeleton() {
  return (
    <div className="rounded-2xl border border-[var(--border-primary)] bg-[var(--surface-elevated)] overflow-hidden">
      <Skeleton variant="rectangular" className="w-full h-48 sm:h-44 !rounded-none" />
      <div className="p-4 space-y-3">
        <div className="flex items-start justify-between gap-2">
          <div className="flex-1 space-y-1.5">
            <Skeleton variant="text" className="w-3/4 h-4" />
            <Skeleton variant="text" className="w-1/2 h-3" />
          </div>
          <Skeleton variant="rectangular" className="w-14 h-6 rounded-md" />
        </div>
        <div className="flex gap-3">
          <Skeleton variant="text" className="w-12 h-3" />
          <Skeleton variant="text" className="w-20 h-3" />
          <Skeleton variant="text" className="w-8 h-3" />
        </div>
      </div>
    </div>
  )
}

export function RestaurantGridSkeleton() {
  return (
    <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-3 gap-5">
      {Array.from({ length: 9 }).map((_, i) => (
        <RestaurantSkeleton key={i} />
      ))}
    </div>
  )
}
