import { useState } from 'react'
import { motion } from 'framer-motion'
import { Star, MessageSquare } from 'lucide-react'
import { Avatar, Button, Modal } from '@/components/ui'
import { staggerContainer, staggerItem } from '@/animations'
import type { ReviewData } from './data'

interface ReviewsPreviewProps {
  reviews: ReviewData[]
  rating: number
  reviewCount: number
}

function ReviewCard({ review }: { review: ReviewData }) {
  return (
    <motion.div
      variants={staggerItem}
      className="p-4 rounded-xl border border-[var(--border-primary)] bg-[var(--surface-elevated)]"
    >
      <div className="flex items-center gap-3 mb-2.5">
        <Avatar name={review.name} size="sm" />
        <div className="flex-1 min-w-0">
          <p className="text-sm font-medium text-[var(--text-primary)] truncate">{review.name}</p>
          <p className="text-xs text-[var(--text-muted)]">{review.date}</p>
        </div>
        <div className="flex items-center gap-0.5">
          {Array.from({ length: review.rating }).map((_, i) => (
            <Star key={i} size={11} className="text-warning-500 fill-warning-500" />
          ))}
        </div>
      </div>
      <p className="text-sm text-[var(--text-secondary)] leading-relaxed">{review.review}</p>
    </motion.div>
  )
}

export function ReviewsPreview({ reviews, rating, reviewCount }: ReviewsPreviewProps) {
  const [showAll, setShowAll] = useState(false)
  const hasReviews = reviews && reviews.length > 0

  return (
    <section className="py-8">
      <div className="flex items-center justify-between gap-3 mb-5">
        <div>
          <h2 className="text-lg font-semibold text-[var(--text-primary)]">Customer reviews</h2>
          <div className="flex items-center gap-2 mt-1">
            <div className="flex items-center gap-0.5">
              <Star size={14} className="text-warning-500 fill-warning-500" />
              <span className="text-sm font-semibold text-[var(--text-primary)]">
                {rating > 0 ? rating.toFixed(1) : 'New'}
              </span>
            </div>
            <span className="text-xs text-[var(--text-muted)]">
              ({reviewCount > 0 ? reviewCount.toLocaleString() : reviews.length} reviews)
            </span>
          </div>
        </div>
        {hasReviews && reviews.length > 3 && (
          <Button variant="ghost" size="sm" onClick={() => setShowAll(true)}>
            View all
          </Button>
        )}
      </div>

      {!hasReviews ? (
        <div className="p-8 rounded-xl border border-[var(--border-primary)] bg-[var(--surface-elevated)] text-center flex flex-col items-center justify-center">
          <div className="w-10 h-10 rounded-full bg-[var(--surface-tertiary)] flex items-center justify-center text-[var(--text-muted)] mb-2">
            <MessageSquare size={18} />
          </div>
          <p className="text-sm font-medium text-[var(--text-secondary)]">No reviews yet</p>
          <p className="text-xs text-[var(--text-muted)] mt-0.5">Order from this restaurant to leave the first review!</p>
        </div>
      ) : (
        <motion.div
          className="grid grid-cols-1 md:grid-cols-3 gap-4"
          variants={staggerContainer}
          initial="initial"
          whileInView="animate"
          viewport={{ once: true }}
        >
          {reviews.slice(0, 3).map((review) => (
            <ReviewCard key={review.id} review={review} />
          ))}
        </motion.div>
      )}

      {/* All reviews modal */}
      {hasReviews && (
        <Modal isOpen={showAll} onClose={() => setShowAll(false)} title="All Reviews" size="lg">
          <div className="space-y-4 max-h-[60vh] overflow-y-auto pr-1">
            {reviews.map((review) => (
              <div key={review.id} className="p-4 rounded-xl border border-[var(--border-primary)]">
                <div className="flex items-center gap-3 mb-2">
                  <Avatar name={review.name} size="sm" />
                  <div className="flex-1">
                    <p className="text-sm font-medium text-[var(--text-primary)]">{review.name}</p>
                    <p className="text-xs text-[var(--text-muted)]">{review.date}</p>
                  </div>
                  <div className="flex items-center gap-0.5">
                    {Array.from({ length: review.rating }).map((_, i) => (
                      <Star key={i} size={11} className="text-warning-500 fill-warning-500" />
                    ))}
                  </div>
                </div>
                <p className="text-sm text-[var(--text-secondary)] leading-relaxed">{review.review}</p>
              </div>
            ))}
          </div>
        </Modal>
      )}
    </section>
  )
}
