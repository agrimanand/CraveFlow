import type { CartItem } from '@/context/CartContext'

export function formatMoney(amount: number): string {
  if (amount == null || isNaN(amount)) return '0.00'
  return amount.toFixed(2)
}

export interface Coupon {
  code: string
  type: 'percentage' | 'flat'
  value: number
  maxDiscount: number
  minOrder: number
}

export const validCoupons: Coupon[] = [
  { code: 'CRAVE20', type: 'percentage', value: 20, maxDiscount: 100, minOrder: 300 },
  { code: 'WELCOME150', type: 'flat', value: 150, maxDiscount: 150, minOrder: 499 },
  { code: 'FIRSTORDER', type: 'percentage', value: 30, maxDiscount: 150, minOrder: 200 },
  { code: 'FREEDEL', type: 'flat', value: 35, maxDiscount: 35, minOrder: 249 },
  { code: 'CRAVE50', type: 'flat', value: 50, maxDiscount: 50, minOrder: 199 },
]

export const PLATFORM_FEE = 5.0

export function getSubtotal(items: CartItem[]): number {
  return items.reduce((sum, item) => sum + item.price * item.quantity, 0)
}

export function getDeliveryFee(subtotal: number): number {
  if (subtotal >= 499) return 0
  return 30
}

export function getTaxes(subtotal: number, platformFee: number = PLATFORM_FEE): { foodGst: number; serviceGst: number; totalTax: number } {
  // GST 5% on restaurant food, 18% on platform fee
  const foodGst = subtotal * 0.05
  const serviceGst = platformFee * 0.18
  return {
    foodGst,
    serviceGst,
    totalTax: foodGst + serviceGst,
  }
}

export function validateCoupon(code: string, subtotal: number): { valid: boolean; coupon?: Coupon; error?: string } {
  const coupon = validCoupons.find((c) => c.code.toUpperCase() === code.toUpperCase())
  if (!coupon) {
    return { valid: false, error: 'Invalid or expired promo code.' }
  }
  if (subtotal < coupon.minOrder) {
    return { valid: false, error: `Minimum order of ₹${coupon.minOrder} required for this coupon.` }
  }
  return { valid: true, coupon }
}

export function getDiscount(coupon: Coupon | null, subtotal: number): number {
  if (!coupon) return 0
  if (coupon.type === 'percentage') {
    const discount = subtotal * (coupon.value / 100)
    return Math.min(discount, coupon.maxDiscount)
  }
  return Math.min(coupon.value, coupon.maxDiscount)
}

export function getTotal(items: CartItem[], coupon: Coupon | null): {
  subtotal: number
  deliveryFee: number
  platformFee: number
  foodGst: number
  serviceGst: number
  taxes: number
  discount: number
  total: number
} {
  const subtotal = getSubtotal(items)
  const deliveryFee = getDeliveryFee(subtotal)
  const platformFee = items.length > 0 ? PLATFORM_FEE : 0
  const { foodGst, serviceGst, totalTax } = getTaxes(subtotal, platformFee)
  const discount = getDiscount(coupon, subtotal)
  const total = Math.max(0, subtotal + deliveryFee + platformFee + totalTax - discount)
  return { subtotal, deliveryFee, platformFee, foodGst, serviceGst, taxes: totalTax, discount, total }
}
