import { apiClient } from './client'
import type { CartResponse } from '@/types'

export const cartApi = {
  getCart: async () => {
    const { data } = await apiClient.get<CartResponse>('/cart')
    return data
  },

  addItem: async (foodItemId: string, quantity: number) => {
    const { data } = await apiClient.post<CartResponse>('/cart/items', { foodItemId, quantity })
    return data
  },

  updateItemQuantity: async (itemId: string, quantity: number) => {
    const { data } = await apiClient.put<CartResponse>(`/cart/items/${itemId}`, { quantity })
    return data
  },

  removeItem: async (itemId: string) => {
    const { data } = await apiClient.delete<CartResponse>(`/cart/items/${itemId}`)
    return data
  },

  clearCart: async () => {
    await apiClient.delete('/cart')
  }
}
