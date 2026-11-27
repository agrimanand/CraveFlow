import { useEffect, useState, useCallback, useMemo } from 'react'
import { motion, AnimatePresence } from 'framer-motion'
import {
  LayoutDashboard,
  BellRing,
  CheckCircle,
  ChefHat,
  PackageCheck,
  Truck,
  CheckCheck,
  XCircle,
  Search,
  RefreshCw,
  Store,
  Clock,
  Phone,
  MapPin,
  IndianRupee,
  AlertTriangle,
  ChevronRight,
  Eye,
  X,
  CreditCard,
  Banknote,
  Check
} from 'lucide-react'
import { PageTransition } from '@/components/common'
import { Button, Badge, useToast } from '@/components/ui'
import { adminApi } from '@/api/admin'
import { useAuth } from '@/context/AuthContext'
import type {
  OrderResponseDto,
  RestaurantDashboardStatsDto,
  RestaurantSummaryDto
} from '@/types'
import { formatMoney } from '@/utils/pricing'

type DashboardSection =
  | 'overview'
  | 'incoming'
  | 'confirmed'
  | 'preparing'
  | 'ready'
  | 'out_for_delivery'
  | 'delivered'
  | 'cancelled'

const SECTION_CONFIG: {
  id: DashboardSection
  label: string
  icon: any
  status?: string
  badgeColor?: string
}[] = [
  { id: 'overview', label: 'Overview', icon: LayoutDashboard },
  { id: 'incoming', label: 'Incoming Orders', icon: BellRing, status: 'PLACED', badgeColor: 'bg-amber-500 text-white' },
  { id: 'confirmed', label: 'Accepted', icon: CheckCircle, status: 'CONFIRMED', badgeColor: 'bg-blue-500 text-white' },
  { id: 'preparing', label: 'Preparing', icon: ChefHat, status: 'PREPARING', badgeColor: 'bg-orange-500 text-white' },
  { id: 'ready', label: 'Ready for Pickup', icon: PackageCheck, status: 'READY_FOR_PICKUP', badgeColor: 'bg-purple-500 text-white' },
  { id: 'out_for_delivery', label: 'Out for Delivery', icon: Truck, status: 'OUT_FOR_DELIVERY', badgeColor: 'bg-indigo-500 text-white' },
  { id: 'delivered', label: 'Completed', icon: CheckCheck, status: 'DELIVERED', badgeColor: 'bg-emerald-500 text-white' },
  { id: 'cancelled', label: 'Cancelled / Rejected', icon: XCircle, status: 'CANCELLED', badgeColor: 'bg-rose-500 text-white' },
]

export function AdminDashboard() {
  const { user } = useAuth()
  const { toast } = useToast()

  const [activeSection, setActiveSection] = useState<DashboardSection>('overview')
  const [restaurants, setRestaurants] = useState<RestaurantSummaryDto[]>([])
  const [selectedRestaurantId, setSelectedRestaurantId] = useState<string>('')
  const [stats, setStats] = useState<RestaurantDashboardStatsDto | null>(null)
  const [orders, setOrders] = useState<OrderResponseDto[]>([])
  
  const [, setIsLoadingStats] = useState(true)
  const [isLoadingOrders, setIsLoadingOrders] = useState(false)
  const [isRefreshing, setIsRefreshing] = useState(false)
  const [actionLoadingId, setActionLoadingId] = useState<string | null>(null)
  
  // Search & Filter
  const [searchQuery, setSearchQuery] = useState('')
  const [autoPoll, setAutoPoll] = useState(true)
  
  // Selected Order for Modal
  const [selectedOrder, setSelectedOrder] = useState<OrderResponseDto | null>(null)

  // Confirmation Modal state
  const [confirmModal, setConfirmModal] = useState<{
    isOpen: boolean
    orderId: string
    action: 'reject' | 'collect_cod' | 'cancel'
    targetStatus?: string
    title: string
    description: string
    reason?: string
  }>({
    isOpen: false,
    orderId: '',
    action: 'reject',
    title: '',
    description: '',
  })

  const isSuperAdmin = user?.role === 'ADMIN' || user?.role === 'SUPER_ADMIN'

  // Load restaurants for switcher
  const loadRestaurants = useCallback(async () => {
    try {
      const res = await adminApi.getAccessibleRestaurants()
      setRestaurants(res)
      if (res.length > 0 && !selectedRestaurantId) {
        if (!isSuperAdmin) {
          setSelectedRestaurantId(res[0].id)
        }
      }
    } catch (err: any) {
      console.error('Failed to load accessible restaurants:', err)
    }
  }, [isSuperAdmin, selectedRestaurantId])

  useEffect(() => {
    loadRestaurants()
  }, [loadRestaurants])

  // Load metrics
  const loadStats = useCallback(async (showRefreshing = false) => {
    if (showRefreshing) setIsRefreshing(true)
    else setIsLoadingStats(true)
    try {
      const data = await adminApi.getDashboardStats(selectedRestaurantId || undefined)
      setStats(data)
    } catch (err: any) {
      console.error('Failed to load dashboard metrics:', err)
    } finally {
      setIsLoadingStats(false)
      setIsRefreshing(false)
    }
  }, [selectedRestaurantId])

  // Load orders for active section
  const loadOrders = useCallback(async () => {
    const currentConfig = SECTION_CONFIG.find((s) => s.id === activeSection)
    const targetStatus = currentConfig?.status

    setIsLoadingOrders(true)
    try {
      const res = await adminApi.getOrdersDetailed({
        restaurantId: selectedRestaurantId || undefined,
        status: targetStatus,
        query: searchQuery.trim() || undefined,
        page: 0,
        size: 50,
      })
      setOrders(res.content || [])
    } catch (err: any) {
      console.error('Failed to load detailed orders:', err)
      toast('error', 'Failed to load orders')
    } finally {
      setIsLoadingOrders(false)
    }
  }, [activeSection, selectedRestaurantId, searchQuery, toast])

  // Initial load & when switching restaurant or section
  useEffect(() => {
    loadStats()
  }, [loadStats])

  useEffect(() => {
    loadOrders()
  }, [loadOrders])

  // Live auto-polling every 5 seconds
  useEffect(() => {
    if (!autoPoll) return
    const timer = setInterval(() => {
      loadStats(false)
      loadOrders()
    }, 5000)
    return () => clearInterval(timer)
  }, [autoPoll, loadStats, loadOrders])

  // Status transition handler
  const handleTransitionStatus = async (orderId: string, nextStatus: string, notes?: string) => {
    setActionLoadingId(orderId)
    try {
      const updated = await adminApi.updateOrderStatus(orderId, nextStatus, notes)
      toast('success', `Order moved to ${nextStatus}`)
      
      // Update local state smoothly
      setOrders((prev) => prev.map((o) => (o.id === orderId ? updated : o)))
      if (selectedOrder?.id === orderId) {
        setSelectedOrder(updated)
      }
      loadStats(false)
      loadOrders()
    } catch (err: any) {
      console.error('Status transition failed:', err)
      toast('error', err?.response?.data?.message || 'Failed to update order status')
    } finally {
      setActionLoadingId(null)
    }
  }

  // Collect COD Payment
  const handleCollectCod = async (orderId: string) => {
    setActionLoadingId(orderId)
    try {
      await adminApi.collectCodPayment(orderId)
      toast('success', 'Cash payment marked as collected successfully!')
      loadStats(false)
      loadOrders()
      if (selectedOrder?.id === orderId) {
        setSelectedOrder((prev) => prev ? { ...prev, paymentStatus: 'SUCCESS' } : null)
      }
    } catch (err: any) {
      console.error('Collect COD failed:', err)
      toast('error', err?.response?.data?.message || 'Failed to mark COD as collected')
    } finally {
      setActionLoadingId(null)
      setConfirmModal((prev) => ({ ...prev, isOpen: false }))
    }
  }

  // Handle confirm modal execution
  const executeConfirmAction = async () => {
    if (!confirmModal.orderId) return
    if (confirmModal.action === 'reject' || confirmModal.action === 'cancel') {
      await handleTransitionStatus(confirmModal.orderId, 'CANCELLED', confirmModal.reason)
      setConfirmModal((prev) => ({ ...prev, isOpen: false }))
    } else if (confirmModal.action === 'collect_cod') {
      await handleCollectCod(confirmModal.orderId)
    }
  }

  // Filtered orders in-memory
  const filteredOrders = useMemo(() => {
    if (!searchQuery.trim()) return orders
    const q = searchQuery.toLowerCase().trim()
    return orders.filter(
      (o) =>
        o.id.toLowerCase().includes(q) ||
        o.customerName?.toLowerCase().includes(q) ||
        o.customerPhone?.includes(q) ||
        o.items?.some((i) => i.foodName?.toLowerCase().includes(q))
    )
  }, [orders, searchQuery])

  // Count helper for section badges
  const getBadgeCount = (sectionId: DashboardSection): number | null => {
    if (!stats) return null
    switch (sectionId) {
      case 'incoming':
        return stats.placedOrders
      case 'confirmed':
        return stats.confirmedOrders
      case 'preparing':
        return stats.preparingOrders
      case 'ready':
        return stats.readyForPickupOrders
      case 'out_for_delivery':
        return stats.outForDeliveryOrders
      case 'delivered':
        return stats.deliveredOrders
      case 'cancelled':
        return stats.cancelledOrders
      default:
        return null
    }
  }

  return (
    <PageTransition>
      <div className="min-h-screen bg-[var(--surface-secondary)] text-[var(--text-primary)]">
        {/* Top Management Header */}
        <header className="sticky top-16 z-30 bg-[var(--surface-primary)] border-b border-[var(--border-primary)] shadow-sm">
          <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 py-3.5 flex flex-col md:flex-row md:items-center justify-between gap-4">
            {/* Title & Live Status */}
            <div className="flex items-center gap-3">
              <div className="w-10 h-10 rounded-xl bg-primary-600 text-white flex items-center justify-center font-black shadow-md shadow-primary-500/20">
                <ChefHat size={22} />
              </div>
              <div>
                <div className="flex items-center gap-2">
                  <h1 className="text-lg font-bold tracking-tight text-[var(--text-primary)]">
                    Restaurant Operations Hub
                  </h1>
                  <span className="px-2 py-0.5 text-[10px] font-bold rounded-full bg-primary-100 text-primary-700 dark:bg-primary-950/60 dark:text-primary-400 border border-primary-200 dark:border-primary-800">
                    Shahbad Markanda
                  </span>
                </div>
                <p className="text-xs text-[var(--text-secondary)]">
                  {stats?.restaurantName || 'Active Store Portal'}
                </p>
              </div>
            </div>

            {/* Switcher & Live Controls */}
            <div className="flex flex-wrap items-center gap-2.5">
              {/* Restaurant Switcher */}
              <div className="relative flex items-center">
                <Store size={15} className="absolute left-3 text-[var(--text-muted)] pointer-events-none" />
                <select
                  value={selectedRestaurantId}
                  onChange={(e) => setSelectedRestaurantId(e.target.value)}
                  className="h-9 pl-8 pr-8 rounded-lg border border-[var(--border-primary)] bg-[var(--surface-elevated)] text-xs font-semibold text-[var(--text-primary)] focus:outline-none focus:ring-2 focus:ring-primary-500/20 cursor-pointer shadow-sm"
                >
                  {isSuperAdmin && <option value="">All Platform Stores</option>}
                  {restaurants.map((r) => (
                    <option key={r.id} value={r.id}>
                      {r.name} {r.isOpen ? '• OPEN' : '• CLOSED'}
                    </option>
                  ))}
                </select>
              </div>

              {/* Auto Poll Toggle */}
              <button
                type="button"
                onClick={() => setAutoPoll(!autoPoll)}
                className={`h-9 px-3 rounded-lg border text-xs font-semibold flex items-center gap-1.5 transition-all ${
                  autoPoll
                    ? 'border-emerald-300 bg-emerald-50 text-emerald-700 dark:bg-emerald-950/40 dark:border-emerald-800 dark:text-emerald-400'
                    : 'border-[var(--border-primary)] bg-[var(--surface-elevated)] text-[var(--text-muted)]'
                }`}
                title="Live polling automatically updates orders every 5 seconds"
              >
                <span
                  className={`w-2 h-2 rounded-full ${
                    autoPoll ? 'bg-emerald-500 animate-pulse' : 'bg-gray-400'
                  }`}
                />
                <span>Live Feed</span>
              </button>

              {/* Manual Refresh */}
              <Button
                variant="outline"
                size="sm"
                onClick={() => {
                  loadStats(true)
                  loadOrders()
                }}
                disabled={isRefreshing}
                leftIcon={<RefreshCw size={14} className={isRefreshing ? 'animate-spin' : ''} />}
              >
                Sync
              </Button>
            </div>
          </div>
        </header>

        {/* Dashboard Main Workspace */}
        <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 py-6">
          <div className="flex flex-col lg:flex-row gap-6">
            {/* Sidebar Navigation */}
            <aside className="w-full lg:w-64 flex-shrink-0">
              <nav className="sticky top-32 space-y-1.5 bg-[var(--surface-primary)] p-3 rounded-2xl border border-[var(--border-primary)] shadow-sm">
                <p className="px-3 pt-2 pb-1 text-[11px] font-bold uppercase tracking-wider text-[var(--text-muted)]">
                  Operations Workflow
                </p>

                {SECTION_CONFIG.map((section) => {
                  const Icon = section.icon
                  const isActive = activeSection === section.id
                  const count = getBadgeCount(section.id)

                  return (
                    <button
                      key={section.id}
                      onClick={() => setActiveSection(section.id)}
                      className={`w-full flex items-center justify-between px-3 py-2.5 rounded-xl text-xs font-semibold transition-all ${
                        isActive
                          ? 'bg-primary-500 text-white shadow-md shadow-primary-500/25'
                          : 'text-[var(--text-secondary)] hover:bg-[var(--surface-secondary)] hover:text-[var(--text-primary)]'
                      }`}
                    >
                      <div className="flex items-center gap-2.5">
                        <Icon size={16} />
                        <span>{section.label}</span>
                      </div>
                      {count !== null && count > 0 && (
                        <span
                          className={`px-2 py-0.5 rounded-full text-[10px] font-bold ${
                            isActive
                              ? 'bg-white text-primary-600'
                              : section.badgeColor || 'bg-primary-100 text-primary-700'
                          }`}
                        >
                          {count}
                        </span>
                      )}
                    </button>
                  )
                })}
              </nav>
            </aside>

            {/* Main Content Pane */}
            <main className="flex-1 min-w-0">
              {/* SECTION A: DASHBOARD OVERVIEW */}
              {activeSection === 'overview' && (
                <div className="space-y-6">
                  {/* Top Stats Cards */}
                  <div className="grid grid-cols-2 sm:grid-cols-4 gap-4">
                    <StatCard
                      title="Total Orders"
                      value={stats?.totalOrders ?? 0}
                      icon={PackageCheck}
                      color="primary"
                      onClick={() => setActiveSection('delivered')}
                    />
                    <StatCard
                      title="Today's Orders"
                      value={stats?.todayOrders ?? 0}
                      icon={Clock}
                      color="emerald"
                      onClick={() => setActiveSection('incoming')}
                    />
                    <StatCard
                      title="Total Revenue"
                      value={`₹${formatMoney(stats?.totalRevenue ?? 0)}`}
                      icon={IndianRupee}
                      color="indigo"
                    />
                    <StatCard
                      title="Action Needed"
                      value={(stats?.placedOrders ?? 0) + (stats?.preparingOrders ?? 0)}
                      icon={BellRing}
                      color="amber"
                      onClick={() => setActiveSection('incoming')}
                    />
                  </div>

                  {/* Operational Status Breakdown */}
                  <div className="p-5 rounded-2xl border border-[var(--border-primary)] bg-[var(--surface-primary)] shadow-sm space-y-4">
                    <div className="flex items-center justify-between">
                      <h2 className="text-sm font-bold text-[var(--text-primary)]">Live Pipeline Status</h2>
                      <span className="text-xs text-[var(--text-muted)]">Real-time status transitions</span>
                    </div>

                    <div className="grid grid-cols-2 sm:grid-cols-3 lg:grid-cols-6 gap-3">
                      <StatusPill
                        title="Incoming (Placed)"
                        count={stats?.placedOrders ?? 0}
                        color="amber"
                        onClick={() => setActiveSection('incoming')}
                      />
                      <StatusPill
                        title="Accepted"
                        count={stats?.confirmedOrders ?? 0}
                        color="blue"
                        onClick={() => setActiveSection('confirmed')}
                      />
                      <StatusPill
                        title="Preparing"
                        count={stats?.preparingOrders ?? 0}
                        color="orange"
                        onClick={() => setActiveSection('preparing')}
                      />
                      <StatusPill
                        title="Ready for Pickup"
                        count={stats?.readyForPickupOrders ?? 0}
                        color="purple"
                        onClick={() => setActiveSection('ready')}
                      />
                      <StatusPill
                        title="Out for Delivery"
                        count={stats?.outForDeliveryOrders ?? 0}
                        color="indigo"
                        onClick={() => setActiveSection('out_for_delivery')}
                      />
                      <StatusPill
                        title="Delivered"
                        count={stats?.deliveredOrders ?? 0}
                        color="emerald"
                        onClick={() => setActiveSection('delivered')}
                      />
                    </div>
                  </div>

                  {/* Incoming Orders Quick View */}
                  <div className="p-5 rounded-2xl border border-[var(--border-primary)] bg-[var(--surface-primary)] shadow-sm space-y-4">
                    <div className="flex items-center justify-between">
                      <div className="flex items-center gap-2">
                        <BellRing size={16} className="text-amber-500" />
                        <h2 className="text-sm font-bold text-[var(--text-primary)]">
                          Incoming Orders Awaiting Acceptance ({stats?.placedOrders ?? 0})
                        </h2>
                      </div>
                      <Button
                        variant="ghost"
                        size="sm"
                        onClick={() => setActiveSection('incoming')}
                        rightIcon={<ChevronRight size={14} />}
                      >
                        View Incoming Queue
                      </Button>
                    </div>

                    {orders.filter((o) => o.status === 'PLACED').length === 0 ? (
                      <div className="py-8 text-center text-xs text-[var(--text-muted)]">
                        No pending orders requiring acceptance at this time.
                      </div>
                    ) : (
                      <div className="space-y-3">
                        {orders
                          .filter((o) => o.status === 'PLACED')
                          .slice(0, 3)
                          .map((order) => (
                            <OrderCard
                              key={order.id}
                              order={order}
                              onViewDetails={() => setSelectedOrder(order)}
                              onAccept={() => handleTransitionStatus(order.id, 'CONFIRMED')}
                              onReject={() =>
                                setConfirmModal({
                                  isOpen: true,
                                  orderId: order.id,
                                  action: 'reject',
                                  title: 'Reject Incoming Order',
                                  description: `Are you sure you want to reject Order #${order.id.slice(0, 8).toUpperCase()}?`,
                                })
                              }
                              actionLoadingId={actionLoadingId}
                            />
                          ))}
                      </div>
                    )}
                  </div>
                </div>
              )}

              {/* SECTIONS B through H: ORDER LISTS */}
              {activeSection !== 'overview' && (
                <div className="space-y-4">
                  {/* Section Title & Search Bar */}
                  <div className="p-4 rounded-2xl border border-[var(--border-primary)] bg-[var(--surface-primary)] shadow-sm flex flex-col sm:flex-row items-center justify-between gap-3">
                    <div className="flex items-center gap-2">
                      <h2 className="text-base font-bold text-[var(--text-primary)]">
                        {SECTION_CONFIG.find((s) => s.id === activeSection)?.label}
                      </h2>
                      <span className="px-2 py-0.5 rounded-full text-xs font-bold bg-primary-100 text-primary-700 dark:bg-primary-950/50 dark:text-primary-400">
                        {filteredOrders.length} {filteredOrders.length === 1 ? 'order' : 'orders'}
                      </span>
                    </div>

                    {/* Search Field */}
                    <div className="relative w-full sm:w-64">
                      <Search
                        size={15}
                        className="absolute left-3 top-1/2 -translate-y-1/2 text-[var(--text-muted)]"
                      />
                      <input
                        type="text"
                        value={searchQuery}
                        onChange={(e) => setSearchQuery(e.target.value)}
                        placeholder="Search customer, phone, ID..."
                        className="w-full h-8 pl-8 pr-3 rounded-lg border border-[var(--border-primary)] bg-[var(--surface-secondary)] text-xs text-[var(--text-primary)] focus:outline-none focus:ring-2 focus:ring-primary-500/20"
                      />
                      {searchQuery && (
                        <button
                          onClick={() => setSearchQuery('')}
                          className="absolute right-2.5 top-1/2 -translate-y-1/2 text-[var(--text-muted)] hover:text-[var(--text-primary)]"
                        >
                          <X size={13} />
                        </button>
                      )}
                    </div>
                  </div>

                  {/* Orders Content */}
                  {isLoadingOrders && orders.length === 0 ? (
                    <div className="p-8 text-center text-xs text-[var(--text-muted)] animate-pulse">
                      Loading orders...
                    </div>
                  ) : filteredOrders.length === 0 ? (
                    <div className="p-12 text-center bg-[var(--surface-primary)] rounded-2xl border border-[var(--border-primary)]">
                      <PackageCheck size={36} className="mx-auto text-[var(--text-muted)] mb-3 opacity-60" />
                      <h3 className="text-sm font-bold text-[var(--text-primary)] mb-1">
                        No orders in this stage
                      </h3>
                      <p className="text-xs text-[var(--text-muted)]">
                        {searchQuery
                          ? `No orders matching query "${searchQuery}"`
                          : 'There are currently no orders in this workflow queue.'}
                      </p>
                    </div>
                  ) : (
                    <div className="space-y-3">
                      {filteredOrders.map((order) => (
                        <OrderCard
                          key={order.id}
                          order={order}
                          onViewDetails={() => setSelectedOrder(order)}
                          onAccept={() => handleTransitionStatus(order.id, 'CONFIRMED')}
                          onReject={() =>
                            setConfirmModal({
                              isOpen: true,
                              orderId: order.id,
                              action: 'reject',
                              title: 'Reject Incoming Order',
                              description: `Are you sure you want to reject Order #${order.id.slice(0, 8).toUpperCase()}?`,
                            })
                          }
                          onStartPreparing={() => handleTransitionStatus(order.id, 'PREPARING')}
                          onMarkReady={() => handleTransitionStatus(order.id, 'READY_FOR_PICKUP')}
                          onDispatch={() => handleTransitionStatus(order.id, 'OUT_FOR_DELIVERY')}
                          onMarkDelivered={() => handleTransitionStatus(order.id, 'DELIVERED')}
                          onCollectCod={() =>
                            setConfirmModal({
                              isOpen: true,
                              orderId: order.id,
                              action: 'collect_cod',
                              title: 'Confirm Cash Payment Collection',
                              description: `Confirm receipt of ₹${formatMoney(order.totalAmount)} in cash for Order #${order.id.slice(0, 8).toUpperCase()}?`,
                            })
                          }
                          actionLoadingId={actionLoadingId}
                        />
                      ))}
                    </div>
                  )}
                </div>
              )}
            </main>
          </div>
        </div>

        {/* ORDER DETAILS MODAL / DRAWER */}
        <AnimatePresence>
          {selectedOrder && (
            <div className="fixed inset-0 z-50 flex items-center justify-center p-4 bg-black/50 backdrop-blur-sm">
              <motion.div
                initial={{ opacity: 0, scale: 0.95, y: 10 }}
                animate={{ opacity: 1, scale: 1, y: 0 }}
                exit={{ opacity: 0, scale: 0.95, y: 10 }}
                className="bg-[var(--surface-primary)] border border-[var(--border-primary)] rounded-2xl w-full max-w-2xl max-h-[90vh] overflow-y-auto shadow-2xl p-6 space-y-6"
              >
                {/* Modal Header */}
                <div className="flex items-center justify-between pb-4 border-b border-[var(--border-primary)]">
                  <div>
                    <span className="text-[10px] font-bold uppercase tracking-wider text-[var(--text-muted)]">
                      Order Breakdown
                    </span>
                    <h3 className="text-lg font-bold font-mono text-[var(--text-primary)]">
                      #{selectedOrder.id.slice(0, 8).toUpperCase()}
                    </h3>
                  </div>
                  <div className="flex items-center gap-2">
                    <Badge variant={getStatusBadgeVariant(selectedOrder.status)}>
                      {selectedOrder.status}
                    </Badge>
                    <button
                      onClick={() => setSelectedOrder(null)}
                      className="p-1.5 rounded-lg text-[var(--text-muted)] hover:bg-[var(--surface-secondary)] hover:text-[var(--text-primary)]"
                    >
                      <X size={18} />
                    </button>
                  </div>
                </div>

                {/* Customer & Delivery Information */}
                <div className="grid grid-cols-1 sm:grid-cols-2 gap-4 p-4 rounded-xl bg-[var(--surface-secondary)] border border-[var(--border-secondary)] text-xs">
                  <div className="space-y-1">
                    <p className="font-bold text-[var(--text-primary)]">Customer Details</p>
                    <p className="font-medium text-[var(--text-secondary)]">{selectedOrder.customerName}</p>
                    <p className="flex items-center gap-1.5 text-[var(--text-muted)]">
                      <Phone size={12} />
                      <a href={`tel:${selectedOrder.customerPhone}`} className="hover:underline font-mono">
                        {selectedOrder.customerPhone}
                      </a>
                    </p>
                    <p className="text-[var(--text-muted)]">{selectedOrder.customerEmail}</p>
                  </div>

                  <div className="space-y-1">
                    <p className="font-bold text-[var(--text-primary)]">Delivery Location</p>
                    <p className="text-[var(--text-secondary)] flex items-start gap-1">
                      <MapPin size={13} className="text-primary-500 mt-0.5 flex-shrink-0" />
                      <span>{selectedOrder.deliveryAddress}</span>
                    </p>
                    {selectedOrder.specialInstructions && (
                      <p className="text-[11px] text-amber-600 dark:text-amber-400 italic pt-1">
                        Instruction: "{selectedOrder.specialInstructions}"
                      </p>
                    )}
                  </div>
                </div>

                {/* Payment Info */}
                <div className="p-3.5 rounded-xl border border-[var(--border-secondary)] bg-[var(--surface-secondary)] flex items-center justify-between text-xs">
                  <div className="flex items-center gap-2">
                    {selectedOrder.paymentMethod === 'CASH_ON_DELIVERY' ? (
                      <Banknote size={16} className="text-amber-600" />
                    ) : (
                      <CreditCard size={16} className="text-primary-600" />
                    )}
                    <div>
                      <p className="font-bold text-[var(--text-primary)]">
                        {selectedOrder.paymentMethod === 'CASH_ON_DELIVERY' ? 'Cash on Delivery' : 'Online / UPI'}
                      </p>
                      <p className="text-[10px] text-[var(--text-muted)]">
                        Ref: {selectedOrder.transactionReference || 'N/A'}
                      </p>
                    </div>
                  </div>
                  <div>
                    <span
                      className={`px-2 py-0.5 rounded text-[10px] font-bold ${
                        selectedOrder.paymentStatus === 'SUCCESS'
                          ? 'bg-emerald-100 text-emerald-800 dark:bg-emerald-950 dark:text-emerald-300'
                          : 'bg-amber-100 text-amber-800 dark:bg-amber-950 dark:text-amber-300'
                      }`}
                    >
                      {selectedOrder.paymentStatus === 'SUCCESS' ? 'PAID' : 'COLLECTION PENDING'}
                    </span>
                  </div>
                </div>

                {/* Ordered Items List */}
                <div className="space-y-2">
                  <p className="text-xs font-bold uppercase tracking-wider text-[var(--text-muted)]">
                    Items ({selectedOrder.items?.length || 0})
                  </p>
                  <div className="divide-y divide-[var(--border-secondary)] border border-[var(--border-secondary)] rounded-xl overflow-hidden">
                    {selectedOrder.items?.map((item) => (
                      <div
                        key={item.id}
                        className="p-3 flex items-center justify-between text-xs bg-[var(--surface-primary)]"
                      >
                        <div className="flex items-center gap-2.5">
                          <span className="font-bold text-primary-600 dark:text-primary-400">
                            {item.quantity}x
                          </span>
                          <span className="font-medium text-[var(--text-primary)]">{item.foodName}</span>
                        </div>
                        <span className="font-bold text-[var(--text-primary)]">
                          ₹{formatMoney(item.totalPrice)}
                        </span>
                      </div>
                    ))}
                  </div>
                </div>

                {/* Bill Breakdown */}
                <div className="space-y-1.5 text-xs text-[var(--text-secondary)] p-3 rounded-xl bg-[var(--surface-secondary)] border border-[var(--border-secondary)]">
                  <div className="flex justify-between">
                    <span>Subtotal</span>
                    <span>₹{formatMoney(selectedOrder.subtotal)}</span>
                  </div>
                  <div className="flex justify-between">
                    <span>Delivery Fee</span>
                    <span>₹{formatMoney(selectedOrder.deliveryFee)}</span>
                  </div>
                  <div className="flex justify-between">
                    <span>Tax & Charges</span>
                    <span>₹{formatMoney(selectedOrder.tax)}</span>
                  </div>
                  {selectedOrder.discount > 0 && (
                    <div className="flex justify-between text-emerald-600 font-semibold">
                      <span>Promo Discount</span>
                      <span>-₹{formatMoney(selectedOrder.discount)}</span>
                    </div>
                  )}
                  <div className="flex justify-between text-sm font-bold text-[var(--text-primary)] pt-2 border-t border-[var(--border-primary)]">
                    <span>Total Amount</span>
                    <span className="text-primary-600 dark:text-primary-400">
                      ₹{formatMoney(selectedOrder.totalAmount)}
                    </span>
                  </div>
                </div>

                {/* Timestamps */}
                <div className="text-[11px] text-[var(--text-muted)] space-y-1">
                  <p>Placed: {new Date(selectedOrder.placedAt).toLocaleString()}</p>
                  {selectedOrder.confirmedAt && <p>Confirmed: {new Date(selectedOrder.confirmedAt).toLocaleString()}</p>}
                  {selectedOrder.preparingAt && <p>Preparing: {new Date(selectedOrder.preparingAt).toLocaleString()}</p>}
                  {selectedOrder.readyForPickupAt && <p>Ready: {new Date(selectedOrder.readyForPickupAt).toLocaleString()}</p>}
                  {selectedOrder.dispatchedAt && <p>Dispatched: {new Date(selectedOrder.dispatchedAt).toLocaleString()}</p>}
                  {selectedOrder.deliveredAt && <p>Delivered: {new Date(selectedOrder.deliveredAt).toLocaleString()}</p>}
                  {selectedOrder.cancelledAt && <p>Cancelled: {new Date(selectedOrder.cancelledAt).toLocaleString()}</p>}
                </div>

                {/* Contextual Actions inside modal */}
                <div className="flex flex-wrap items-center justify-end gap-2 pt-2 border-t border-[var(--border-primary)]">
                  <Button variant="outline" size="sm" onClick={() => setSelectedOrder(null)}>
                    Close
                  </Button>
                  
                  {selectedOrder.status === 'PLACED' && (
                    <>
                      <Button
                        variant="outline"
                        size="sm"
                        onClick={() => {
                          const o = selectedOrder
                          setSelectedOrder(null)
                          setConfirmModal({
                            isOpen: true,
                            orderId: o.id,
                            action: 'reject',
                            title: 'Reject Order',
                            description: `Reject Order #${o.id.slice(0, 8).toUpperCase()}?`,
                          })
                        }}
                        className="text-rose-600 border-rose-300 hover:bg-rose-50"
                      >
                        Reject
                      </Button>
                      <Button
                        variant="primary"
                        size="sm"
                        onClick={() => handleTransitionStatus(selectedOrder.id, 'CONFIRMED')}
                        disabled={actionLoadingId === selectedOrder.id}
                      >
                        Accept Order
                      </Button>
                    </>
                  )}

                  {selectedOrder.status === 'CONFIRMED' && (
                    <Button
                      variant="primary"
                      size="sm"
                      onClick={() => handleTransitionStatus(selectedOrder.id, 'PREPARING')}
                      disabled={actionLoadingId === selectedOrder.id}
                    >
                      Start Preparing
                    </Button>
                  )}

                  {selectedOrder.status === 'PREPARING' && (
                    <Button
                      variant="primary"
                      size="sm"
                      onClick={() => handleTransitionStatus(selectedOrder.id, 'READY_FOR_PICKUP')}
                      disabled={actionLoadingId === selectedOrder.id}
                    >
                      Mark Ready for Pickup
                    </Button>
                  )}

                  {selectedOrder.status === 'READY_FOR_PICKUP' && (
                    <Button
                      variant="primary"
                      size="sm"
                      onClick={() => handleTransitionStatus(selectedOrder.id, 'OUT_FOR_DELIVERY')}
                      disabled={actionLoadingId === selectedOrder.id}
                    >
                      Dispatch (Out for Delivery)
                    </Button>
                  )}

                  {selectedOrder.status === 'OUT_FOR_DELIVERY' && (
                    <Button
                      variant="primary"
                      size="sm"
                      onClick={() => handleTransitionStatus(selectedOrder.id, 'DELIVERED')}
                      disabled={actionLoadingId === selectedOrder.id}
                    >
                      Mark Delivered
                    </Button>
                  )}

                  {selectedOrder.paymentMethod === 'CASH_ON_DELIVERY' &&
                    selectedOrder.paymentStatus !== 'SUCCESS' && (
                      <Button
                        variant="outline"
                        size="sm"
                        onClick={() => handleCollectCod(selectedOrder.id)}
                        disabled={actionLoadingId === selectedOrder.id}
                        className="text-emerald-600 border-emerald-300 hover:bg-emerald-50"
                      >
                        Mark Cash Collected
                      </Button>
                    )}
                </div>
              </motion.div>
            </div>
          )}
        </AnimatePresence>

        {/* CONFIRMATION MODAL */}
        <AnimatePresence>
          {confirmModal.isOpen && (
            <div className="fixed inset-0 z-50 flex items-center justify-center p-4 bg-black/50 backdrop-blur-sm">
              <motion.div
                initial={{ opacity: 0, scale: 0.95 }}
                animate={{ opacity: 1, scale: 1 }}
                exit={{ opacity: 0, scale: 0.95 }}
                className="bg-[var(--surface-primary)] border border-[var(--border-primary)] rounded-2xl w-full max-w-md p-6 space-y-4 shadow-2xl"
              >
                <div className="flex items-center gap-3">
                  <div
                    className={`w-10 h-10 rounded-xl flex items-center justify-center font-bold ${
                      confirmModal.action === 'collect_cod'
                        ? 'bg-emerald-100 text-emerald-600'
                        : 'bg-rose-100 text-rose-600'
                    }`}
                  >
                    {confirmModal.action === 'collect_cod' ? (
                      <Banknote size={20} />
                    ) : (
                      <AlertTriangle size={20} />
                    )}
                  </div>
                  <div>
                    <h3 className="text-base font-bold text-[var(--text-primary)]">
                      {confirmModal.title}
                    </h3>
                    <p className="text-xs text-[var(--text-muted)]">
                      {confirmModal.action === 'collect_cod'
                        ? 'Payment Reconciliation'
                        : 'Action cannot be undone'}
                    </p>
                  </div>
                </div>

                <p className="text-xs text-[var(--text-secondary)]">{confirmModal.description}</p>

                {confirmModal.action === 'reject' && (
                  <div>
                    <label className="block text-[11px] font-bold text-[var(--text-secondary)] mb-1">
                      Reason for Rejection (Optional)
                    </label>
                    <input
                      type="text"
                      placeholder="e.g. Kitchen overloaded, item out of stock"
                      value={confirmModal.reason || ''}
                      onChange={(e) =>
                        setConfirmModal((prev) => ({ ...prev, reason: e.target.value }))
                      }
                      className="w-full h-8 px-3 rounded-lg border border-[var(--border-primary)] bg-[var(--surface-secondary)] text-xs text-[var(--text-primary)] focus:outline-none focus:ring-2 focus:ring-rose-500/20"
                    />
                  </div>
                )}

                <div className="flex items-center justify-end gap-2 pt-2 border-t border-[var(--border-primary)]">
                  <Button
                    variant="outline"
                    size="sm"
                    onClick={() => setConfirmModal((prev) => ({ ...prev, isOpen: false }))}
                  >
                    Cancel
                  </Button>
                  <Button
                    variant="primary"
                    size="sm"
                    onClick={executeConfirmAction}
                    className={
                      confirmModal.action === 'reject'
                        ? 'bg-rose-600 hover:bg-rose-700 text-white border-transparent'
                        : 'bg-emerald-600 hover:bg-emerald-700 text-white border-transparent'
                    }
                  >
                    {confirmModal.action === 'collect_cod' ? 'Confirm Collection' : 'Confirm Rejection'}
                  </Button>
                </div>
              </motion.div>
            </div>
          )}
        </AnimatePresence>
      </div>
    </PageTransition>
  )
}

// Subcomponent: StatCard
function StatCard({
  title,
  value,
  icon: Icon,
  color,
  onClick
}: {
  title: string
  value: number | string
  icon: any
  color: 'primary' | 'emerald' | 'indigo' | 'amber'
  onClick?: () => void
}) {
  const colorMap = {
    primary: 'bg-primary-50 text-primary-600 dark:bg-primary-950/40 dark:text-primary-400',
    emerald: 'bg-emerald-50 text-emerald-600 dark:bg-emerald-950/40 dark:text-emerald-400',
    indigo: 'bg-indigo-50 text-indigo-600 dark:bg-indigo-950/40 dark:text-indigo-400',
    amber: 'bg-amber-50 text-amber-600 dark:bg-amber-950/40 dark:text-amber-400',
  }

  return (
    <div
      onClick={onClick}
      className={`p-4 rounded-2xl border border-[var(--border-primary)] bg-[var(--surface-primary)] shadow-sm flex items-center justify-between gap-3 transition-all ${
        onClick ? 'cursor-pointer hover:border-primary-400 hover:shadow-md' : ''
      }`}
    >
      <div>
        <p className="text-[11px] font-semibold text-[var(--text-muted)]">{title}</p>
        <p className="text-xl font-bold tracking-tight text-[var(--text-primary)] mt-0.5">
          {value}
        </p>
      </div>
      <div className={`w-10 h-10 rounded-xl flex items-center justify-center flex-shrink-0 ${colorMap[color]}`}>
        <Icon size={20} />
      </div>
    </div>
  )
}

// Subcomponent: StatusPill
function StatusPill({
  title,
  count,
  color,
  onClick
}: {
  title: string
  count: number
  color: 'amber' | 'blue' | 'orange' | 'purple' | 'indigo' | 'emerald'
  onClick: () => void
}) {
  const colorMap = {
    amber: 'border-amber-200 bg-amber-50/50 text-amber-900 dark:bg-amber-950/20 dark:border-amber-900 dark:text-amber-300',
    blue: 'border-blue-200 bg-blue-50/50 text-blue-900 dark:bg-blue-950/20 dark:border-blue-900 dark:text-blue-300',
    orange: 'border-orange-200 bg-orange-50/50 text-orange-900 dark:bg-orange-950/20 dark:border-orange-900 dark:text-orange-300',
    purple: 'border-purple-200 bg-purple-50/50 text-purple-900 dark:bg-purple-950/20 dark:border-purple-900 dark:text-purple-300',
    indigo: 'border-indigo-200 bg-indigo-50/50 text-indigo-900 dark:bg-indigo-950/20 dark:border-indigo-900 dark:text-indigo-300',
    emerald: 'border-emerald-200 bg-emerald-50/50 text-emerald-900 dark:bg-emerald-950/20 dark:border-emerald-900 dark:text-emerald-300',
  }

  return (
    <div
      onClick={onClick}
      className={`p-3 rounded-xl border flex flex-col justify-between cursor-pointer hover:shadow-md transition-all ${colorMap[color]}`}
    >
      <span className="text-[11px] font-semibold">{title}</span>
      <span className="text-lg font-bold mt-1">{count}</span>
    </div>
  )
}

// Subcomponent: OrderCard
function OrderCard({
  order,
  onViewDetails,
  onAccept,
  onReject,
  onStartPreparing,
  onMarkReady,
  onDispatch,
  onMarkDelivered,
  onCollectCod,
  actionLoadingId
}: {
  order: OrderResponseDto
  onViewDetails: () => void
  onAccept?: () => void
  onReject?: () => void
  onStartPreparing?: () => void
  onMarkReady?: () => void
  onDispatch?: () => void
  onMarkDelivered?: () => void
  onCollectCod?: () => void
  actionLoadingId: string | null
}) {
  const isBusy = actionLoadingId === order.id

  return (
    <div className="p-4 sm:p-5 rounded-2xl border border-[var(--border-primary)] bg-[var(--surface-primary)] shadow-sm hover:border-[var(--border-secondary)] transition-all space-y-4">
      {/* Header Row */}
      <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-2 pb-3 border-b border-[var(--border-secondary)]">
        <div className="flex items-center gap-3">
          <span className="text-xs font-mono font-bold text-[var(--text-primary)]">
            #{order.id.slice(0, 8).toUpperCase()}
          </span>
          <Badge variant={getStatusBadgeVariant(order.status)}>{order.status}</Badge>
          <span className="text-[11px] text-[var(--text-muted)] flex items-center gap-1">
            <Clock size={12} />
            {new Date(order.placedAt).toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' })}
          </span>
        </div>

        <div className="flex items-center gap-2">
          {order.paymentMethod === 'CASH_ON_DELIVERY' ? (
            <span className="px-2 py-0.5 rounded text-[10px] font-bold bg-amber-100 text-amber-800 dark:bg-amber-950/60 dark:text-amber-300 border border-amber-200 dark:border-amber-800">
              COD {order.paymentStatus === 'SUCCESS' ? '• PAID' : '• PENDING'}
            </span>
          ) : (
            <span className="px-2 py-0.5 rounded text-[10px] font-bold bg-emerald-100 text-emerald-800 dark:bg-emerald-950/60 dark:text-emerald-300 border border-emerald-200 dark:border-emerald-800">
              PAID ONLINE (UPI/RZP)
            </span>
          )}
          <span className="text-xs font-bold text-primary-600 dark:text-primary-400">
            ₹{formatMoney(order.totalAmount)}
          </span>
        </div>
      </div>

      {/* Body: Customer Details & Ordered Items */}
      <div className="grid grid-cols-1 md:grid-cols-2 gap-3 text-xs">
        {/* Customer & Address */}
        <div className="space-y-1">
          <p className="font-bold text-[var(--text-primary)]">{order.customerName}</p>
          <p className="text-[var(--text-secondary)] flex items-center gap-1.5 font-mono">
            <Phone size={12} className="text-[var(--text-muted)]" />
            <a href={`tel:${order.customerPhone}`} className="hover:underline">
              {order.customerPhone}
            </a>
          </p>
          <p className="text-[var(--text-muted)] flex items-start gap-1 line-clamp-2">
            <MapPin size={12} className="text-primary-500 mt-0.5 flex-shrink-0" />
            <span>{order.deliveryAddress}</span>
          </p>
          {order.specialInstructions && (
            <p className="text-[11px] text-amber-600 dark:text-amber-400 italic pt-0.5">
              Note: "{order.specialInstructions}"
            </p>
          )}
        </div>

        {/* Ordered Items summary */}
        <div className="space-y-1 bg-[var(--surface-secondary)] p-3 rounded-xl border border-[var(--border-secondary)]">
          <p className="font-bold text-[var(--text-primary)] text-[11px] uppercase tracking-wider">
            Items ({order.items?.length || 0})
          </p>
          <div className="space-y-1 max-h-24 overflow-y-auto">
            {order.items?.map((item) => (
              <div key={item.id} className="flex justify-between items-center text-[11px]">
                <span className="truncate pr-2">
                  <span className="font-bold text-primary-600 dark:text-primary-400">{item.quantity}x</span>{' '}
                  {item.foodName}
                </span>
                <span className="font-medium text-[var(--text-muted)] flex-shrink-0">
                  ₹{formatMoney(item.totalPrice)}
                </span>
              </div>
            ))}
          </div>
        </div>
      </div>

      {/* Actions Row */}
      <div className="flex flex-wrap items-center justify-between gap-2 pt-2 border-t border-[var(--border-secondary)]">
        <Button
          variant="ghost"
          size="sm"
          onClick={onViewDetails}
          leftIcon={<Eye size={13} />}
          className="text-xs"
        >
          View Full Details
        </Button>

        <div className="flex items-center gap-2">
          {/* Section B: Incoming (PLACED) */}
          {order.status === 'PLACED' && (
            <>
              {onReject && (
                <Button
                  variant="outline"
                  size="sm"
                  onClick={onReject}
                  disabled={isBusy}
                  className="text-rose-600 border-rose-300 hover:bg-rose-50 dark:hover:bg-rose-950/30"
                >
                  Reject Order
                </Button>
              )}
              {onAccept && (
                <Button
                  variant="primary"
                  size="sm"
                  onClick={onAccept}
                  disabled={isBusy}
                  isLoading={isBusy}
                  leftIcon={<Check size={14} />}
                >
                  Accept Order
                </Button>
              )}
            </>
          )}

          {/* Section C: Accepted (CONFIRMED) */}
          {order.status === 'CONFIRMED' && onStartPreparing && (
            <Button
              variant="primary"
              size="sm"
              onClick={onStartPreparing}
              disabled={isBusy}
              isLoading={isBusy}
              leftIcon={<ChefHat size={14} />}
            >
              Start Preparing
            </Button>
          )}

          {/* Section D: Preparing (PREPARING) */}
          {order.status === 'PREPARING' && onMarkReady && (
            <Button
              variant="primary"
              size="sm"
              onClick={onMarkReady}
              disabled={isBusy}
              isLoading={isBusy}
              leftIcon={<PackageCheck size={14} />}
            >
              Mark Ready for Pickup
            </Button>
          )}

          {/* Section E: Ready for Pickup (READY_FOR_PICKUP) */}
          {order.status === 'READY_FOR_PICKUP' && onDispatch && (
            <Button
              variant="primary"
              size="sm"
              onClick={onDispatch}
              disabled={isBusy}
              isLoading={isBusy}
              leftIcon={<Truck size={14} />}
            >
              Dispatch (Out for Delivery)
            </Button>
          )}

          {/* Section F: Out for Delivery (OUT_FOR_DELIVERY) */}
          {order.status === 'OUT_FOR_DELIVERY' && onMarkDelivered && (
            <Button
              variant="primary"
              size="sm"
              onClick={onMarkDelivered}
              disabled={isBusy}
              isLoading={isBusy}
              leftIcon={<CheckCheck size={14} />}
            >
              Mark Delivered
            </Button>
          )}

          {/* COD Payment Collection (Available in Out for Delivery and Delivered) */}
          {order.paymentMethod === 'CASH_ON_DELIVERY' &&
            order.paymentStatus !== 'SUCCESS' &&
            onCollectCod && (
              <Button
                variant="outline"
                size="sm"
                onClick={onCollectCod}
                disabled={isBusy}
                leftIcon={<Banknote size={14} />}
                className="text-emerald-600 border-emerald-300 hover:bg-emerald-50 dark:hover:bg-emerald-950/30"
              >
                Mark Cash Collected
              </Button>
            )}
        </div>
      </div>
    </div>
  )
}

function getStatusBadgeVariant(status: string): any {
  switch (status) {
    case 'PLACED':
      return 'warning'
    case 'CONFIRMED':
      return 'info'
    case 'PREPARING':
      return 'primary'
    case 'READY_FOR_PICKUP':
      return 'secondary'
    case 'OUT_FOR_DELIVERY':
      return 'info'
    case 'DELIVERED':
      return 'success'
    case 'CANCELLED':
      return 'error'
    default:
      return 'default'
  }
}
