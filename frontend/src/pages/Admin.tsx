import { useEffect, useState, useCallback } from 'react'
import {
  Settings,
  Store,
  ShoppingBag,
  Users,
  Bike,
  DollarSign,
  RefreshCw,
  CheckCircle2,
  Server,
  Activity,
  Database,
  ArrowRight
} from 'lucide-react'
import { PageTransition, EmptyState } from '@/components/common'
import { Button, Badge, useToast } from '@/components/ui'
import { adminApi } from '@/api/admin'
import type { AdminDashboardResponseDto, OrderSummaryResponseDto, OrderStatus } from '@/types'
import { formatMoney } from '@/utils/pricing'

export function Admin() {
  const { toast } = useToast()
  const [data, setData] = useState<AdminDashboardResponseDto | null>(null)
  const [isLoading, setIsLoading] = useState(true)
  const [isRefreshing, setIsRefreshing] = useState(false)
  const [isSeeding, setIsSeeding] = useState(false)
  const [activeTab, setActiveTab] = useState<'overview' | 'orders'>('overview')

  // Orders Management tab
  const [allOrders, setAllOrders] = useState<OrderSummaryResponseDto[]>([])
  const [isLoadingOrders, setIsLoadingOrders] = useState(false)
  const [updatingOrderId, setUpdatingOrderId] = useState<string | null>(null)

  const loadMetrics = useCallback(async (showRefreshing = false) => {
    if (showRefreshing) setIsRefreshing(true)
    else setIsLoading(true)

    try {
      const res = await adminApi.getDashboard()
      setData(res)
    } catch (err: any) {
      console.error('Failed to load admin dashboard:', err)
      toast('error', err?.response?.data?.message || 'Failed to load platform metrics')
    } finally {
      setIsLoading(false)
      setIsRefreshing(false)
    }
  }, [toast])

  const loadAllOrders = useCallback(async () => {
    setIsLoadingOrders(true)
    try {
      const res = await adminApi.getAllOrders(0, 50)
      setAllOrders(res.content)
    } catch (err: any) {
      console.error('Failed to load all orders:', err)
      toast('error', 'Failed to load platform orders')
    } finally {
      setIsLoadingOrders(false)
    }
  }, [toast])

  useEffect(() => {
    loadMetrics()
  }, [loadMetrics])

  useEffect(() => {
    if (activeTab === 'orders') {
      loadAllOrders()
    }
  }, [activeTab, loadAllOrders])

  const handleSeedCatalog = async () => {
    if (isSeeding) return
    setIsSeeding(true)
    try {
      const result = await adminApi.seedCatalog()
      toast('success', result.summary || 'Shahbad Markanda catalog seeded successfully!')
      loadMetrics(true)
      if (activeTab === 'orders') loadAllOrders()
    } catch (err: any) {
      console.error('Failed to seed catalog:', err)
      toast('error', err?.response?.data?.message || 'Failed to seed catalog')
    } finally {
      setIsSeeding(false)
    }
  }

  const handleUpdateOrderStatus = async (orderId: string, newStatus: string) => {
    setUpdatingOrderId(orderId)
    try {
      await adminApi.updateOrderStatus(orderId, newStatus)
      toast('success', `Order status updated to ${newStatus}`)
      setAllOrders(prev => prev.map(o => o.id === orderId ? { ...o, status: newStatus } : o))
      loadMetrics(true)
    } catch (err: any) {
      console.error('Failed to update status:', err)
      toast('error', err?.response?.data?.message || 'Failed to update order status')
    } finally {
      setUpdatingOrderId(null)
    }
  }

  const getStatusBadge = (status: string) => {
    switch (status) {
      case 'PLACED': return <Badge variant="warning">Placed</Badge>
      case 'CONFIRMED': return <Badge variant="info">Confirmed</Badge>
      case 'PREPARING': return <Badge variant="primary">Preparing</Badge>
      case 'READY_FOR_PICKUP': return <Badge variant="default">Ready</Badge>
      case 'PICKED_UP': return <Badge variant="info">Picked Up</Badge>
      case 'OUT_FOR_DELIVERY': return <Badge variant="primary">Out for Delivery</Badge>
      case 'DELIVERED': return <Badge variant="success">Delivered</Badge>
      case 'CANCELLED': return <Badge variant="error">Cancelled</Badge>
      default: return <Badge>{status}</Badge>
    }
  }

  const ORDER_STATUS_OPTIONS: OrderStatus[] = [
    'PLACED',
    'CONFIRMED',
    'PREPARING',
    'READY_FOR_PICKUP',
    'OUT_FOR_DELIVERY',
    'DELIVERED',
    'CANCELLED'
  ]

  return (
    <PageTransition>
      <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 py-8 space-y-8">
        {/* Header Banner */}
        <div className="p-6 rounded-2xl border border-[var(--border-primary)] bg-[var(--surface-elevated)] flex flex-col md:flex-row items-start md:items-center justify-between gap-4">
          <div className="flex items-center gap-4">
            <div className="w-14 h-14 rounded-2xl bg-primary-100 dark:bg-primary-950/40 text-primary-600 dark:text-primary-400 flex items-center justify-center font-bold">
              <Settings size={28} />
            </div>
            <div>
              <div className="flex items-center gap-2">
                <h1 className="text-xl font-bold text-[var(--text-primary)]">Admin Operations Center</h1>
                <Badge variant="primary">Super Admin</Badge>
                <span className="text-xs px-2.5 py-0.5 rounded-full bg-emerald-100 dark:bg-emerald-950/50 text-emerald-700 dark:text-emerald-400 font-medium">
                  Shahbad Markanda (136135)
                </span>
              </div>
              <p className="text-xs text-[var(--text-secondary)] mt-0.5">
                Real-time platform monitoring, telemetry, and business intelligence
              </p>
            </div>
          </div>

          <div className="flex items-center gap-3">
            <Button
              variant="outline"
              size="sm"
              onClick={handleSeedCatalog}
              disabled={isSeeding}
              leftIcon={<Database size={15} className={isSeeding ? 'animate-spin' : ''} />}
            >
              {isSeeding ? 'Seeding...' : 'Seed Shahbad Catalog'}
            </Button>
            <Button
              variant="outline"
              size="sm"
              onClick={() => {
                loadMetrics(true)
                if (activeTab === 'orders') loadAllOrders()
              }}
              disabled={isRefreshing}
              leftIcon={<RefreshCw size={15} className={isRefreshing ? 'animate-spin' : ''} />}
            >
              Refresh
            </Button>
          </div>
        </div>

        {/* Tab navigation */}
        <div className="flex items-center gap-2 border-b border-[var(--border-primary)] pb-3">
          <button
            onClick={() => setActiveTab('overview')}
            className={`px-4 py-2 text-sm font-semibold rounded-xl transition-all ${
              activeTab === 'overview'
                ? 'bg-primary-600 text-white shadow-sm'
                : 'text-[var(--text-secondary)] hover:text-[var(--text-primary)] hover:bg-[var(--surface-secondary)]'
            }`}
          >
            Overview & Metrics
          </button>
          <button
            onClick={() => setActiveTab('orders')}
            className={`px-4 py-2 text-sm font-semibold rounded-xl transition-all flex items-center gap-2 ${
              activeTab === 'orders'
                ? 'bg-primary-600 text-white shadow-sm'
                : 'text-[var(--text-secondary)] hover:text-[var(--text-primary)] hover:bg-[var(--surface-secondary)]'
            }`}
          >
            <span>Platform Order Control</span>
            {allOrders.length > 0 && (
              <span className={`text-xs px-2 py-0.5 rounded-full ${activeTab === 'orders' ? 'bg-white/20 text-white' : 'bg-primary-100 text-primary-700'}`}>
                {allOrders.length}
              </span>
            )}
          </button>
        </div>

        {activeTab === 'overview' && (
          <>
            {/* System Health Indicators */}
            <div className="grid grid-cols-1 sm:grid-cols-3 gap-4">
              <div className="p-4 rounded-xl border border-[var(--border-primary)] bg-[var(--surface-elevated)] flex items-center gap-3">
                <Server size={20} className="text-emerald-500" />
                <div>
                  <p className="text-xs text-[var(--text-muted)]">Backend Architecture</p>
                  <p className="text-sm font-semibold text-[var(--text-primary)]">Spring Boot 3.3.2 (Active)</p>
                </div>
              </div>

              <div className="p-4 rounded-xl border border-[var(--border-primary)] bg-[var(--surface-elevated)] flex items-center gap-3">
                <Activity size={20} className="text-blue-500" />
                <div>
                  <p className="text-xs text-[var(--text-muted)]">Live Telemetry Broker</p>
                  <p className="text-sm font-semibold text-[var(--text-primary)]">STOMP / SockJS (Secured)</p>
                </div>
              </div>

              <div className="p-4 rounded-xl border border-[var(--border-primary)] bg-[var(--surface-elevated)] flex items-center gap-3">
                <CheckCircle2 size={20} className="text-purple-500" />
                <div>
                  <p className="text-xs text-[var(--text-muted)]">Operational Zone</p>
                  <p className="text-sm font-semibold text-[var(--text-primary)]">Shahbad Markanda, Haryana 136135</p>
                </div>
              </div>
            </div>

            {/* KPI Metrics Grid */}
            <div className="grid grid-cols-2 md:grid-cols-5 gap-4">
              <div className="p-5 rounded-2xl border border-[var(--border-primary)] bg-[var(--surface-elevated)] space-y-1 shadow-sm">
                <div className="w-8 h-8 rounded-lg bg-orange-100 dark:bg-orange-950/40 text-orange-600 flex items-center justify-center mb-2">
                  <Store size={18} />
                </div>
                <p className="text-xs text-[var(--text-muted)]">Total Restaurants</p>
                <p className="text-2xl font-bold text-[var(--text-primary)]">
                  {isLoading ? '...' : (data?.totalRestaurants ?? 0)}
                </p>
              </div>

              <div className="p-5 rounded-2xl border border-[var(--border-primary)] bg-[var(--surface-elevated)] space-y-1 shadow-sm">
                <div className="w-8 h-8 rounded-lg bg-blue-100 dark:bg-blue-950/40 text-blue-600 flex items-center justify-center mb-2">
                  <ShoppingBag size={18} />
                </div>
                <p className="text-xs text-[var(--text-muted)]">Total Orders</p>
                <p className="text-2xl font-bold text-[var(--text-primary)]">
                  {isLoading ? '...' : (data?.totalOrders ?? 0)}
                </p>
              </div>

              <div className="p-5 rounded-2xl border border-[var(--border-primary)] bg-[var(--surface-elevated)] space-y-1 shadow-sm">
                <div className="w-8 h-8 rounded-lg bg-emerald-100 dark:bg-emerald-950/40 text-emerald-600 flex items-center justify-center mb-2">
                  <Users size={18} />
                </div>
                <p className="text-xs text-[var(--text-muted)]">Total Users</p>
                <p className="text-2xl font-bold text-[var(--text-primary)]">
                  {isLoading ? '...' : (data?.totalUsers ?? 0)}
                </p>
              </div>

              <div className="p-5 rounded-2xl border border-[var(--border-primary)] bg-[var(--surface-elevated)] space-y-1 shadow-sm">
                <div className="w-8 h-8 rounded-lg bg-indigo-100 dark:bg-indigo-950/40 text-indigo-600 flex items-center justify-center mb-2">
                  <Bike size={18} />
                </div>
                <p className="text-xs text-[var(--text-muted)]">Delivery Partners</p>
                <p className="text-2xl font-bold text-[var(--text-primary)]">
                  {isLoading ? '...' : (data?.totalDeliveryPartners ?? 0)}
                </p>
              </div>

              <div className="p-5 rounded-2xl border border-[var(--border-primary)] bg-[var(--surface-elevated)] space-y-1 shadow-sm col-span-2 md:col-span-1">
                <div className="w-8 h-8 rounded-lg bg-pink-100 dark:bg-pink-950/40 text-pink-600 flex items-center justify-center mb-2">
                  <DollarSign size={18} />
                </div>
                <p className="text-xs text-[var(--text-muted)]">Platform GMV</p>
                <p className="text-2xl font-bold text-[var(--text-primary)]">
                  {isLoading ? '...' : `₹${formatMoney(data?.totalRevenue ?? 0)}`}
                </p>
              </div>
            </div>

            {/* Recent Platform Orders Table */}
            <div className="p-6 rounded-2xl border border-[var(--border-primary)] bg-[var(--surface-elevated)] space-y-4 shadow-sm">
              <div className="flex items-center justify-between">
                <div>
                  <h2 className="text-base font-bold text-[var(--text-primary)]">Recent Platform Orders</h2>
                  <p className="text-xs text-[var(--text-secondary)]">Latest transactions across all registered restaurants in Shahbad Markanda</p>
                </div>
                <Button
                  size="sm"
                  variant="ghost"
                  onClick={() => setActiveTab('orders')}
                  rightIcon={<ArrowRight size={14} />}
                >
                  View All Orders
                </Button>
              </div>

              {!data?.recentOrders || data.recentOrders.length === 0 ? (
                <EmptyState
                  icon={<ShoppingBag size={28} />}
                  title="No Orders Logged Yet"
                  description="Platform orders will populate in real-time as users complete checkouts."
                />
              ) : (
                <div className="overflow-x-auto">
                  <table className="w-full text-left border-collapse text-xs">
                    <thead>
                      <tr className="border-b border-[var(--border-secondary)] text-[var(--text-muted)]">
                        <th className="py-3 px-3 font-semibold">Order ID</th>
                        <th className="py-3 px-3 font-semibold">Customer</th>
                        <th className="py-3 px-3 font-semibold">Restaurant</th>
                        <th className="py-3 px-3 font-semibold">Amount</th>
                        <th className="py-3 px-3 font-semibold">Status</th>
                        <th className="py-3 px-3 font-semibold">Placed At</th>
                      </tr>
                    </thead>
                    <tbody className="divide-y divide-[var(--border-secondary)]">
                      {data.recentOrders.map(order => (
                        <tr key={order.id} className="hover:bg-[var(--surface-tertiary)]/50 transition-colors">
                          <td className="py-3 px-3 font-mono font-medium text-[var(--text-primary)]">
                            #{order.id.slice(0, 8).toUpperCase()}
                          </td>
                          <td className="py-3 px-3 text-[var(--text-primary)] font-medium">
                            {order.customerName}
                          </td>
                          <td className="py-3 px-3 text-[var(--text-secondary)]">
                            {order.restaurantName}
                          </td>
                          <td className="py-3 px-3 font-bold text-[var(--text-primary)]">
                            ₹{formatMoney(order.totalAmount)}
                          </td>
                          <td className="py-3 px-3">
                            {getStatusBadge(order.status)}
                          </td>
                          <td className="py-3 px-3 text-[var(--text-muted)]">
                            {new Date(order.placedAt).toLocaleString()}
                          </td>
                        </tr>
                      ))}
                    </tbody>
                  </table>
                </div>
              )}
            </div>
          </>
        )}

        {/* Tab 2: Orders Control */}
        {activeTab === 'orders' && (
          <div className="p-6 rounded-2xl border border-[var(--border-primary)] bg-[var(--surface-elevated)] space-y-4 shadow-sm">
            <div className="flex items-center justify-between">
              <div>
                <h2 className="text-base font-bold text-[var(--text-primary)]">Platform Order Lifecycle Management</h2>
                <p className="text-xs text-[var(--text-secondary)]">
                  Live supervision and status overrides for all customer orders in Shahbad Markanda
                </p>
              </div>
              <Badge variant="primary">{allOrders.length} Total Orders</Badge>
            </div>

            {isLoadingOrders ? (
              <div className="space-y-3 py-6">
                {[1, 2, 3, 4].map(i => (
                  <div key={i} className="h-16 rounded-xl bg-[var(--surface-secondary)] animate-pulse" />
                ))}
              </div>
            ) : allOrders.length === 0 ? (
              <EmptyState
                icon={<ShoppingBag size={28} />}
                title="No Orders Found"
                description="Orders will appear here when placed."
              />
            ) : (
              <div className="overflow-x-auto">
                <table className="w-full text-left border-collapse text-xs">
                  <thead>
                    <tr className="border-b border-[var(--border-secondary)] text-[var(--text-muted)]">
                      <th className="py-3 px-3 font-semibold">Order ID</th>
                      <th className="py-3 px-3 font-semibold">Customer</th>
                      <th className="py-3 px-3 font-semibold">Restaurant</th>
                      <th className="py-3 px-3 font-semibold">Items</th>
                      <th className="py-3 px-3 font-semibold">Amount</th>
                      <th className="py-3 px-3 font-semibold">Current Status</th>
                      <th className="py-3 px-3 font-semibold">Admin Status Action</th>
                    </tr>
                  </thead>
                  <tbody className="divide-y divide-[var(--border-secondary)]">
                    {allOrders.map(order => (
                      <tr key={order.id} className="hover:bg-[var(--surface-tertiary)]/50 transition-colors">
                        <td className="py-3 px-3 font-mono font-medium text-[var(--text-primary)]">
                          #{order.id.slice(0, 8).toUpperCase()}
                        </td>
                        <td className="py-3 px-3 text-[var(--text-primary)] font-medium">
                          {order.customerName}
                        </td>
                        <td className="py-3 px-3 text-[var(--text-secondary)]">
                          {order.restaurantName}
                        </td>
                        <td className="py-3 px-3 text-[var(--text-muted)]">
                          {order.totalItems} items
                        </td>
                        <td className="py-3 px-3 font-bold text-[var(--text-primary)]">
                          ₹{formatMoney(order.totalAmount)}
                        </td>
                        <td className="py-3 px-3">
                          {getStatusBadge(order.status)}
                        </td>
                        <td className="py-3 px-3">
                          <select
                            disabled={updatingOrderId === order.id}
                            value={order.status}
                            onChange={(e) => handleUpdateOrderStatus(order.id, e.target.value)}
                            className="text-xs px-2.5 py-1.5 rounded-lg border border-[var(--border-primary)] bg-[var(--surface-primary)] text-[var(--text-primary)] font-medium focus:outline-none focus:ring-1 focus:ring-primary-500"
                          >
                            {ORDER_STATUS_OPTIONS.map(opt => (
                              <option key={opt} value={opt}>
                                {opt}
                              </option>
                            ))}
                          </select>
                        </td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            )}
          </div>
        )}
      </div>
    </PageTransition>
  )
}
