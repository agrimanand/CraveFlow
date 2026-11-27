import { apiClient } from './client'
import type { OrderResponseDto, PagedResponse, OrderSummaryResponseDto } from '@/types'

export interface CartItemSyncPayload {
  foodItemId: string
  quantity: number
}

export interface PlaceOrderRequest {
  deliveryAddressId: string;
  specialInstructions?: string;
  couponCode?: string;
  items?: CartItemSyncPayload[];
}

export const orderApi = {
  calculateBill: async (request?: { deliveryAddressId?: string; couponCode?: string }) => {
    const { data } = await apiClient.post<any>('/orders/calculate-bill', request || {})
    return data
  },

  placeOrder: async (request: PlaceOrderRequest) => {
    const { data } = await apiClient.post<OrderResponseDto>('/orders', request)
    return data
  },

  getCustomerOrders: async (page = 0, size = 10) => {
    const { data } = await apiClient.get<PagedResponse<OrderSummaryResponseDto>>('/orders', {
      params: { page, size }
    })
    return data
  },

  getOrderById: async (id: string) => {
    const { data } = await apiClient.get<OrderResponseDto>(`/orders/${id}`)
    return data
  },

  cancelOrder: async (id: string) => {
    const { data } = await apiClient.patch<OrderResponseDto>(`/orders/${id}/cancel`)
    return data
  },

  getTracking: async (id: string) => {
    const { data } = await apiClient.get<any>(`/orders/${id}/tracking`)
    return data
  },

  collectCodPayment: async (id: string) => {
    const { data } = await apiClient.post<any>(`/payments/order/${id}/collect-cod`)
    return data
  },

  updateOrderStatus: async (id: string, status: string) => {
    const { data } = await apiClient.patch<OrderResponseDto>(`/orders/${id}/status`, { status })
    return data
  }
}
