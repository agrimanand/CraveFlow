import { useEffect, useState, useCallback, useRef } from 'react'
import { Bike, Navigation, MapPin, RefreshCw, Play, Square, Package, ArrowRight } from 'lucide-react'
import { PageTransition, EmptyState } from '@/components/common'
import { Button, Badge, useToast } from '@/components/ui'
import { deliveryApi } from '@/api/delivery'
import type { DeliveryTrackingResponseDto } from '@/types'
import { DeliveryMap } from '@/components/orders/DeliveryMap'

export function DeliveryDashboard() {
  const { toast } = useToast()

  const [activeTab, setActiveTab] = useState<'available' | 'active'>('active')
  const [availableDeliveries, setAvailableDeliveries] = useState<DeliveryTrackingResponseDto[]>([])
  const [myDeliveries, setMyDeliveries] = useState<DeliveryTrackingResponseDto[]>([])
  const [isLoading, setIsLoading] = useState(true)
  const [isRefreshing, setIsRefreshing] = useState(false)
  const [actionLoadingId, setActionLoadingId] = useState<string | null>(null)

  // Demo GPS Simulation State
  const [simulatingOrderId, setSimulatingOrderId] = useState<string | null>(null)
  const [simulationProgress, setSimulationProgress] = useState<number>(0)
  const simulationIntervalRef = useRef<any>(null)

  const loadData = useCallback(async (showRefreshing = false) => {
    if (showRefreshing) setIsRefreshing(true)
    else setIsLoading(true)

    try {
      const [availRes, myRes] = await Promise.allSettled([
        deliveryApi.getAvailableDeliveries(),
        deliveryApi.getMyDeliveries()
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
    return () => {
      if (simulationIntervalRef.current) {
        clearInterval(simulationIntervalRef.current)
      }
    }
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

  const startGpsSimulation = (delivery: DeliveryTrackingResponseDto) => {
    if (!delivery.restaurantLat || !delivery.deliveryLat || !delivery.restaurantLng || !delivery.deliveryLng) {
      toast('error', 'Missing valid coordinates for GPS simulation')
      return
    }

    if (simulationIntervalRef.current) {
      clearInterval(simulationIntervalRef.current)
    }

    setSimulatingOrderId(delivery.orderId)
    setSimulationProgress(0)

    const totalSteps = 10
    let currentStep = 0

    const startLat = delivery.restaurantLat
    const startLng = delivery.restaurantLng
    const endLat = delivery.deliveryLat
    const endLng = delivery.deliveryLng

    toast('info', 'Live GPS movement simulation started (10 waypoints)')

    simulationIntervalRef.current = setInterval(async () => {
      currentStep += 1
      const progressRatio = currentStep / totalSteps
      const lat = startLat + (endLat - startLat) * progressRatio
      const lng = startLng + (endLng - startLng) * progressRatio

      setSimulationProgress(Math.round(progressRatio * 100))

      try {
        const updated = await deliveryApi.updateLocation(delivery.orderId, lat, lng)
        // Update local state
        setMyDeliveries(prev => prev.map(d => d.orderId === delivery.orderId ? updated : d))
      } catch (err) {
        console.error('Simulation step error:', err)
      }

      if (currentStep >= totalSteps) {
        if (simulationIntervalRef.current) {
          clearInterval(simulationIntervalRef.current)
          simulationIntervalRef.current = null
        }
        setSimulatingOrderId(null)
        toast('success', 'Simulation reached destination! Ready to mark Delivered.')
      }
    }, 2000)
  }

  const stopGpsSimulation = () => {
    if (simulationIntervalRef.current) {
      clearInterval(simulationIntervalRef.current)
      simulationIntervalRef.current = null
    }
    setSimulatingOrderId(null)
    toast('info', 'GPS simulation paused.')
  }

  if (isLoading && myDeliveries.length === 0 && availableDeliveries.length === 0) {
    return (
      <PageTransition>
        <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 py-12 text-center">
          <div className="animate-spin rounded-full h-12 w-12 border-b-2 border-primary-500 mx-auto mb-4" />
          <p className="text-sm text-[var(--text-secondary)]">Connecting to delivery portal...</p>
        </div>
      </PageTransition>
    )
  }

  return (
    <PageTransition>
      <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 py-8 space-y-6">
        {/* Header Banner */}
        <div className="p-6 rounded-2xl border border-[var(--border-primary)] bg-[var(--surface-elevated)] flex flex-col md:flex-row items-start md:items-center justify-between gap-4">
          <div className="flex items-center gap-4">
            <div className="w-14 h-14 rounded-2xl bg-primary-100 dark:bg-primary-950/40 text-primary-600 dark:text-primary-400 flex items-center justify-center font-bold">
              <Bike size={28} />
            </div>
            <div>
              <div className="flex items-center gap-2">
                <h1 className="text-xl font-bold text-[var(--text-primary)]">Delivery Partner Portal</h1>
                <Badge variant="success">Online & Available</Badge>
              </div>
              <p className="text-xs text-[var(--text-secondary)] mt-0.5">
                Active Deliveries: {myDeliveries.length} • Available in Area: {availableDeliveries.length}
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

        {/* Navigation Tabs */}
        <div className="flex items-center gap-2 border-b border-[var(--border-secondary)] pb-2">
          <button
            onClick={() => setActiveTab('active')}
            className={`px-4 py-2 rounded-lg text-sm font-semibold transition-all flex items-center gap-2 ${
              activeTab === 'active'
                ? 'bg-primary-500 text-white shadow-sm'
                : 'text-[var(--text-secondary)] hover:bg-[var(--surface-tertiary)]'
            }`}
          >
            <Navigation size={16} />
            My Active Deliveries ({myDeliveries.length})
          </button>
          <button
            onClick={() => setActiveTab('available')}
            className={`px-4 py-2 rounded-lg text-sm font-semibold transition-all flex items-center gap-2 ${
              activeTab === 'available'
                ? 'bg-primary-500 text-white shadow-sm'
                : 'text-[var(--text-secondary)] hover:bg-[var(--surface-tertiary)]'
            }`}
          >
            <Package size={16} />
            Available for Pickup ({availableDeliveries.length})
          </button>
        </div>

        {/* Tab 1: Active Deliveries */}
        {activeTab === 'active' && (
          <div className="space-y-6">
            {myDeliveries.length === 0 ? (
              <EmptyState
                icon={<Bike size={32} />}
                title="No active deliveries assigned"
                description="Check the 'Available for Pickup' tab to accept incoming orders."
              />
            ) : (
              myDeliveries.map(delivery => (
                <div
                  key={delivery.orderId}
                  className="p-6 rounded-2xl border border-[var(--border-primary)] bg-[var(--surface-elevated)] space-y-6 shadow-sm"
                >
                  <div className="flex flex-col sm:flex-row items-start sm:items-center justify-between gap-3 pb-4 border-b border-[var(--border-secondary)]">
                    <div>
                      <span className="text-xs font-mono text-[var(--text-tertiary)] uppercase">
                        Order #{delivery.orderId.slice(0, 8)}
                      </span>
                      <h3 className="font-semibold text-lg text-[var(--text-primary)]">
                        Status: {delivery.deliveryStatus}
                      </h3>
                      <p className="text-xs text-[var(--text-muted)]">
                        Order Lifecycle: {delivery.orderStatus} • ETA: ~{delivery.estimatedArrivalMinutes || 25} mins
                      </p>
                    </div>

                    {/* Order Workflow Action Buttons */}
                    <div className="flex flex-wrap items-center gap-2">
                      {delivery.deliveryStatus === 'ASSIGNED' && (
                        <Button
                          size="sm"
                          disabled={actionLoadingId === delivery.orderId}
                          onClick={() => handleUpdateStatus(delivery.orderId, 'PICKED_UP')}
                        >
                          Pick Up Order
                        </Button>
                      )}
                      {delivery.deliveryStatus === 'PICKED_UP' && (
                        <Button
                          size="sm"
                          disabled={actionLoadingId === delivery.orderId}
                          onClick={() => handleUpdateStatus(delivery.orderId, 'OUT_FOR_DELIVERY')}
                        >
                          Start Delivery Run
                        </Button>
                      )}
                      {delivery.deliveryStatus === 'OUT_FOR_DELIVERY' && (
                        <Button
                          size="sm"
                          variant="primary"
                          disabled={actionLoadingId === delivery.orderId}
                          onClick={() => handleUpdateStatus(delivery.orderId, 'DELIVERED')}
                        >
                          Mark as Delivered
                        </Button>
                      )}
                    </div>
                  </div>

                  {/* Interactive GPS Movement Simulation Controller */}
                  <div className="p-4 rounded-xl border border-blue-200 dark:border-blue-900 bg-blue-50/50 dark:bg-blue-950/20 space-y-3">
                    <div className="flex items-center justify-between">
                      <div className="flex items-center gap-2">
                        <Navigation size={18} className="text-blue-600 dark:text-blue-400" />
                        <span className="text-sm font-semibold text-blue-900 dark:text-blue-200">
                          Demo Live GPS Movement Simulator
                        </span>
                      </div>

                      {simulatingOrderId === delivery.orderId ? (
                        <Button
                          size="sm"
                          variant="danger"
                          onClick={stopGpsSimulation}
                          leftIcon={<Square size={14} />}
                        >
                          Stop Simulation
                        </Button>
                      ) : (
                        <Button
                          size="sm"
                          variant="outline"
                          onClick={() => startGpsSimulation(delivery)}
                          leftIcon={<Play size={14} />}
                        >
                          Start GPS Movement
                        </Button>
                      )}
                    </div>

                    <p className="text-xs text-blue-800 dark:text-blue-300">
                      Simulates real-time rider GPS telemetry between restaurant ({delivery.restaurantLat?.toFixed(4)}, {delivery.restaurantLng?.toFixed(4)}) and customer ({delivery.deliveryLat?.toFixed(4)}, {delivery.deliveryLng?.toFixed(4)}), broadcasting live coordinates over STOMP WebSockets.
                    </p>

                    {simulatingOrderId === delivery.orderId && (
                      <div className="space-y-1">
                        <div className="flex justify-between text-xs font-semibold text-blue-700 dark:text-blue-300">
                          <span>Rider en route...</span>
                          <span>{simulationProgress}%</span>
                        </div>
                        <div className="w-full bg-blue-200 dark:bg-blue-900 h-2 rounded-full overflow-hidden">
                          <div
                            className="bg-blue-600 h-full transition-all duration-500 rounded-full"
                            style={{ width: `${simulationProgress}%` }}
                          />
                        </div>
                      </div>
                    )}
                  </div>

                  {/* Live Animated Map */}
                  <div className="space-y-2">
                    <span className="text-xs font-semibold uppercase tracking-wider text-[var(--text-secondary)]">
                      Current Telemetry Map
                    </span>
                    <DeliveryMap trackingData={delivery} />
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
                {availableDeliveries.map(del => (
                  <div
                    key={del.orderId}
                    className="p-5 rounded-2xl border border-[var(--border-primary)] bg-[var(--surface-elevated)] space-y-4 hover:border-primary-400 transition-all shadow-sm"
                  >
                    <div className="flex items-start justify-between">
                      <div>
                        <span className="text-xs font-mono text-[var(--text-tertiary)] uppercase">
                          Order #{del.orderId.slice(0, 8)}
                        </span>
                        <h4 className="font-semibold text-base text-[var(--text-primary)]">
                          Ready for Delivery
                        </h4>
                        <p className="text-xs text-[var(--text-muted)]">
                          Status: {del.orderStatus}
                        </p>
                      </div>
                      <Badge variant="warning">Unassigned</Badge>
                    </div>

                    <div className="space-y-2 text-xs text-[var(--text-secondary)]">
                      <div className="flex items-center gap-2">
                        <MapPin size={14} className="text-primary-500 shrink-0" />
                        <span>Pickup: Restaurant Coordinates ({del.restaurantLat?.toFixed(4)}, {del.restaurantLng?.toFixed(4)})</span>
                      </div>
                      <div className="flex items-center gap-2">
                        <Navigation size={14} className="text-emerald-500 shrink-0" />
                        <span>Dropoff: Customer Coordinates ({del.deliveryLat?.toFixed(4)}, {del.deliveryLng?.toFixed(4)})</span>
                      </div>
                    </div>

                    <div className="pt-3 border-t border-[var(--border-secondary)] flex justify-end">
                      <Button
                        size="sm"
                        disabled={actionLoadingId === del.orderId}
                        onClick={() => handleAcceptDelivery(del.orderId)}
                        rightIcon={<ArrowRight size={14} />}
                      >
                        Accept Assignment
                      </Button>
                    </div>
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
