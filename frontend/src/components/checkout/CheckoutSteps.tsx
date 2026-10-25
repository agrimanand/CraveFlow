import { Check } from 'lucide-react'
import { cn } from '@/utils'

const steps = [
  { id: 1, label: 'Delivery' },
  { id: 2, label: 'Payment' },
  { id: 3, label: 'Review' },
]

interface CheckoutStepsProps {
  currentStep: number
}

export function CheckoutSteps({ currentStep }: CheckoutStepsProps) {
  return (
    <div className="flex items-center justify-center gap-2 sm:gap-4" aria-label="Checkout progress">
      {steps.map((step, index) => {
        const isComplete = currentStep > step.id
        const isCurrent = currentStep === step.id
        return (
          <div key={step.id} className="flex items-center gap-2 sm:gap-4">
            <div className="flex items-center gap-2">
              <div
                className={cn(
                  'w-8 h-8 rounded-full flex items-center justify-center text-xs font-bold transition-colors duration-300',
                  isComplete && 'bg-success-500 text-white',
                  isCurrent && 'bg-primary-500 text-white',
                  !isComplete && !isCurrent && 'bg-[var(--surface-tertiary)] text-[var(--text-muted)]'
                )}
              >
                {isComplete ? <Check size={14} /> : step.id}
              </div>
              <span
                className={cn(
                  'text-sm font-medium hidden sm:block',
                  isCurrent ? 'text-[var(--text-primary)]' : 'text-[var(--text-muted)]'
                )}
              >
                {step.label}
              </span>
            </div>
            {index < steps.length - 1 && (
              <div className={cn(
                'w-8 sm:w-12 h-0.5 rounded-full transition-colors duration-300',
                currentStep > step.id ? 'bg-success-500' : 'bg-[var(--border-primary)]'
              )} />
            )}
          </div>
        )
      })}
    </div>
  )
}
