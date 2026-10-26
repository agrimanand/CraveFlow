import { formatMoney } from '@/utils/pricing';
import { useEffect, useState } from 'react'
import { Link } from 'react-router-dom'
import { ClipboardList, ChevronRight, Package, Clock, Ban, CheckCircle } from 'lucide-react'
import { PageTransition, EmptyState } from '@/components/common'
import { Button, useToast } from '@/components/ui'
import { orderApi } from '@/api/orders'
import type { OrderSummaryResponseDto } from '@/types'
import { cn } from '@/utils'

export function Orders() {
  const [orders, setOrders] = useState<OrderSummaryResponseDto[]>([])
  const [isLoading, setIsLoading] = useState(true)
  const { toast } = useToast()

  useEffect(() => {
    const fetchOrders = async () => {
      try {
        setIsLoading(true)
        const response = await orderApi.getCustomerOrders(0, 50)
        setOrders(response?.content || [])
      } catch (error) {
        console.error('Failed to load orders', error)
        toast('error', 'Failed to load your orders')
      } finally {
        setIsLoading(false)
      }
    }
    fetchOrders()
  }, [toast])

  const getStatusDisplay = (status: string) => {
    switch (status.toUpperCase()) {
      case 'PLACED':
      case 'PENDING':
        return { icon: Clock, color: 'text-warning-500', bg: 'bg-warning-50 dark:bg-warning-500/10', label: 'Placed' }
      case 'CONFIRMED':
      case 'ACCEPTED':
        return { icon: CheckCircle, color: 'text-info-500', bg: 'bg-info-50 dark:bg-info-500/10', label: 'Confirmed' }
      case 'PREPARING':
        return { icon: Package, color: 'text-primary-500', bg: 'bg-primary-50 dark:bg-primary-500/10', label: 'Preparing' }
      case 'READY_FOR_PICKUP':
        return { icon: Package, color: 'text-warning-500', bg: 'bg-warning-50 dark:bg-warning-500/10', label: 'Ready for pickup' }
      case 'PICKED_UP':
      case 'OUT_FOR_DELIVERY':
      case 'ON_THE_WAY':
        return { icon: Package, color: 'text-info-500', bg: 'bg-info-50 dark:bg-info-500/10', label: 'Out for delivery' }
      case 'DELIVERED':
        return { icon: CheckCircle, color: 'text-success-500', bg: 'bg-success-50 dark:bg-success-500/10', label: 'Delivered' }
      case 'CANCELLED':
        return { icon: Ban, color: 'text-error-500', bg: 'bg-error-50 dark:bg-error-500/10', label: 'Cancelled' }
      default:
        return { icon: Clock, color: 'text-[var(--text-tertiary)]', bg: 'bg-[var(--surface-tertiary)]', label: status }
    }
  }

  return (
    <PageTransition>
      <div className="max-w-4xl mx-auto px-4 sm:px-6 lg:px-8 py-8">
        <div className="mb-8 flex items-center justify-between">
          <div>
            <h1 className="text-2xl font-bold text-[var(--text-primary)]">
              Your Orders
            </h1>
            <p className="text-sm text-[var(--text-tertiary)] mt-1">
              Track and manage your orders
            </p>
          </div>
        </div>

        {isLoading ? (
          <div className="space-y-4">
            {[1, 2, 3].map((i) => (
              <div key={i} className="h-32 rounded-xl bg-[var(--surface-tertiary)] animate-pulse" />
            ))}
          </div>
        ) : orders.length === 0 ? (
          <EmptyState
            icon={<ClipboardList size={28} />}
            title="No orders yet"
            description="Your order history will appear here once you place your first order."
            action={
              <Link to="/restaurants">
                <Button>Explore restaurants</Button>
              </Link>
            }
          />
        ) : (
          <div className="space-y-4">
            {orders.map((order) => {
              const statusDisplay = getStatusDisplay(order.status)
              const StatusIcon = statusDisplay.icon
              const formattedDate = new Date(order.placedAt)

              return (
                <Link
                  key={order.id}
                  to={`/orders/${order.id}/track`}
                  className="block p-4 sm:p-5 rounded-xl border border-[var(--border-primary)] bg-[var(--surface-elevated)] hover:border-[var(--text-muted)] transition-colors group"
                >
                  <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-4">
                    <div className="flex items-start gap-4">
                      <div className="w-12 h-12 rounded-xl bg-[var(--surface-tertiary)] flex items-center justify-center flex-shrink-0 text-[var(--text-secondary)] font-bold text-lg">
                        {order.restaurantName.charAt(0)}
                      </div>
                      <div>
                        <h3 className="text-base font-semibold text-[var(--text-primary)] group-hover:text-primary-500 transition-colors">
                          {order.restaurantName}
                        </h3>
                        <p className="text-sm text-[var(--text-secondary)] mt-0.5">
                          ₹{formatMoney(order.totalAmount)} • {order.totalItems} {order.totalItems === 1 ? 'item' : 'items'}
                        </p>
                        <p className="text-xs text-[var(--text-tertiary)] mt-1">
                          {new Intl.DateTimeFormat('en-IN', { month: 'short', day: 'numeric', year: 'numeric', hour: 'numeric', minute: 'numeric', hour12: true }).format(formattedDate)}
                        </p>
                      </div>
                    </div>

                    <div className="flex items-center justify-between sm:justify-end gap-4 border-t border-[var(--border-secondary)] sm:border-0 pt-3 sm:pt-0">
                      <div className={cn('flex items-center gap-1.5 px-2.5 py-1 rounded-md text-xs font-medium', statusDisplay.bg, statusDisplay.color)}>
                        <StatusIcon size={14} />
                        {statusDisplay.label}
                      </div>
                      <ChevronRight size={18} className="text-[var(--text-tertiary)] group-hover:text-[var(--text-primary)] transition-colors" />
                    </div>
                  </div>
                </Link>
              )
            })}
          </div>
        )}
      </div>
    </PageTransition>
  )
}
