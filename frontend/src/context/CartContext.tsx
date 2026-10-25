import { createContext, useContext, useState, useCallback, useMemo, useEffect, type ReactNode } from 'react'
import { cartApi } from '@/api/cart'
import { useAuth } from './AuthContext'
import { useToast } from '@/components/ui'
import type { CartResponse } from '@/types'

export interface CartItemCustomization {
  customizationId: string
  optionIds: string[]
}

export interface CartItem {
  id: string
  menuItemId: string
  restaurantId: string
  name: string
  price: number
  image: string
  quantity: number
  customizations: CartItemCustomization[]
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
  getItemQuantity: (menuItemId: string) => number
  isLoading: boolean
}

const CartContext = createContext<CartContextValue | null>(null)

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
  
  const [cartData, setCartData] = useState<CartResponse | null>(null)
  const [isLoading, setIsLoading] = useState(false)

  const fetchCart = useCallback(async () => {
    if (!isAuthenticated) {
      setCartData(null)
      return
    }
    try {
      setIsLoading(true)
      const data = await cartApi.getCart()
      setCartData(data)
    } catch (error) {
      console.error('Failed to fetch cart', error)
      // If cart doesn't exist, it might just return 404 or empty, which is fine
    } finally {
      setIsLoading(false)
    }
  }, [isAuthenticated])

  useEffect(() => {
    fetchCart()
  }, [fetchCart])

  // Map backend CartResponse to frontend CartItem array
  const items: CartItem[] = useMemo(() => {
    if (!cartData || !cartData.items) return []
    return cartData.items.map(item => ({
      id: item.id,
      menuItemId: item.foodItemId,
      restaurantId: cartData.restaurantId,
      name: item.foodItemName || item.name || 'Food Item',
      price: item.unitPrice ?? item.price ?? 0,
      image: item.foodItemImage || '',
      quantity: item.quantity,
      customizations: [] // Backend doesn't support customizations yet
    }))
  }, [cartData])

  const restaurantId = cartData?.restaurantId || null
  const restaurantName = cartData?.restaurantName || null

  const totalItems = useMemo(
    () => items.reduce((sum, item) => sum + item.quantity, 0),
    [items]
  )

  const totalPrice = cartData?.total || 0

  const addItem = useCallback(async (newItem: Omit<CartItem, 'id'>) => {
    if (!isAuthenticated) {
      toast('error', 'Please sign in to add items to your cart')
      return
    }
    try {
      setIsLoading(true)
      const data = await cartApi.addItem(newItem.menuItemId, newItem.quantity)
      setCartData(data)
      toast('success', `${newItem.name} added to cart`)
    } catch (error: any) {
      console.error('Failed to add item', error)
      const msg = error.response?.data?.message
      if (error.response?.status === 400 && msg?.includes('different restaurant')) {
        toast('error', 'Your cart contains items from another restaurant. Please clear your cart first.')
      } else if (error.response?.status === 401 || error.response?.status === 403) {
        toast('error', 'Please sign in to add items to your cart')
      } else {
        toast('error', msg || 'Failed to add item to cart')
      }
      throw error
    } finally {
      setIsLoading(false)
    }
  }, [isAuthenticated, toast])

  const removeItem = useCallback(async (id: string) => {
    if (!isAuthenticated) return
    try {
      setIsLoading(true)
      const data = await cartApi.removeItem(id)
      setCartData(data)
    } catch (error) {
      console.error('Failed to remove item', error)
      toast('error', 'Failed to remove item')
    } finally {
      setIsLoading(false)
    }
  }, [isAuthenticated, toast])

  const updateQuantity = useCallback(async (id: string, quantity: number) => {
    if (!isAuthenticated) return
    if (quantity <= 0) {
      await removeItem(id)
      return
    }
    try {
      setIsLoading(true)
      const data = await cartApi.updateItemQuantity(id, quantity)
      setCartData(data)
    } catch (error) {
      console.error('Failed to update quantity', error)
      toast('error', 'Failed to update quantity')
    } finally {
      setIsLoading(false)
    }
  }, [isAuthenticated, removeItem, toast])

  const clearCart = useCallback(async () => {
    if (!isAuthenticated) return
    try {
      setIsLoading(true)
      await cartApi.clearCart()
      setCartData(null)
    } catch (error) {
      console.error('Failed to clear cart', error)
      toast('error', 'Failed to clear cart')
    } finally {
      setIsLoading(false)
    }
  }, [isAuthenticated, toast])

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
      getItemQuantity,
      isLoading
    }),
    [items, totalItems, totalPrice, restaurantId, restaurantName, addItem, removeItem, updateQuantity, clearCart, getItemQuantity, isLoading]
  )

  return <CartContext.Provider value={value}>{children}</CartContext.Provider>
}
