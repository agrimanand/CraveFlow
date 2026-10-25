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
]

export function getSubtotal(items: CartItem[]): number {
  return items.reduce((sum, item) => sum + item.price * item.quantity, 0)
}

export function getDeliveryFee(subtotal: number): number {
  if (subtotal >= 499) return 0
  return 30
}

export function getTaxes(subtotal: number): number {
  // GST 5% on restaurant food
  return subtotal * 0.05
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
  taxes: number
  discount: number
  total: number
} {
  const subtotal = getSubtotal(items)
  const deliveryFee = getDeliveryFee(subtotal)
  const taxes = getTaxes(subtotal)
  const discount = getDiscount(coupon, subtotal)
  const total = Math.max(0, subtotal + deliveryFee + taxes - discount)
  return { subtotal, deliveryFee, taxes, discount, total }
}
