import { useEffect, useState, useCallback } from 'react'
import { ChefHat, RefreshCw, Power, Clock, ShoppingBag, UtensilsCrossed } from 'lucide-react'
import { PageTransition, EmptyState } from '@/components/common'
import { Button, Badge, useToast } from '@/components/ui'
import { restaurantApi } from '@/api/restaurants'
import { deliveryApi } from '@/api/delivery'
import type { RestaurantDetailResponse, MenuResponse, OrderSummaryResponseDto } from '@/types'
import { formatMoney } from '@/utils/pricing'

export function RestaurantDashboard() {
  const { toast } = useToast()

  const [restaurant, setRestaurant] = useState<RestaurantDetailResponse | null>(null)
  const [orders, setOrders] = useState<OrderSummaryResponseDto[]>([])
  const [menu, setMenu] = useState<MenuResponse | null>(null)
  const [activeTab, setActiveTab] = useState<'orders' | 'menu'>('orders')
  const [statusFilter, setStatusFilter] = useState<string>('ALL')
  const [isLoading, setIsLoading] = useState(true)
  const [isRefreshing, setIsRefreshing] = useState(false)
  const [actionLoadingId, setActionLoadingId] = useState<string | null>(null)

  const loadData = useCallback(async (showRefreshing = false) => {
    if (showRefreshing) setIsRefreshing(true)
    else setIsLoading(true)

    try {
      const restData = await restaurantApi.getMyRestaurant()
      setRestaurant(restData)

      if (restData?.id) {
        const [ordersData, menuData] = await Promise.allSettled([
          restaurantApi.getRestaurantOrders(restData.id, 0, 50),
          restaurantApi.getRestaurantMenu(restData.id)
        ])

        if (ordersData.status === 'fulfilled' && ordersData.value?.content) {
          setOrders(ordersData.value.content)
        }
        if (menuData.status === 'fulfilled') {
          setMenu(menuData.value)
        }
      }
    } catch (err: any) {
      console.error('Failed to load restaurant dashboard data:', err)
      toast('error', err?.response?.data?.message || 'Failed to load restaurant data')
    } finally {
      setIsLoading(false)
      setIsRefreshing(false)
    }
  }, [toast])

  useEffect(() => {
    loadData()
  }, [loadData])

  const handleToggleOpen = async () => {
    if (!restaurant) return
    try {
      const newStatus = !restaurant.isOpen
      const updated = await restaurantApi.toggleRestaurantOpenStatus(restaurant.id, newStatus)
      setRestaurant(updated)
      toast('success', `Restaurant is now ${newStatus ? 'OPEN' : 'CLOSED'}`)
    } catch (err: any) {
      toast('error', 'Failed to toggle open status')
    }
  }

  const handleUpdateOrderStatus = async (orderId: string, nextStatus: string) => {
    setActionLoadingId(orderId)
    try {
      await deliveryApi.updateOrderStatus(orderId, nextStatus)
      toast('success', `Order transitioned to ${nextStatus}`)
      await loadData(true)
    } catch (err: any) {
      toast('error', err?.response?.data?.message || 'Failed to update order status')
    } finally {
      setActionLoadingId(null)
    }
  }

  const handleToggleItemAvailability = async (itemId: string, currentAvailable: boolean) => {
    if (!restaurant) return
    try {
      const newAvailable = !currentAvailable
      await restaurantApi.toggleItemAvailability(restaurant.id, itemId, newAvailable)
      toast('success', `Item marked ${newAvailable ? 'In Stock' : 'Out of Stock'}`)
      
      // Update local state smoothly
      if (menu) {
        setMenu({
          ...menu,
          categories: menu.categories.map(cat => ({
            ...cat,
            items: cat.items.map(item => item.id === itemId ? { ...item, isAvailable: newAvailable } : item)
          }))
        })
      }
    } catch (err: any) {
      toast('error', 'Failed to update item availability')
    }
  }

  const filteredOrders = orders.filter(o => {
    if (statusFilter === 'ALL') return true
    if (statusFilter === 'ACTIVE') return ['PLACED', 'CONFIRMED', 'PREPARING', 'READY_FOR_PICKUP'].includes(o.status)
    if (statusFilter === 'COMPLETED') return o.status === 'DELIVERED'
    if (statusFilter === 'CANCELLED') return o.status === 'CANCELLED'
    return o.status === statusFilter
  })

  const getStatusBadge = (status: string) => {
    switch (status) {
      case 'PLACED': return <Badge variant="warning">New Order</Badge>
      case 'CONFIRMED': return <Badge variant="info">Confirmed</Badge>
      case 'PREPARING': return <Badge variant="primary">Preparing</Badge>
      case 'READY_FOR_PICKUP': return <Badge variant="default">Ready for Pickup</Badge>
      case 'PICKED_UP': return <Badge variant="info">Picked Up</Badge>
      case 'OUT_FOR_DELIVERY': return <Badge variant="primary">Out for Delivery</Badge>
      case 'DELIVERED': return <Badge variant="success">Delivered</Badge>
      case 'CANCELLED': return <Badge variant="error">Cancelled</Badge>
      default: return <Badge>{status}</Badge>
    }
  }

  if (isLoading && !restaurant) {
    return (
      <PageTransition>
        <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 py-12 text-center">
          <div className="animate-spin rounded-full h-12 w-12 border-b-2 border-primary-500 mx-auto mb-4" />
          <p className="text-sm text-[var(--text-secondary)]">Loading restaurant portal...</p>
        </div>
      </PageTransition>
    )
  }

  if (!restaurant) {
    return (
      <PageTransition>
        <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 py-8">
          <EmptyState
            icon={<ChefHat size={32} />}
            title="No Managed Restaurant Found"
            description="Your account is not associated with an active restaurant profile."
          />
        </div>
      </PageTransition>
    )
  }

  return (
    <PageTransition>
      <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 py-8 space-y-6">
        {/* Restaurant Header Banner */}
        <div className="p-6 rounded-2xl border border-[var(--border-primary)] bg-[var(--surface-elevated)] flex flex-col md:flex-row items-start md:items-center justify-between gap-4">
          <div className="flex items-center gap-4">
            {restaurant.coverImage ? (
              <img src={restaurant.coverImage} alt={restaurant.name} className="w-16 h-16 rounded-xl object-cover" />
            ) : (
              <div className="w-16 h-16 rounded-xl bg-primary-100 dark:bg-primary-950/40 text-primary-600 flex items-center justify-center font-bold text-2xl">
                {restaurant.name.charAt(0)}
              </div>
            )}
            <div>
              <div className="flex items-center gap-2">
                <h1 className="text-xl font-bold text-[var(--text-primary)]">{restaurant.name}</h1>
                <Badge variant={restaurant.isOpen ? 'success' : 'error'}>
                  {restaurant.isOpen ? 'OPEN' : 'CLOSED'}
                </Badge>
              </div>
              <p className="text-xs text-[var(--text-secondary)] mt-0.5">{restaurant.address} • Rating: ★ {restaurant.rating}</p>
            </div>
          </div>

          <div className="flex items-center gap-3 w-full md:w-auto justify-end">
            <Button
              variant="outline"
              size="sm"
              onClick={() => loadData(true)}
              disabled={isRefreshing}
              leftIcon={<RefreshCw size={15} className={isRefreshing ? 'animate-spin' : ''} />}
            >
              Refresh
            </Button>
            <Button
              variant={restaurant.isOpen ? 'danger' : 'primary'}
              size="sm"
              onClick={handleToggleOpen}
              leftIcon={<Power size={15} />}
            >
              {restaurant.isOpen ? 'Close Store' : 'Open Store'}
            </Button>
          </div>
        </div>

        {/* Navigation Tabs */}
        <div className="flex items-center gap-2 border-b border-[var(--border-secondary)] pb-2">
          <button
            onClick={() => setActiveTab('orders')}
            className={`px-4 py-2 rounded-lg text-sm font-semibold transition-all flex items-center gap-2 ${
              activeTab === 'orders'
                ? 'bg-primary-500 text-white shadow-sm'
                : 'text-[var(--text-secondary)] hover:bg-[var(--surface-tertiary)]'
            }`}
          >
            <ShoppingBag size={16} />
            Incoming Orders ({orders.length})
          </button>
          <button
            onClick={() => setActiveTab('menu')}
            className={`px-4 py-2 rounded-lg text-sm font-semibold transition-all flex items-center gap-2 ${
              activeTab === 'menu'
                ? 'bg-primary-500 text-white shadow-sm'
                : 'text-[var(--text-secondary)] hover:bg-[var(--surface-tertiary)]'
            }`}
          >
            <UtensilsCrossed size={16} />
            Menu Management ({menu?.totalItems || 0})
          </button>
        </div>

        {/* Tab 1: Orders */}
        {activeTab === 'orders' && (
          <div className="space-y-4">
            {/* Filter Pills */}
            <div className="flex flex-wrap items-center gap-2">
              {['ALL', 'ACTIVE', 'PLACED', 'CONFIRMED', 'PREPARING', 'READY_FOR_PICKUP', 'COMPLETED', 'CANCELLED'].map(filter => (
                <button
                  key={filter}
                  onClick={() => setStatusFilter(filter)}
                  className={`px-3 py-1 text-xs rounded-full border transition-all ${
                    statusFilter === filter
                      ? 'border-primary-500 bg-primary-50 dark:bg-primary-950/40 text-primary-600 dark:text-primary-400 font-semibold'
                      : 'border-[var(--border-secondary)] text-[var(--text-secondary)] hover:border-[var(--text-primary)]'
                  }`}
                >
                  {filter}
                </button>
              ))}
            </div>

            {filteredOrders.length === 0 ? (
              <EmptyState
                icon={<Clock size={28} />}
                title="No orders found"
                description={`There are currently no orders under the '${statusFilter}' filter.`}
              />
            ) : (
              <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
                {filteredOrders.map(order => (
                  <div
                    key={order.id}
                    className="p-5 rounded-2xl border border-[var(--border-primary)] bg-[var(--surface-elevated)] space-y-4 hover:border-primary-300 dark:hover:border-primary-800 transition-all shadow-sm"
                  >
                    <div className="flex items-start justify-between gap-3">
                      <div>
                        <span className="text-xs font-mono text-[var(--text-tertiary)] uppercase">
                          #{order.id.slice(0, 8)}
                        </span>
                        <h3 className="font-semibold text-base text-[var(--text-primary)]">
                          {order.customerName}
                        </h3>
                        <p className="text-xs text-[var(--text-muted)]">
                          {new Date(order.placedAt).toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' })} • {order.totalItems} items
                        </p>
                      </div>
                      <div>{getStatusBadge(order.status)}</div>
                    </div>

                    <div className="pt-2 border-t border-[var(--border-secondary)] flex items-center justify-between">
                      <span className="text-sm font-bold text-[var(--text-primary)]">
                        ₹{formatMoney(order.totalAmount)}
                      </span>

                      {/* Action Progression Buttons */}
                      <div className="flex items-center gap-2">
                        {order.status === 'PLACED' && (
                          <Button
                            size="sm"
                            disabled={actionLoadingId === order.id}
                            onClick={() => handleUpdateOrderStatus(order.id, 'CONFIRMED')}
                          >
                            Accept Order
                          </Button>
                        )}
                        {order.status === 'CONFIRMED' && (
                          <Button
                            size="sm"
                            disabled={actionLoadingId === order.id}
                            onClick={() => handleUpdateOrderStatus(order.id, 'PREPARING')}
                          >
                            Start Preparing
                          </Button>
                        )}
                        {order.status === 'PREPARING' && (
                          <Button
                            size="sm"
                            disabled={actionLoadingId === order.id}
                            onClick={() => handleUpdateOrderStatus(order.id, 'READY_FOR_PICKUP')}
                          >
                            Ready for Pickup
                          </Button>
                        )}
                      </div>
                    </div>
                  </div>
                ))}
              </div>
            )}
          </div>
        )}

        {/* Tab 2: Menu Items */}
        {activeTab === 'menu' && (
          <div className="space-y-6">
            {!menu || menu.categories.length === 0 ? (
              <EmptyState
                icon={<UtensilsCrossed size={28} />}
                title="No Menu Items"
                description="This restaurant has not configured any menu items yet."
              />
            ) : (
              menu.categories.map(cat => (
                <div key={cat.id} className="space-y-3">
                  <h3 className="text-base font-bold text-[var(--text-primary)] flex items-center gap-2">
                    <span>{cat.name}</span>
                    <span className="text-xs text-[var(--text-muted)] font-normal">({cat.items.length} items)</span>
                  </h3>

                  <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-4">
                    {cat.items.map(item => (
                      <div
                        key={item.id}
                        className={`p-4 rounded-xl border transition-all ${
                          item.isAvailable
                            ? 'border-[var(--border-primary)] bg-[var(--surface-elevated)]'
                            : 'border-red-200 dark:border-red-950/50 bg-red-50/30 dark:bg-red-950/10 opacity-75'
                        }`}
                      >
                        <div className="flex items-start justify-between gap-3">
                          <div className="space-y-1">
                            <div className="flex items-center gap-1.5">
                              <span className={`w-2.5 h-2.5 rounded-full ${item.isVegetarian ? 'bg-emerald-500' : 'bg-red-500'}`} />
                              <h4 className="font-semibold text-sm text-[var(--text-primary)]">{item.name}</h4>
                            </div>
                            <p className="text-xs text-[var(--text-secondary)] line-clamp-2">{item.description}</p>
                            <p className="text-sm font-bold text-[var(--text-primary)] mt-1">₹{formatMoney(item.price)}</p>
                          </div>

                          <div className="flex flex-col items-end gap-2 shrink-0">
                            <Badge variant={item.isAvailable ? 'success' : 'error'} size="sm">
                              {item.isAvailable ? 'In Stock' : 'Out of Stock'}
                            </Badge>
                            <Button
                              variant="ghost"
                              size="sm"
                              className="text-xs h-7 px-2"
                              onClick={() => handleToggleItemAvailability(item.id, item.isAvailable)}
                            >
                              Toggle
                            </Button>
                          </div>
                        </div>
                      </div>
                    ))}
                  </div>
                </div>
              ))
            )}
          </div>
        )}
      </div>
    </PageTransition>
  )
}
