import { formatMoney } from '@/utils/pricing';
import { useState, useMemo, useEffect } from 'react'
import { useNavigate, Link } from 'react-router-dom'
import { motion, AnimatePresence } from 'framer-motion'
import { ArrowLeft, ArrowRight, ShieldCheck } from 'lucide-react'
import { Button, useToast } from '@/components/ui'
import { PageTransition } from '@/components/common'
import { CartSummary } from '@/components/cart'
import {
  CheckoutSteps,
  AddressSelector,
  DeliveryInstructions,
  PaymentMethods,
  OrderReview,
  type PaymentMethod,
} from '@/components/checkout'
import { useCart } from '@/context/CartContext'
import { useAuth } from '@/context/AuthContext'
import { getTotal } from '@/utils/pricing'
import { openRazorpayCheckout } from '@/utils/razorpay'
import { addressApi } from '@/api/addresses'
import { orderApi } from '@/api/orders'
import { paymentsApi } from '@/api/payments'
import type { AddressResponseDto } from '@/types'

export function Checkout() {
  const navigate = useNavigate()
  const { user } = useAuth()
  const { items, totalItems, clearCart, appliedCoupon } = useCart()
  const { toast } = useToast()
  
  const [step, setStep] = useState(1)
  const [addresses, setAddresses] = useState<AddressResponseDto[]>([])
  const [selectedAddress, setSelectedAddress] = useState<string>('')
  const [instructions, setInstructions] = useState('')
  const [paymentMethod, setPaymentMethod] = useState<PaymentMethod>('upi')
  const [isProcessing, setIsProcessing] = useState(false)
  const [isLoadingAddresses, setIsLoadingAddresses] = useState(true)

  const pricing = useMemo(() => getTotal(items, appliedCoupon), [items, appliedCoupon])

  useEffect(() => {
    const fetchAddresses = async () => {
      try {
        setIsLoadingAddresses(true)
        const data = await addressApi.getUserAddresses()
        setAddresses(data)
        if (data.length > 0) {
          const defaultAddr = data.find((a) => a.isDefault) || data[0]
          setSelectedAddress(defaultAddr.id)
        }
      } catch (error) {
        console.error('Failed to load addresses:', error)
        toast('error', 'Failed to load addresses')
      } finally {
        setIsLoadingAddresses(false)
      }
    }
    fetchAddresses()
  }, [toast])

  // Redirect to cart if empty
  if (totalItems === 0 && !isProcessing) {
    return (
      <PageTransition>
        <div className="max-w-lg mx-auto px-4 py-16 text-center">
          <h1 className="text-xl font-bold text-[var(--text-primary)] mb-3">Nothing to checkout</h1>
          <p className="text-sm text-[var(--text-tertiary)] mb-5">Add items to your cart first.</p>
          <Link to="/restaurants">
            <Button>Explore restaurants</Button>
          </Link>
        </div>
      </PageTransition>
    )
  }

  const selectedAddressObj = addresses.find((a) => a.id === selectedAddress)
  const addressLabel = selectedAddressObj?.isDefault ? 'Home (Default)' : 'Delivery Address'
  const addressText = selectedAddressObj 
    ? `${selectedAddressObj.addressLine1}, ${selectedAddressObj.city}, ${selectedAddressObj.state} ${selectedAddressObj.postalCode}`
    : ''

  const handlePlaceOrder = async () => {
    if (isProcessing) return
    if (!selectedAddress) {
      toast('error', 'Please select a delivery address')
      return
    }
    if (items.length === 0) {
      toast('error', 'Cannot place an order with an empty cart. Please add items first.')
      navigate('/restaurants')
      return
    }

    setIsProcessing(true)
    try {
      // 1. Create order on backend (passing items as fallback sync)
      const order = await orderApi.placeOrder({
        deliveryAddressId: selectedAddress,
        specialInstructions: instructions || undefined,
        couponCode: appliedCoupon?.code || undefined,
        items: items.map((i) => ({ foodItemId: i.menuItemId, quantity: i.quantity })),
      })

      // 2. Handle Cash on Delivery
      if (paymentMethod === 'cash') {
        await paymentsApi.processCashOnDelivery(order.id)
        await clearCart()
        toast('success', 'Order confirmed with Cash on Delivery!')
        navigate(`/orders/${order.id}/track`)
        return
      }

      // 3. Online payment (Razorpay UPI & QR)
      try {
        const razorpayOrder = await paymentsApi.createRazorpayOrder(order.id)
        setIsProcessing(false)

        await openRazorpayCheckout({
          keyId: razorpayOrder.keyId,
          amountInPaise: Math.round(razorpayOrder.amount * 100),
          currency: razorpayOrder.currency,
          razorpayOrderId: razorpayOrder.razorpayOrderId,
          name: 'CraveFlow Shahbad',
          description: `Order #${order.id.slice(0, 8)}`,
          prefill: {
            name: user?.name,
            email: user?.email,
          },
          onSuccess: async (rzpRes) => {
            try {
              setIsProcessing(true)
              await paymentsApi.verifyRazorpayPayment({
                orderId: order.id,
                razorpayOrderId: rzpRes.razorpay_order_id,
                razorpayPaymentId: rzpRes.razorpay_payment_id,
                razorpaySignature: rzpRes.razorpay_signature,
              })
              await clearCart()
              toast('success', 'UPI Payment verified! Order confirmed.')
              navigate(`/orders/${order.id}/track`)
            } catch (vErr: any) {
              setIsProcessing(false)
              const msg = vErr.response?.data?.message || 'Payment signature verification failed.'
              toast('error', msg)
              navigate(`/orders/${order.id}/track`)
            }
          },
          onDismiss: () => {
            setIsProcessing(false)
            toast('info', 'Payment window closed. Your items remain in the cart — you can retry UPI payment or switch to Cash on Delivery.')
          },
        })
      } catch (rzpErr: any) {
        setIsProcessing(false)
        const errMsg = rzpErr.response?.data?.message || rzpErr.message || ''
        if (errMsg.toLowerCase().includes('keys are not configured') || errMsg.toLowerCase().includes('test keys')) {
          const proceedCOD = window.confirm(
            'Razorpay test keys are not configured on the server.\n\nWould you like to complete this order using Cash on Delivery instead?'
          )
          if (proceedCOD) {
            try {
              setIsProcessing(true)
              await paymentsApi.processCashOnDelivery(order.id)
              await clearCart()
              toast('success', 'Order confirmed with Cash on Delivery!')
              navigate(`/orders/${order.id}/track`)
              return
            } catch (codErr: any) {
              setIsProcessing(false)
              toast('error', codErr.response?.data?.message || 'Failed to confirm Cash on Delivery.')
            }
          } else {
            toast('info', `Order #${order.id.slice(0, 8)} placed in pending status. You can view it from Order Tracking.`)
            navigate(`/orders/${order.id}/track`)
          }
        } else {
          toast('error', errMsg || 'Razorpay order creation failed.')
          navigate(`/orders/${order.id}/track`)
        }
      }
    } catch (error: any) {
      console.error('Failed to place order:', error)
      const errorMsg = error.response?.data?.message || 'Failed to place order. Please try again.'
      toast('error', errorMsg)
      setIsProcessing(false)
    }
  }

  const canProceed = () => {
    if (step === 1) return !!selectedAddress
    if (step === 2) return !!paymentMethod
    return true
  }

  return (
    <PageTransition>
      {/* Processing overlay */}
      <AnimatePresence>
        {isProcessing && (
          <motion.div
            initial={{ opacity: 0 }}
            animate={{ opacity: 1 }}
            exit={{ opacity: 0 }}
            className="fixed inset-0 bg-[var(--surface-primary)]/95 backdrop-blur-sm flex items-center justify-center flex-col gap-5"
            style={{ zIndex: 300 }}
          >
            <motion.div
              className="w-16 h-16 rounded-full border-4 border-[var(--border-primary)] border-t-primary-500"
              animate={{ rotate: 360 }}
              transition={{ duration: 1, repeat: Infinity, ease: 'linear' }}
            />
            <div className="text-center">
              <p className="text-base font-semibold text-[var(--text-primary)]">Processing payment...</p>
              <p className="text-sm text-[var(--text-tertiary)] mt-1">Please do not close this page.</p>
            </div>
          </motion.div>
        )}
      </AnimatePresence>

      <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 py-6 sm:py-8">
        {/* Back button */}
        <button
          type="button"
          onClick={() => step > 1 ? setStep(step - 1) : navigate('/cart')}
          className="flex items-center gap-1.5 text-sm text-[var(--text-secondary)] hover:text-[var(--text-primary)] transition-colors mb-6"
        >
          <ArrowLeft size={16} />
          {step > 1 ? 'Back' : 'Back to cart'}
        </button>

        {/* Steps indicator */}
        <div className="mb-8">
          <CheckoutSteps currentStep={step} />
        </div>

        <div className="grid grid-cols-1 lg:grid-cols-3 gap-6">
          {/* Left - Forms */}
          <div className="lg:col-span-2">
            <AnimatePresence mode="wait">
              {step === 1 && (
                <motion.div
                  key="delivery"
                  initial={{ opacity: 0, x: 20 }}
                  animate={{ opacity: 1, x: 0 }}
                  exit={{ opacity: 0, x: -20 }}
                  transition={{ duration: 0.2 }}
                  className="space-y-6"
                >
                  {isLoadingAddresses ? (
                    <div className="animate-pulse space-y-4">
                      <div className="h-4 bg-[var(--surface-tertiary)] rounded w-1/4"></div>
                      <div className="h-24 bg-[var(--surface-tertiary)] rounded-xl w-full"></div>
                    </div>
                  ) : (
                    <AddressSelector 
                      addresses={addresses} 
                      selected={selectedAddress} 
                      onSelect={setSelectedAddress} 
                      onAddNew={() => navigate('/profile', { state: { tab: 'addresses' } })}
                    />
                  )}
                  <DeliveryInstructions value={instructions} onChange={setInstructions} />
                </motion.div>
              )}

              {step === 2 && (
                <motion.div
                  key="payment"
                  initial={{ opacity: 0, x: 20 }}
                  animate={{ opacity: 1, x: 0 }}
                  exit={{ opacity: 0, x: -20 }}
                  transition={{ duration: 0.2 }}
                  className="space-y-4"
                >
                  <div className="flex items-center gap-2 p-3 bg-blue-50 dark:bg-blue-950/30 border border-blue-200 dark:border-blue-900 rounded-xl text-xs text-blue-700 dark:text-blue-300">
                    <ShieldCheck size={18} className="text-blue-600 dark:text-blue-400 shrink-0" />
                    <span><strong>Sandbox Simulation Mode:</strong> Payments are verified server-side via the backend sandbox gateway without real charges.</span>
                  </div>
                  <PaymentMethods selected={paymentMethod} onSelect={setPaymentMethod} />
                </motion.div>
              )}

              {step === 3 && (
                <motion.div
                  key="review"
                  initial={{ opacity: 0, x: 20 }}
                  animate={{ opacity: 1, x: 0 }}
                  exit={{ opacity: 0, x: -20 }}
                  transition={{ duration: 0.2 }}
                >
                  <OrderReview
                    addressLabel={addressLabel}
                    addressText={addressText}
                    paymentMethod={paymentMethod}
                    instructions={instructions}
                  />
                </motion.div>
              )}
            </AnimatePresence>

            {/* Navigation */}
            <div className="flex justify-between mt-8 pt-6 border-t border-[var(--border-secondary)]">
              <Button
                variant="ghost"
                onClick={() => step > 1 ? setStep(step - 1) : navigate('/cart')}
                leftIcon={<ArrowLeft size={16} />}
              >
                {step > 1 ? 'Back' : 'Cart'}
              </Button>

              {step < 3 ? (
                <Button
                  onClick={() => setStep(step + 1)}
                  disabled={!canProceed() || (step === 1 && addresses.length === 0)}
                  rightIcon={<ArrowRight size={16} />}
                >
                  Continue
                </Button>
              ) : (
                <Button
                  onClick={handlePlaceOrder}
                  disabled={isProcessing}
                  size="lg"
                >
                  Place order · ₹{formatMoney(pricing.total)}
                </Button>
              )}
            </div>
          </div>

          {/* Right - Summary */}
          <div className="lg:col-span-1 order-first lg:order-last">
            <div className="lg:sticky lg:top-24">
              <CartSummary
                subtotal={pricing.subtotal}
                deliveryFee={pricing.deliveryFee}
                platformFee={pricing.platformFee}
                taxes={pricing.taxes}
                discount={pricing.discount}
                total={pricing.total}
                showCheckoutButton={false}
              />
            </div>
          </div>
        </div>
      </div>
    </PageTransition>
  )
}
