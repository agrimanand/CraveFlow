import { formatMoney } from '@/utils/pricing'
import { useEffect, useState } from 'react'
import { Client } from '@stomp/stompjs'
import SockJS from 'sockjs-client/dist/sockjs'
import { useParams, Link } from 'react-router-dom'
import { motion } from 'framer-motion'
import { ArrowRight, Ban, QrCode, AlertCircle, ShoppingBag } from 'lucide-react'
import { Button, useToast } from '@/components/ui'
import { PageTransition } from '@/components/common'
import { orderApi } from '@/api/orders'
import { paymentsApi } from '@/api/payments'
import { openRazorpayCheckout } from '@/utils/razorpay'
import { useAuth } from '@/context/AuthContext'
import type { OrderResponseDto } from '@/types'
import { OrderStatusTimeline } from '@/components/orders/OrderStatusTimeline'

export function OrderTrack() {
  const { id } = useParams()
  const { toast } = useToast()
  const { user } = useAuth()
  const [order, setOrder] = useState<OrderResponseDto | null>(null)
  const [isLoading, setIsLoading] = useState(true)
  const [isCancelling, setIsCancelling] = useState(false)
  const [isPaying, setIsPaying] = useState(false)

  const handleCancelOrder = async () => {
    if (!order || isCancelling) return
    if (!window.confirm('Are you sure you want to cancel this order?')) return

    try {
      setIsCancelling(true)
      const updated = await orderApi.cancelOrder(order.id)
      setOrder(updated)
      toast('success', 'Order has been cancelled.')
    } catch (err: any) {
      console.error('Failed to cancel order:', err)
      const msg = err.response?.data?.message || 'Could not cancel order.'
      toast('error', msg)
    } finally {
      setIsCancelling(false)
    }
  }

  const handlePayNow = async () => {
    if (!order || isPaying) return
    try {
      setIsPaying(true)
      const rzpOrder = await paymentsApi.createRazorpayOrder(order.id)
      await openRazorpayCheckout({
        keyId: rzpOrder.keyId,
        amountInPaise: Math.round(rzpOrder.amount * 100),
        currency: rzpOrder.currency,
        razorpayOrderId: rzpOrder.razorpayOrderId,
        name: 'CraveFlow',
        description: `Order #${order.id.slice(0, 8)}`,
        prefill: {
          name: user?.name || order.customerName,
          email: user?.email || order.customerEmail,
          contact: order.customerPhone,
        },
        onSuccess: async (rzpRes) => {
          try {
            await paymentsApi.verifyRazorpayPayment({
              orderId: order.id,
              razorpayOrderId: rzpRes.razorpay_order_id,
              razorpayPaymentId: rzpRes.razorpay_payment_id,
              razorpaySignature: rzpRes.razorpay_signature,
            })
            toast('success', 'Payment verified! Order confirmed.')
            const refreshed = await orderApi.getOrderById(order.id)
            setOrder(refreshed)
          } catch (vErr: any) {
            console.warn('Payment verification error:', vErr)
            toast('error', 'Payment verification failed.')
          } finally {
            setIsPaying(false)
          }
        },
        onDismiss: () => {
          setIsPaying(false)
          toast('info', 'Payment modal closed.')
        },
      })
    } catch (err: any) {
      setIsPaying(false)
      const msg = err.response?.data?.message || 'Failed to initiate online payment.'
      toast('error', msg)
    }
  }

  useEffect(() => {
    if (!id) return
    const fetchOrder = async () => {
      try {
        const data = await orderApi.getOrderById(id)
        setOrder(data)
      } catch (error) {
        console.error('Failed to load order:', error)
        toast('error', 'Failed to load order details')
      } finally {
        setIsLoading(false)
      }
    }
    fetchOrder()

    // Real-time order lifecycle status updates over WebSocket
    const token = localStorage.getItem('craveflow_token') || localStorage.getItem('accessToken') || localStorage.getItem('token')
    const wsEndpoint = import.meta.env.VITE_WS_URL || '/api/ws'
    const socket = new SockJS(wsEndpoint)
    const stompClient = new Client({
      webSocketFactory: () => socket,
      connectHeaders: token ? { Authorization: `Bearer ${token}` } : {},
      onConnect: () => {
        stompClient.subscribe(`/topic/orders/${id}/status`, (message) => {
          if (message.body) {
            try {
              const updatedOrder = JSON.parse(message.body)
              setOrder(updatedOrder)
            } catch (parseErr) {
              console.error('Error parsing status update', parseErr)
            }
          }
        })
      },
      onStompError: (frame) => {
        console.error('STOMP Broker error: ' + frame.headers['message'])
      },
    })

    stompClient.activate()

    // Fallback automatic polling every 4 seconds to ensure live synchronization
    const pollTimer = setInterval(async () => {
      try {
        const refreshed = await orderApi.getOrderById(id)
        setOrder((prev) => {
          if (!prev || prev.status !== refreshed.status || prev.updatedAt !== refreshed.updatedAt) {
            return refreshed
          }
          return prev
        })
      } catch (err) {
        // silently ignore background polling error
      }
    }, 4000)

    return () => {
      clearInterval(pollTimer)
      stompClient.deactivate()
    }
  }, [id, toast])

  if (isLoading && !order) {
    return (
      <PageTransition>
        <div className="max-w-3xl mx-auto px-4 sm:px-6 lg:px-8 py-12 text-center">
          <div className="animate-pulse space-y-4">
            <div className="w-16 h-16 rounded-2xl bg-[var(--surface-tertiary)] mx-auto"></div>
            <div className="h-6 bg-[var(--surface-tertiary)] rounded w-1/3 mx-auto"></div>
            <div className="h-24 bg-[var(--surface-tertiary)] rounded-2xl w-full"></div>
          </div>
        </div>
      </PageTransition>
    )
  }

  if (!order) {
    return (
      <PageTransition>
        <div className="max-w-2xl mx-auto px-4 py-16 text-center">
          <h1 className="text-xl font-bold text-[var(--text-primary)] mb-3">Order not found</h1>
          <Link to="/orders">
            <Button>View all orders</Button>
          </Link>
        </div>
      </PageTransition>
    )
  }

  const status = order.status.toUpperCase() as any

  return (
    <PageTransition>
      <div className="max-w-4xl mx-auto px-4 sm:px-6 lg:px-8 py-8 sm:py-12">
        {/* Breadcrumb / Back Link */}
        <div className="mb-6">
          <Link
            to="/orders"
            className="text-xs font-semibold text-primary-600 dark:text-primary-400 hover:underline flex items-center gap-1"
          >
            ← Back to My Orders
          </Link>
        </div>

        {/* Order Status Timeline (No Maps, Clean Status) */}
        <div className="mb-6">
          <OrderStatusTimeline
            status={status}
            placedAt={order.placedAt}
            updatedAt={order.updatedAt}
          />
        </div>

        {/* Order Details & Summary Card */}
        <motion.div
          className="rounded-2xl border border-[var(--border-primary)] bg-[var(--surface-elevated)] p-5 sm:p-7 mb-6 space-y-6"
          initial={{ opacity: 0, y: 16 }}
          animate={{ opacity: 1, y: 0 }}
          transition={{ duration: 0.4 }}
        >
          {/* Header row */}
          <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-3 pb-5 border-b border-[var(--border-secondary)]">
            <div>
              <p className="text-xs font-semibold uppercase tracking-wider text-[var(--text-muted)]">Order Reference</p>
              <p className="text-base font-bold font-mono text-[var(--text-primary)]">
                #{order.id.slice(0, 8).toUpperCase()}
              </p>
            </div>
            <div className="text-left sm:text-right">
              <p className="text-xs text-[var(--text-muted)]">Placed On</p>
              <p className="text-sm font-medium text-[var(--text-primary)]">
                {order.placedAt ? new Date(order.placedAt).toLocaleString() : 'Just now'}
              </p>
            </div>
          </div>

          {/* Restaurant snapshot */}
          <div className="flex items-center gap-4 p-4 rounded-xl bg-[var(--surface-secondary)] border border-[var(--border-secondary)]">
            <div className="w-12 h-12 rounded-xl bg-primary-100 dark:bg-primary-950/40 text-primary-600 dark:text-primary-400 flex items-center justify-center font-bold text-lg flex-shrink-0">
              <ShoppingBag size={22} />
            </div>
            <div className="flex-1 min-w-0">
              <h3 className="text-base font-bold text-[var(--text-primary)] truncate">{order.restaurantName}</h3>
              <p className="text-xs text-[var(--text-secondary)] mt-0.5">
                Shahbad Markanda, Haryana • {order.items.length} {order.items.length === 1 ? 'item' : 'items'}
              </p>
            </div>
          </div>

          {/* Delivery Address Details */}
          {order.deliveryAddress && (
            <div className="p-4 rounded-xl bg-[var(--surface-secondary)] border border-[var(--border-secondary)] space-y-1">
              <p className="text-xs font-semibold uppercase tracking-wider text-primary-600 dark:text-primary-400">
                Delivery Address
              </p>
              <p className="text-sm font-medium text-[var(--text-primary)]">{order.deliveryAddress}</p>
              {order.specialInstructions && (
                <p className="text-xs text-[var(--text-tertiary)] italic pt-1">
                  Note: "{order.specialInstructions}"
                </p>
              )}
            </div>
          )}

          {/* Items breakdown */}
          <div className="space-y-3">
            <p className="text-xs font-semibold uppercase tracking-wider text-[var(--text-tertiary)]">
              Items Ordered
            </p>
            <div className="divide-y divide-[var(--border-secondary)]">
              {order.items.map((item) => (
                <div key={item.id} className="py-2.5 flex justify-between items-center text-sm">
                  <div className="flex items-center gap-2">
                    <span className="font-semibold text-primary-600 dark:text-primary-400">{item.quantity}x</span>
                    <span className="font-medium text-[var(--text-primary)]">{item.foodName}</span>
                  </div>
                  <span className="font-semibold text-[var(--text-primary)]">₹{formatMoney(item.totalPrice)}</span>
                </div>
              ))}
            </div>

            {/* Bill Summary */}
            <div className="pt-4 border-t border-[var(--border-secondary)] space-y-2 text-xs text-[var(--text-secondary)]">
              <div className="flex justify-between">
                <span>Food Item Subtotal</span>
                <span>₹{formatMoney(order.subtotal)}</span>
              </div>
              <div className="flex justify-between">
                <span>Delivery Charge (Shahbad Markanda)</span>
                <span>₹{formatMoney(order.deliveryFee)}</span>
              </div>
              {order.discount > 0 && (
                <div className="flex justify-between text-success-600 font-semibold">
                  <span>Promo Discount Applied</span>
                  <span>-₹{formatMoney(order.discount)}</span>
                </div>
              )}
              <div className="flex justify-between">
                <span>Taxes & Restaurant GST</span>
                <span>₹{formatMoney(order.tax)}</span>
              </div>
              <div className="flex justify-between text-base font-bold text-[var(--text-primary)] pt-3 border-t border-[var(--border-secondary)]">
                <span>Total Amount</span>
                <span className="text-primary-600 dark:text-primary-400">₹{formatMoney(order.totalAmount)}</span>
              </div>
            </div>
          </div>
        </motion.div>

        {/* Actions for PLACED orders: Pay Now or Cancel */}
        {status === 'PLACED' && (
          <motion.div
            className="p-4 mb-6 rounded-2xl border border-warning-200 dark:border-warning-900/50 bg-warning-50/50 dark:bg-warning-950/20 flex flex-col sm:flex-row items-center justify-between gap-3"
            initial={{ opacity: 0, y: 10 }}
            animate={{ opacity: 1, y: 0 }}
          >
            <div className="flex items-center gap-2.5 text-left">
              <AlertCircle size={18} className="text-warning-600 dark:text-warning-400 flex-shrink-0" />
              <div>
                <p className="text-xs font-semibold text-[var(--text-primary)]">Order is currently pending</p>
                <p className="text-[11px] text-[var(--text-tertiary)]">
                  Complete online payment or cancel before the restaurant begins preparation.
                </p>
              </div>
            </div>
            <div className="flex items-center gap-2 w-full sm:w-auto">
              <Button
                variant="primary"
                size="sm"
                onClick={handlePayNow}
                disabled={isPaying}
                leftIcon={<QrCode size={14} />}
                className="flex-1 sm:flex-initial"
              >
                {isPaying ? 'Loading...' : 'Pay Online'}
              </Button>
              <Button
                variant="outline"
                size="sm"
                onClick={handleCancelOrder}
                disabled={isCancelling}
                leftIcon={<Ban size={14} />}
                className="flex-1 sm:flex-initial text-error-600 hover:text-error-700 hover:bg-error-50 dark:hover:bg-error-950/30"
              >
                {isCancelling ? 'Cancelling...' : 'Cancel Order'}
              </Button>
            </div>
          </motion.div>
        )}

        {/* Action CTAs */}
        <div className="flex flex-col sm:flex-row gap-3 justify-center pt-2">
          <Link to="/orders">
            <Button size="lg" rightIcon={<ArrowRight size={16} />}>
              View All Orders
            </Button>
          </Link>
          <Link to="/restaurants">
            <Button variant="ghost" size="lg">
              Explore More Restaurants
            </Button>
          </Link>
        </div>
      </div>
    </PageTransition>
  )
}
