import { useEffect, useState, useCallback } from 'react'
import { Bike, MapPin, RefreshCw, Package, CheckCircle2 } from 'lucide-react'
import { PageTransition, EmptyState } from '@/components/common'
import { Button, Badge, useToast } from '@/components/ui'
import { deliveryApi } from '@/api/delivery'
import type { DeliveryTrackingResponseDto } from '@/types'

export function DeliveryDashboard() {
  const { toast } = useToast()

  const [activeTab, setActiveTab] = useState<'available' | 'active'>('active')
  const [availableDeliveries, setAvailableDeliveries] = useState<DeliveryTrackingResponseDto[]>([])
  const [myDeliveries, setMyDeliveries] = useState<DeliveryTrackingResponseDto[]>([])
  const [isLoading, setIsLoading] = useState(true)
  const [isRefreshing, setIsRefreshing] = useState(false)
  const [actionLoadingId, setActionLoadingId] = useState<string | null>(null)

  const loadData = useCallback(async (showRefreshing = false) => {
    if (showRefreshing) setIsRefreshing(true)
    else setIsLoading(true)

    try {
      const [availRes, myRes] = await Promise.allSettled([
        deliveryApi.getAvailableDeliveries(),
        deliveryApi.getMyDeliveries(),
      ])

      if (availRes.status === 'fulfilled') {
        setAvailableDeliveries(availRes.value)
      }
      if (myRes.status === 'fulfilled') {
        setMyDeliveries(myRes.value)
      }
    } catch (err: any) {
      console.error('Failed to load delivery partner data:', err)
      toast('error', err?.response?.data?.message || 'Failed to load delivery data')
    } finally {
      setIsLoading(false)
      setIsRefreshing(false)
    }
  }, [toast])

  useEffect(() => {
    loadData()
  }, [loadData])

  const handleAcceptDelivery = async (orderId: string) => {
    setActionLoadingId(orderId)
    try {
      await deliveryApi.acceptDelivery(orderId)
      toast('success', 'Delivery assigned to you!')
      setActiveTab('active')
      await loadData(true)
    } catch (err: any) {
      toast('error', err?.response?.data?.message || 'Failed to accept delivery')
    } finally {
      setActionLoadingId(null)
    }
  }

  const handleUpdateStatus = async (orderId: string, nextStatus: string) => {
    setActionLoadingId(orderId)
    try {
      await deliveryApi.updateOrderStatus(orderId, nextStatus)
      toast('success', `Order status updated to ${nextStatus}`)
      await loadData(true)
    } catch (err: any) {
      toast('error', err?.response?.data?.message || 'Failed to update order status')
    } finally {
      setActionLoadingId(null)
    }
  }

  if (isLoading && myDeliveries.length === 0 && availableDeliveries.length === 0) {
    return (
      <PageTransition>
        <div className="max-w-6xl mx-auto px-4 sm:px-6 lg:px-8 py-12 text-center">
          <div className="animate-pulse space-y-4">
            <div className="h-8 bg-[var(--surface-tertiary)] rounded w-1/4"></div>
            <div className="h-64 bg-[var(--surface-tertiary)] rounded-2xl"></div>
          </div>
        </div>
      </PageTransition>
    )
  }

  return (
    <PageTransition>
      <div className="max-w-6xl mx-auto px-4 sm:px-6 lg:px-8 py-8 space-y-6">
        {/* Header Banner */}
        <div className="p-6 rounded-2xl border border-[var(--border-primary)] bg-[var(--surface-elevated)] flex flex-col md:flex-row items-start md:items-center justify-between gap-4">
          <div className="flex items-center gap-4">
            <div className="w-14 h-14 rounded-2xl bg-primary-100 dark:bg-primary-950/40 text-primary-600 dark:text-primary-400 flex items-center justify-center font-bold">
              <Bike size={28} />
            </div>
            <div>
              <div className="flex items-center gap-2">
                <h1 className="text-xl font-bold text-[var(--text-primary)]">Delivery Operations</h1>
                <Badge variant="primary">Shahbad Fleet</Badge>
              </div>
              <p className="text-xs text-[var(--text-secondary)] mt-0.5">
                Manage order assignments and customer doorstep delivery across Shahbad Markanda
              </p>
            </div>
          </div>

          <Button
            variant="outline"
            size="sm"
            onClick={() => loadData(true)}
            disabled={isRefreshing}
            leftIcon={<RefreshCw size={15} className={isRefreshing ? 'animate-spin' : ''} />}
          >
            Refresh
          </Button>
        </div>

        {/* Tab Controls */}
        <div className="flex gap-2 border-b border-[var(--border-primary)] pb-3">
          <button
            type="button"
            onClick={() => setActiveTab('active')}
            className={`px-4 py-2 rounded-xl text-sm font-semibold transition-colors flex items-center gap-2 ${
              activeTab === 'active'
                ? 'bg-primary-500 text-white shadow-sm'
                : 'text-[var(--text-secondary)] hover:bg-[var(--surface-tertiary)]'
            }`}
          >
            My Active Runs
            <span className="px-2 py-0.5 rounded-full text-xs bg-black/20 text-white font-bold">
              {myDeliveries.length}
            </span>
          </button>

          <button
            type="button"
            onClick={() => setActiveTab('available')}
            className={`px-4 py-2 rounded-xl text-sm font-semibold transition-colors flex items-center gap-2 ${
              activeTab === 'available'
                ? 'bg-primary-500 text-white shadow-sm'
                : 'text-[var(--text-secondary)] hover:bg-[var(--surface-tertiary)]'
            }`}
          >
            Available Orders
            <span className="px-2 py-0.5 rounded-full text-xs bg-black/20 text-white font-bold">
              {availableDeliveries.length}
            </span>
          </button>
        </div>

        {/* Tab 1: Active Runs */}
        {activeTab === 'active' && (
          <div className="space-y-4">
            {myDeliveries.length === 0 ? (
              <EmptyState
                icon={<Bike size={32} />}
                title="No active deliveries"
                description="Check the 'Available Orders' tab to accept newly prepared customer orders."
              />
            ) : (
              myDeliveries.map((delivery) => (
                <div
                  key={delivery.orderId}
                  className="p-5 sm:p-6 rounded-2xl border border-[var(--border-primary)] bg-[var(--surface-elevated)] space-y-5"
                >
                  <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-3 pb-4 border-b border-[var(--border-secondary)]">
                    <div>
                      <div className="flex items-center gap-2">
                        <span className="text-xs font-mono font-bold text-primary-600 dark:text-primary-400">
                          #{delivery.orderId.slice(0, 8).toUpperCase()}
                        </span>
                        <Badge variant="primary">{delivery.deliveryStatus}</Badge>
                      </div>
                      <h3 className="text-base font-bold text-[var(--text-primary)] mt-1">
                        {delivery.restaurantName}
                      </h3>
                    </div>

                    {/* Step Action Buttons */}
                    <div className="flex items-center gap-2">
                      {delivery.deliveryStatus === 'ASSIGNED' && (
                        <Button
                          size="sm"
                          disabled={actionLoadingId === delivery.orderId}
                          onClick={() => handleUpdateStatus(delivery.orderId, 'PICKED_UP')}
                        >
                          Confirm Pickup from Kitchen
                        </Button>
                      )}
                      {delivery.deliveryStatus === 'PICKED_UP' && (
                        <Button
                          size="sm"
                          disabled={actionLoadingId === delivery.orderId}
                          onClick={() => handleUpdateStatus(delivery.orderId, 'OUT_FOR_DELIVERY')}
                        >
                          Start Delivery Run (Out for Delivery)
                        </Button>
                      )}
                      {delivery.deliveryStatus === 'OUT_FOR_DELIVERY' && (
                        <Button
                          size="sm"
                          variant="primary"
                          disabled={actionLoadingId === delivery.orderId}
                          onClick={() => handleUpdateStatus(delivery.orderId, 'DELIVERED')}
                          leftIcon={<CheckCircle2 size={16} />}
                        >
                          Confirm Handover & Delivered
                        </Button>
                      )}
                    </div>
                  </div>

                  {/* Addresses summary */}
                  <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
                    <div className="p-4 rounded-xl bg-[var(--surface-secondary)] border border-[var(--border-secondary)] space-y-1">
                      <p className="text-xs font-semibold uppercase tracking-wider text-[var(--text-muted)]">
                        Pickup Restaurant
                      </p>
                      <p className="text-sm font-semibold text-[var(--text-primary)]">{delivery.restaurantName}</p>
                      <p className="text-xs text-[var(--text-secondary)]">{delivery.restaurantAddress || 'Shahbad Markanda'}</p>
                    </div>

                    <div className="p-4 rounded-xl bg-[var(--surface-secondary)] border border-[var(--border-secondary)] space-y-1">
                      <p className="text-xs font-semibold uppercase tracking-wider text-primary-600 dark:text-primary-400">
                        Customer Dropoff Address
                      </p>
                      <p className="text-sm font-semibold text-[var(--text-primary)]">{delivery.deliveryAddress}</p>
                      <p className="text-xs text-[var(--text-muted)]">Shahbad Markanda, Haryana 136135</p>
                    </div>
                  </div>
                </div>
              ))
            )}
          </div>
        )}

        {/* Tab 2: Available Deliveries */}
        {activeTab === 'available' && (
          <div className="space-y-4">
            {availableDeliveries.length === 0 ? (
              <EmptyState
                icon={<Package size={32} />}
                title="No orders waiting for pickup"
                description="Orders will appear here as soon as customers checkout and restaurants accept them."
              />
            ) : (
              <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
                {availableDeliveries.map((del) => (
                  <div
                    key={del.orderId}
                    className="p-5 rounded-2xl border border-[var(--border-primary)] bg-[var(--surface-elevated)] space-y-4 flex flex-col justify-between"
                  >
                    <div>
                      <div className="flex items-center justify-between">
                        <span className="text-xs font-mono font-bold text-primary-600 dark:text-primary-400">
                          #{del.orderId.slice(0, 8).toUpperCase()}
                        </span>
                        <Badge variant="warning">Ready for Pickup</Badge>
                      </div>
                      <h4 className="text-base font-bold text-[var(--text-primary)] mt-2">
                        {del.restaurantName}
                      </h4>
                      <p className="text-xs text-[var(--text-secondary)] mt-1 flex items-start gap-1">
                        <MapPin size={13} className="text-primary-500 mt-0.5 flex-shrink-0" />
                        <span>Deliver to: {del.deliveryAddress}</span>
                      </p>
                    </div>

                    <Button
                      size="sm"
                      onClick={() => handleAcceptDelivery(del.orderId)}
                      disabled={actionLoadingId === del.orderId}
                      leftIcon={<Bike size={14} />}
                      className="w-full"
                    >
                      Accept This Run
                    </Button>
                  </div>
                ))}
              </div>
            )}
          </div>
        )}
      </div>
    </PageTransition>
  )
}
