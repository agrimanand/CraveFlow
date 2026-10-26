import { formatMoney } from '@/utils/pricing';
import { useEffect, useState } from 'react'
import { Client } from '@stomp/stompjs';
import SockJS from 'sockjs-client/dist/sockjs';
import { useParams, Link } from 'react-router-dom'
import { motion } from 'framer-motion'
import { Check, Clock, ChefHat, Truck, Home as HomeIcon, ArrowRight, Ban, CreditCard, AlertCircle } from 'lucide-react'
import { Button, useToast } from '@/components/ui'
import { PageTransition } from '@/components/common'
import { cn } from '@/utils'
import { orderApi } from '@/api/orders'
import { paymentsApi } from '@/api/payments'
import { openRazorpayCheckout } from '@/utils/razorpay'
import { useAuth } from '@/context/AuthContext'
import type { OrderResponseDto, DeliveryTrackingResponseDto } from '@/types'
import { DeliveryMap } from '@/components/orders/DeliveryMap'

export function OrderTrack() {
  const { id } = useParams()
  const { toast } = useToast()
  const { user } = useAuth()
  const [order, setOrder] = useState<OrderResponseDto | null>(null)
  const [trackingData, setTrackingData] = useState<DeliveryTrackingResponseDto | null>(null)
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
        const [data, tracking] = await Promise.allSettled([
          orderApi.getOrderById(id),
          orderApi.getTracking(id)
        ])
        
        if (data.status === 'fulfilled') {
          setOrder(data.value)
        } else {
          throw data.reason
        }
        
        if (tracking.status === 'fulfilled') {
          setTrackingData(tracking.value)
        }
      } catch (error) {
        console.error('Failed to load order:', error)
        toast('error', 'Failed to load order details')
      } finally {
        setIsLoading(false)
      }
    }
    fetchOrder()
    
    // Set up WebSocket connection for real-time tracking with JWT auth
    const token = localStorage.getItem('craveflow_token') || localStorage.getItem('accessToken') || localStorage.getItem('token')
    const wsEndpoint = import.meta.env.VITE_WS_URL || '/api/ws'
    const socket = new SockJS(wsEndpoint)
    const stompClient = new Client({
      webSocketFactory: () => socket,
      connectHeaders: token ? { Authorization: `Bearer ${token}` } : {},
      onConnect: () => {
        stompClient.subscribe(`/topic/orders/${id}/status`, (message) => {
          if (message.body) {
            const updatedOrder = JSON.parse(message.body)
            setOrder(updatedOrder)
          }
        })
        stompClient.subscribe(`/topic/orders/${id}/tracking`, (message) => {
          if (message.body) {
            const updatedTracking = JSON.parse(message.body)
            setTrackingData(updatedTracking)
          }
        })
      },
      onStompError: (frame) => {
        console.error('STOMP Broker error: ' + frame.headers['message'])
        console.error('Details: ' + frame.body)
      }
    })
    
    stompClient.activate()
    
    return () => {
      stompClient.deactivate()
    }
  }, [id, toast])

  if (isLoading && !order) {
    return (
      <PageTransition>
        <div className="max-w-2xl mx-auto px-4 sm:px-6 lg:px-8 py-8 sm:py-16 text-center">
           <div className="animate-pulse flex flex-col items-center gap-4">
             <div className="w-20 h-20 rounded-full bg-[var(--surface-tertiary)]"></div>
             <div className="h-6 bg-[var(--surface-tertiary)] rounded w-1/3"></div>
             <div className="h-4 bg-[var(--surface-tertiary)] rounded w-1/2"></div>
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

  const status = order.status.toUpperCase()
  
  const getSteps = () => {
    if (status === 'CANCELLED') {
      return [{ id: 1, label: 'Order Cancelled', icon: Ban, complete: true }]
    }
    
    return [
      { 
        id: 1, 
        label: 'Order placed', 
        icon: Check, 
        complete: true 
      },
      { 
        id: 2, 
        label: 'Preparing', 
        icon: ChefHat, 
        complete: ['CONFIRMED', 'PREPARING', 'READY_FOR_PICKUP', 'PICKED_UP', 'OUT_FOR_DELIVERY', 'DELIVERED'].includes(status) 
      },
      { 
        id: 3, 
        label: 'Out for delivery', 
        icon: Truck, 
        complete: ['PICKED_UP', 'OUT_FOR_DELIVERY', 'DELIVERED'].includes(status) 
      },
      { 
        id: 4, 
        label: 'Delivered', 
        icon: HomeIcon, 
        complete: status === 'DELIVERED' 
      },
    ]
  }

  const orderSteps = getSteps()
  const isCancelled = status === 'CANCELLED'

  return (
    <PageTransition>
      <div className="max-w-2xl mx-auto px-4 sm:px-6 lg:px-8 py-8 sm:py-16">
        {/* Success animation */}
        <motion.div
          className="text-center mb-10"
          initial={{ opacity: 0, scale: 0.9 }}
          animate={{ opacity: 1, scale: 1 }}
          transition={{ duration: 0.5, ease: [0.16, 1, 0.3, 1] }}
        >
          {/* Checkmark or Cross */}
          <motion.div
            className={cn(
              "w-20 h-20 rounded-full flex items-center justify-center mx-auto mb-5",
              isCancelled ? "bg-error-100 dark:bg-error-500/10" : "bg-success-100 dark:bg-success-500/10"
            )}
            initial={{ scale: 0 }}
            animate={{ scale: 1 }}
            transition={{ delay: 0.2, type: 'spring', stiffness: 300, damping: 20 }}
          >
            <motion.div
              initial={{ scale: 0, opacity: 0 }}
              animate={{ scale: 1, opacity: 1 }}
              transition={{ delay: 0.4, duration: 0.3 }}
            >
              {isCancelled ? (
                <Ban size={36} className="text-error-600" />
              ) : (
                <Check size={36} className="text-success-600" />
              )}
            </motion.div>
          </motion.div>

          <motion.h1
            className="text-2xl font-bold text-[var(--text-primary)]"
            initial={{ opacity: 0, y: 10 }}
            animate={{ opacity: 1, y: 0 }}
            transition={{ delay: 0.5 }}
          >
            {isCancelled ? 'Order Cancelled' : 'Order Confirmed!'}
          </motion.h1>
          <motion.p
            className="text-sm text-[var(--text-tertiary)] mt-2"
            initial={{ opacity: 0 }}
            animate={{ opacity: 1 }}
            transition={{ delay: 0.6 }}
          >
            {isCancelled ? 'Your order was cancelled.' : 'Your order has been placed successfully and is being tracked.'}
          </motion.p>
        </motion.div>

        {/* Live Delivery Map */}
        {trackingData && (
          <motion.div
            className="mb-6 space-y-3"
            initial={{ opacity: 0, scale: 0.95 }}
            animate={{ opacity: 1, scale: 1 }}
            transition={{ delay: 0.7, duration: 0.4 }}
          >
            <div className="flex items-center justify-between px-1">
              <div className="flex items-center gap-2">
                <span className="relative flex h-3 w-3">
                  <span className="animate-ping absolute inline-flex h-full w-full rounded-full bg-emerald-400 opacity-75"></span>
                  <span className="relative inline-flex rounded-full h-3 w-3 bg-emerald-500"></span>
                </span>
                <span className="text-xs font-semibold uppercase tracking-wider text-[var(--text-secondary)]">
                  Live GPS Tracking • {trackingData.deliveryStatus || 'In Progress'}
                </span>
              </div>
              {trackingData.estimatedArrivalMinutes && (
                <span className="text-xs font-medium text-[var(--text-secondary)]">
                  ETA ~{trackingData.estimatedArrivalMinutes} mins
                </span>
              )}
            </div>

            <DeliveryMap trackingData={trackingData} />

            {/* Delivery Partner Info Banner */}
            {trackingData.deliveryPartner && (
              <div className="p-4 rounded-xl border border-[var(--border-primary)] bg-[var(--surface-elevated)] flex items-center justify-between gap-4">
                <div className="flex items-center gap-3">
                  <div className="w-10 h-10 rounded-full bg-primary-100 dark:bg-primary-950/40 text-primary-600 dark:text-primary-400 flex items-center justify-center font-bold text-base">
                    <Truck size={20} />
                  </div>
                  <div>
                    <p className="text-sm font-semibold text-[var(--text-primary)]">
                      {trackingData.deliveryPartner.name}
                    </p>
                    <p className="text-xs text-[var(--text-secondary)]">
                      {trackingData.deliveryPartner.vehicleType} • {trackingData.deliveryPartner.vehicleNumber || 'Standard'} • ★ {trackingData.deliveryPartner.rating}
                    </p>
                  </div>
                </div>
                {trackingData.deliveryPartner.phone && (
                  <a
                    href={`tel:${trackingData.deliveryPartner.phone}`}
                    className="text-xs font-semibold text-primary-600 dark:text-primary-400 px-3 py-1.5 rounded-lg border border-primary-200 dark:border-primary-800 hover:bg-primary-50 dark:hover:bg-primary-950/30 transition-colors"
                  >
                    Call Partner
                  </a>
                )}
              </div>
            )}
          </motion.div>
        )}

        {/* Order details card */}
        <motion.div
          className="rounded-2xl border border-[var(--border-primary)] bg-[var(--surface-elevated)] p-5 sm:p-6 mb-6"
          initial={{ opacity: 0, y: 20 }}
          animate={{ opacity: 1, y: 0 }}
          transition={{ delay: 0.7 }}
        >
          <div className="flex items-center justify-between gap-3 mb-4 pb-4 border-b border-[var(--border-secondary)]">
            <div>
              <p className="text-xs text-[var(--text-muted)]">Order ID</p>
              <p className="text-sm font-semibold font-mono text-[var(--text-primary)]">{order.id.split('-')[0].toUpperCase()}</p>
            </div>
            {!isCancelled && (
              <div className="text-right">
                <p className="text-xs text-[var(--text-muted)]">Estimated delivery</p>
                <p className="text-sm font-semibold text-[var(--text-primary)] flex items-center gap-1 justify-end">
                  <Clock size={13} />
                  25–30 min
                </p>
              </div>
            )}
          </div>

          <div className="flex items-center gap-3 mb-6">
            <div className="w-10 h-10 rounded-lg overflow-hidden bg-[var(--surface-tertiary)] flex items-center justify-center font-bold text-[var(--text-secondary)]">
              {order.restaurantName.charAt(0)}
            </div>
            <div>
              <p className="text-sm font-medium text-[var(--text-primary)]">{order.restaurantName}</p>
              <p className="text-xs text-[var(--text-muted)]">₹{formatMoney(order.totalAmount)} • {order.items.length} items</p>
            </div>
          </div>

          {/* Order status */}
          <div className="space-y-0 mb-6">
            {orderSteps.map((step, index) => {
              const Icon = step.icon
              return (
                <div key={step.id} className="flex gap-3">
                  <div className="flex flex-col items-center">
                    <div className={cn(
                      'w-8 h-8 rounded-full flex items-center justify-center flex-shrink-0',
                      step.complete
                        ? isCancelled ? 'bg-error-500 text-white' : 'bg-success-500 text-white'
                        : 'bg-[var(--surface-tertiary)] text-[var(--text-muted)]'
                    )}>
                      <Icon size={14} />
                    </div>
                    {index < orderSteps.length - 1 && (
                      <div className={cn(
                        'w-0.5 h-8 my-1',
                        step.complete 
                          ? isCancelled ? 'bg-error-500' : 'bg-success-500' 
                          : 'bg-[var(--border-primary)]'
                      )} />
                    )}
                  </div>
                  <div className="pt-1.5">
                    <p className={cn(
                      'text-sm font-medium',
                      step.complete ? 'text-[var(--text-primary)]' : 'text-[var(--text-muted)]'
                    )}>
                      {step.label}
                    </p>
                  </div>
                </div>
              )
            })}
          </div>

          {/* Delivery Address & Details */}
          {order.deliveryAddress && (
            <div className="pt-4 border-t border-[var(--border-secondary)] mb-5">
              <p className="text-xs font-semibold uppercase tracking-wider text-[var(--text-tertiary)] mb-1">
                Delivery Address
              </p>
              <p className="text-sm text-[var(--text-secondary)]">{order.deliveryAddress}</p>
              {order.specialInstructions && (
                <p className="text-xs text-[var(--text-tertiary)] mt-1 italic">
                  Note: "{order.specialInstructions}"
                </p>
              )}
            </div>
          )}

          {/* Items breakdown */}
          <div className="pt-4 border-t border-[var(--border-secondary)]">
            <p className="text-xs font-semibold uppercase tracking-wider text-[var(--text-tertiary)] mb-3">
              Items Ordered
            </p>
            <div className="space-y-2 mb-4">
              {order.items.map((item) => (
                <div key={item.id} className="flex justify-between items-center text-sm">
                  <span className="text-[var(--text-secondary)]">
                    <span className="font-medium text-[var(--text-primary)]">{item.quantity}x</span> {item.foodName}
                  </span>
                  <span className="text-[var(--text-primary)] font-medium">₹{formatMoney(item.totalPrice)}</span>
                </div>
              ))}
            </div>

            {/* Price breakdown */}
            <div className="space-y-1.5 pt-3 border-t border-dashed border-[var(--border-secondary)] text-xs text-[var(--text-secondary)]">
              <div className="flex justify-between">
                <span>Subtotal</span>
                <span>₹{formatMoney(order.subtotal)}</span>
              </div>
              <div className="flex justify-between">
                <span>Delivery Fee</span>
                <span>₹{formatMoney(order.deliveryFee)}</span>
              </div>
              {order.discount > 0 && (
                <div className="flex justify-between text-success-600 font-medium">
                  <span>Discount</span>
                  <span>-₹{formatMoney(order.discount)}</span>
                </div>
              )}
              <div className="flex justify-between">
                <span>Taxes & Charges</span>
                <span>₹{formatMoney(order.tax)}</span>
              </div>
              <div className="flex justify-between text-sm font-bold text-[var(--text-primary)] pt-2 border-t border-[var(--border-secondary)]">
                <span>Total Paid</span>
                <span>₹{formatMoney(order.totalAmount)}</span>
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
                <p className="text-[11px] text-[var(--text-tertiary)]">Complete online payment or cancel before the restaurant begins preparation.</p>
              </div>
            </div>
            <div className="flex items-center gap-2 w-full sm:w-auto">
              <Button
                variant="primary"
                size="sm"
                onClick={handlePayNow}
                disabled={isPaying}
                leftIcon={<CreditCard size={14} />}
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

        {/* CTAs */}
        <motion.div
          className="flex flex-col sm:flex-row gap-3 justify-center"
          initial={{ opacity: 0 }}
          animate={{ opacity: 1 }}
          transition={{ delay: 0.9 }}
        >
          <Link to="/orders">
            <Button size="lg" rightIcon={<ArrowRight size={16} />}>
              View all orders
            </Button>
          </Link>
          <Link to="/">
            <Button variant="ghost" size="lg">
              Back to home
            </Button>
          </Link>
        </motion.div>
      </div>
    </PageTransition>
  )
}
