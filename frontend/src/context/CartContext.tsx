import { createContext, useContext, useState, useCallback, useMemo, useEffect, useRef, type ReactNode } from 'react'
import { cartApi } from '@/api/cart'
import { useAuth } from './AuthContext'
import { useToast } from '@/components/ui'
import type { CartResponse } from '@/types'
import type { Coupon } from '@/utils/pricing'

export interface CartItemCustomization {
  customizationId: string
  optionIds: string[]
}

export interface CartItem {
  id: string
  menuItemId: string
  restaurantId: string | null
  restaurantName?: string | null
  name: string
  price: number
  image: string
  quantity: number
  customizations: CartItemCustomization[]
}

interface GuestCart {
  restaurantId: string | null
  restaurantName: string | null
  items: CartItem[]
}

interface CartContextValue {
  items: CartItem[]
  totalItems: number
  totalPrice: number
  restaurantId: string | null
  restaurantName: string | null
  addItem: (item: Omit<CartItem, 'id'>) => Promise<void>
  removeItem: (id: string) => Promise<void>
  updateQuantity: (id: string, quantity: number) => Promise<void>
  clearCart: () => Promise<void>
  syncCartWithBackend: () => Promise<CartResponse | null>
  getItemQuantity: (menuItemId: string) => number
  isLoading: boolean
  appliedCoupon: Coupon | null
  setAppliedCoupon: (coupon: Coupon | null) => void
}

const CartContext = createContext<CartContextValue | null>(null)

const GUEST_CART_KEY = 'craveflow_guest_cart'
const COUPON_STORAGE_KEY = 'craveflow_applied_coupon'

function getAuthCartKey(userId?: string) {
  return userId ? `craveflow_auth_cart_${userId}` : null
}

function loadGuestCart(): GuestCart {
  if (typeof window === 'undefined') return { restaurantId: null, restaurantName: null, items: [] }
  try {
    const raw = localStorage.getItem(GUEST_CART_KEY)
    if (!raw) return { restaurantId: null, restaurantName: null, items: [] }
    const parsed = JSON.parse(raw)
    return {
      restaurantId: parsed.restaurantId || null,
      restaurantName: parsed.restaurantName || null,
      items: Array.isArray(parsed.items) ? parsed.items : [],
    }
  } catch {
    return { restaurantId: null, restaurantName: null, items: [] }
  }
}

function saveGuestCart(cart: GuestCart) {
  if (typeof window === 'undefined') return
  try {
    localStorage.setItem(GUEST_CART_KEY, JSON.stringify(cart))
  } catch (err) {
    console.error('Failed to save guest cart to localStorage', err)
  }
}

function loadAuthCartCache(userId?: string): CartResponse | null {
  if (typeof window === 'undefined' || !userId) return null
  try {
    const key = getAuthCartKey(userId)
    if (!key) return null
    const raw = localStorage.getItem(key)
    return raw ? JSON.parse(raw) : null
  } catch {
    return null
  }
}

function saveAuthCartCache(cart: CartResponse | null, userId?: string) {
  if (typeof window === 'undefined') return
  try {
    const key = getAuthCartKey(userId)
    if (!key) return
    if (cart && cart.items && cart.items.length > 0) {
      localStorage.setItem(key, JSON.stringify(cart))
    } else {
      localStorage.removeItem(key)
    }
  } catch (err) {
    console.error('Failed to save auth cart cache', err)
  }
}

export function useCart() {
  const context = useContext(CartContext)
  if (!context) {
    throw new Error('useCart must be used within a CartProvider')
  }
  return context
}

export function CartProvider({ children }: { children: ReactNode }) {
  const { user } = useAuth()
  const isAuthenticated = user !== null
  const { toast } = useToast()

  // Guest cart state
  const [guestCart, setGuestCart] = useState<GuestCart>(loadGuestCart)

  // Authenticated cart data from server (scoped to authenticated user)
  const [authCartData, setAuthCartData] = useState<CartResponse | null>(() => loadAuthCartCache(user?.id))
  const [isLoading, setIsLoading] = useState(false)

  // Coupon state persisted across cart and checkout navigation
  const [appliedCoupon, setAppliedCouponState] = useState<Coupon | null>(() => {
    if (typeof window === 'undefined') return null
    try {
      const raw = sessionStorage.getItem(COUPON_STORAGE_KEY)
      return raw ? JSON.parse(raw) : null
    } catch {
      return null
    }
  })

  const setAppliedCoupon = useCallback((coupon: Coupon | null) => {
    setAppliedCouponState(coupon)
    try {
      if (coupon) {
        sessionStorage.setItem(COUPON_STORAGE_KEY, JSON.stringify(coupon))
      } else {
        sessionStorage.removeItem(COUPON_STORAGE_KEY)
      }
    } catch (err) {
      console.error('Failed to persist applied coupon', err)
    }
  }, [])

  // Sync / fetch authenticated cart from backend
  const fetchAuthCart = useCallback(async () => {
    if (!isAuthenticated) return
    try {
      setIsLoading(true)
      const data = await cartApi.getCart()
      setAuthCartData(data)
      saveAuthCartCache(data, user?.id)
    } catch (error) {
      console.error('Failed to fetch auth cart', error)
    } finally {
      setIsLoading(false)
    }
  }, [isAuthenticated, user?.id])

  // Explicit sync method for Checkout and Cart flows
  const syncCartWithBackend = useCallback(async (): Promise<CartResponse | null> => {
    if (!isAuthenticated) return null
    try {
      setIsLoading(true)
      const data = await cartApi.getCart()
      setAuthCartData(data)
      saveAuthCartCache(data, user?.id)
      return data
    } catch (error) {
      console.error('Failed to sync cart with backend', error)
      return null
    } finally {
      setIsLoading(false)
    }
  }, [isAuthenticated, user?.id])

  // Migrate guest cart items to backend on login
  const isMigratingRef = useRef(false)
  useEffect(() => {
    if (!isAuthenticated) {
      // Switched to unauthenticated
      setAuthCartData(null)
      saveAuthCartCache(null)
      return
    }

    const migrateGuestItems = async () => {
      const savedGuest = loadGuestCart()
      if (savedGuest.items.length > 0 && !isMigratingRef.current) {
        isMigratingRef.current = true
        try {
          setIsLoading(true)
          for (const item of savedGuest.items) {
            try {
              await cartApi.addItem(item.menuItemId, item.quantity)
            } catch (itemErr) {
              console.warn(`Failed to migrate guest item ${item.name}`, itemErr)
            }
          }
          // Clear guest cart once synced
          const emptyGuest: GuestCart = { restaurantId: null, restaurantName: null, items: [] }
          setGuestCart(emptyGuest)
          saveGuestCart(emptyGuest)
        } catch (err) {
          console.error('Guest cart migration error', err)
        } finally {
          isMigratingRef.current = false
          setIsLoading(false)
        }
      }
      // Fetch latest cart state
      fetchAuthCart()
    }

    migrateGuestItems()
  }, [isAuthenticated, fetchAuthCart])

  // Map items depending on authentication state
  const items: CartItem[] = useMemo(() => {
    if (isAuthenticated) {
      if (!authCartData || !authCartData.items) return []
      return authCartData.items.map((item) => ({
        id: item.id,
        menuItemId: item.foodItemId,
        restaurantId: authCartData.restaurantId,
        restaurantName: authCartData.restaurantName,
        name: item.foodItemName || item.name || 'Food Item',
        price: item.unitPrice ?? item.price ?? 0,
        image: item.foodItemImage || '',
        quantity: item.quantity,
        customizations: [],
      }))
    }
    return guestCart.items
  }, [isAuthenticated, authCartData, guestCart.items])

  const restaurantId = isAuthenticated ? (authCartData?.restaurantId || null) : guestCart.restaurantId
  const restaurantName = isAuthenticated ? (authCartData?.restaurantName || null) : guestCart.restaurantName

  const totalItems = useMemo(
    () => items.reduce((sum, item) => sum + item.quantity, 0),
    [items]
  )

  const totalPrice = useMemo(() => {
    if (isAuthenticated && authCartData?.total != null) {
      return Number(authCartData.total)
    }
    return items.reduce((sum, item) => sum + item.price * item.quantity, 0)
  }, [isAuthenticated, authCartData, items])

  // In-flight debounce map for quantity changes
  const quantityDebounceTimers = useRef<Map<string, ReturnType<typeof setTimeout>>>(new Map())

  // Add item
  const addItem = useCallback(
    async (newItem: Omit<CartItem, 'id'>) => {
      const quantityToAdd = Math.max(1, Math.min(99, newItem.quantity || 1))

      if (!isAuthenticated) {
        // --- Guest Cart Handling ---
        setGuestCart((prev) => {
          let updatedItems = [...prev.items]
          let newRestaurantId = prev.restaurantId
          let newRestaurantName = prev.restaurantName

          // If adding from a different restaurant, clear previous items
          if (prev.restaurantId && newItem.restaurantId && prev.restaurantId !== newItem.restaurantId) {
            updatedItems = []
            newRestaurantId = newItem.restaurantId
            newRestaurantName = newItem.restaurantName || prev.restaurantName
            toast('info', 'Your cart was updated with items from the new restaurant.')
          } else if (!newRestaurantId && newItem.restaurantId) {
            newRestaurantId = newItem.restaurantId
            newRestaurantName = newItem.restaurantName || null
          }

          const existingIndex = updatedItems.findIndex((ci) => ci.menuItemId === newItem.menuItemId)
          if (existingIndex >= 0) {
            const existing = updatedItems[existingIndex]
            const newQty = Math.min(99, existing.quantity + quantityToAdd)
            updatedItems[existingIndex] = { ...existing, quantity: newQty, price: newItem.price }
          } else {
            const guestId = 'guest_' + Date.now() + '_' + Math.random().toString(36).substring(2, 7)
            updatedItems.push({
              ...newItem,
              id: guestId,
              quantity: quantityToAdd,
            })
          }

          const nextCart: GuestCart = {
            restaurantId: newRestaurantId,
            restaurantName: newRestaurantName,
            items: updatedItems,
          }
          saveGuestCart(nextCart)
          return nextCart
        })
        toast('success', `${newItem.name} added to cart`)
        return
      }

      // --- Authenticated Cart Handling ---
      try {
        setIsLoading(true)
        const data = await cartApi.addItem(newItem.menuItemId, quantityToAdd)
        setAuthCartData(data)
        saveAuthCartCache(data, user?.id)
        toast('success', `${newItem.name} added to cart`)
      } catch (error: any) {
        console.error('Failed to add item', error)
        const msg = error.response?.data?.message
        if (error.response?.status === 400 && msg?.toLowerCase().includes('different restaurant')) {
          toast('error', 'Your cart contains items from another restaurant. Please clear your cart first.')
        } else {
          toast('error', msg || 'Failed to add item to cart')
        }
        throw error
      } finally {
        setIsLoading(false)
      }
    },
    [isAuthenticated, toast]
  )

  // Remove item
  const removeItem = useCallback(
    async (id: string) => {
      if (!isAuthenticated) {
        setGuestCart((prev) => {
          const updated = prev.items.filter((ci) => ci.id !== id)
          const nextCart: GuestCart = {
            restaurantId: updated.length === 0 ? null : prev.restaurantId,
            restaurantName: updated.length === 0 ? null : prev.restaurantName,
            items: updated,
          }
          saveGuestCart(nextCart)
          return nextCart
        })
        return
      }

      // Optimistic removal from auth state
      setAuthCartData((prev) => {
        if (!prev) return null
        const filtered = prev.items.filter((item) => item.id !== id)
        const newTotal = filtered.reduce((sum, item) => sum + (item.subtotal || item.unitPrice * item.quantity), 0)
        return {
          ...prev,
          items: filtered,
          total: newTotal,
          restaurantId: filtered.length === 0 ? '' : prev.restaurantId,
          restaurantName: filtered.length === 0 ? '' : prev.restaurantName,
        }
      })

      try {
        const data = await cartApi.removeItem(id)
        setAuthCartData(data)
        saveAuthCartCache(data, user?.id)
      } catch (error) {
        console.error('Failed to remove item', error)
        toast('error', 'Failed to remove item from cart')
        fetchAuthCart()
      }
    },
    [isAuthenticated, toast, fetchAuthCart]
  )

  // Update quantity (with optimistic update and debounce)
  const updateQuantity = useCallback(
    async (id: string, quantity: number) => {
      const validQty = Math.max(0, Math.min(99, quantity))

      if (validQty <= 0) {
        await removeItem(id)
        return
      }

      if (!isAuthenticated) {
        setGuestCart((prev) => {
          const updated = prev.items.map((ci) => {
            if (ci.id === id) {
              return { ...ci, quantity: validQty }
            }
            return ci
          })
          const nextCart: GuestCart = {
            ...prev,
            items: updated,
          }
          saveGuestCart(nextCart)
          return nextCart
        })
        return
      }

      // Optimistic update for authenticated user
      setAuthCartData((prev) => {
        if (!prev) return null
        const updated = prev.items.map((ci) => {
          if (ci.id === id) {
            const unitPrice = ci.unitPrice ?? ci.price ?? 0
            return {
              ...ci,
              quantity: validQty,
              subtotal: unitPrice * validQty,
            }
          }
          return ci
        })
        const newTotal = updated.reduce(
          (sum, ci) => sum + (ci.subtotal || (ci.unitPrice ?? 0) * ci.quantity),
          0
        )
        return {
          ...prev,
          items: updated,
          total: newTotal,
        }
      })

      // Clear existing debounce timer for this item ID
      const existingTimer = quantityDebounceTimers.current.get(id)
      if (existingTimer) {
        clearTimeout(existingTimer)
      }

      const timer = setTimeout(async () => {
        try {
          const data = await cartApi.updateItemQuantity(id, validQty)
          setAuthCartData(data)
          saveAuthCartCache(data, user?.id)
        } catch (error) {
          console.error('Failed to sync item quantity to server', error)
          fetchAuthCart()
        } finally {
          quantityDebounceTimers.current.delete(id)
        }
      }, 250)

      quantityDebounceTimers.current.set(id, timer)
    },
    [isAuthenticated, removeItem, fetchAuthCart]
  )

  // Clear cart
  const clearCart = useCallback(async () => {
    setAppliedCoupon(null)
    const emptyGuest: GuestCart = { restaurantId: null, restaurantName: null, items: [] }
    setGuestCart(emptyGuest)
    saveGuestCart(emptyGuest)

    if (!isAuthenticated) return

    setAuthCartData(null)
    saveAuthCartCache(null, user?.id)

    try {
      await cartApi.clearCart()
    } catch (error) {
      console.error('Failed to clear cart on server', error)
    }
  }, [isAuthenticated, setAppliedCoupon, user?.id])

  const getItemQuantity = useCallback(
    (menuItemId: string) => {
      return items
        .filter((item) => item.menuItemId === menuItemId)
        .reduce((sum, item) => sum + item.quantity, 0)
    },
    [items]
  )

  const value = useMemo(
    () => ({
      items,
      totalItems,
      totalPrice,
      restaurantId,
      restaurantName,
      addItem,
      removeItem,
      updateQuantity,
      clearCart,
      syncCartWithBackend,
      getItemQuantity,
      isLoading,
      appliedCoupon,
      setAppliedCoupon,
    }),
    [
      items,
      totalItems,
      totalPrice,
      restaurantId,
      restaurantName,
      addItem,
      removeItem,
      updateQuantity,
      clearCart,
      syncCartWithBackend,
      getItemQuantity,
      isLoading,
      appliedCoupon,
      setAppliedCoupon,
    ]
  )

  return <CartContext.Provider value={value}>{children}</CartContext.Provider>
}