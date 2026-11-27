import { apiClient } from './client'
import type {
  AdminDashboardResponseDto,
  PagedResponse,
  OrderSummaryResponseDto,
  OrderResponseDto,
  RestaurantDetailResponse,
  RestaurantDashboardStatsDto,
  RestaurantSummaryDto
} from '@/types'

export const adminApi = {
  getDashboard: async () => {
    const { data } = await apiClient.get<AdminDashboardResponseDto>('/admin/dashboard')
    return data
  },

  getDashboardStats: async (restaurantId?: string) => {
    const { data } = await apiClient.get<RestaurantDashboardStatsDto>('/admin/dashboard-stats', {
      params: restaurantId ? { restaurantId } : {}
    })
    return data
  },

  getOrdersDetailed: async (params?: {
    restaurantId?: string;
    status?: string;
    query?: string;
    page?: number;
    size?: number;
  }) => {
    const { data } = await apiClient.get<PagedResponse<OrderResponseDto>>('/admin/orders-detailed', {
      params: params || {}
    })
    return data
  },

  getAccessibleRestaurants: async () => {
    const { data } = await apiClient.get<RestaurantSummaryDto[]>('/admin/restaurants/summary')
    return data
  },

  getAllOrders: async (page = 0, size = 20) => {
    const { data } = await apiClient.get<PagedResponse<OrderSummaryResponseDto>>('/admin/orders', {
      params: { page, size }
    })
    return data
  },

  updateOrderStatus: async (orderId: string, status: string, notes?: string) => {
    const { data } = await apiClient.patch<OrderResponseDto>(`/admin/orders/${orderId}/status`, {
      status,
      notes
    })
    return data
  },

  collectCodPayment: async (orderId: string) => {
    const { data } = await apiClient.post<any>(`/payments/order/${orderId}/collect-cod`)
    return data
  },

  seedCatalog: async () => {
    const { data } = await apiClient.post<{ restaurantsInserted: number; itemsInserted: number; summary: string }>('/admin/catalog/seed')
    return data
  },

  toggleRestaurantStatus: async (restaurantId: string, open: boolean) => {
    const { data } = await apiClient.patch<RestaurantDetailResponse>(`/admin/restaurants/${restaurantId}/status`, null, {
      params: { open }
    })
    return data
  },

  toggleItemAvailability: async (restaurantId: string, itemId: string, available: boolean) => {
    const { data } = await apiClient.patch<{ available: boolean }>(`/admin/restaurants/${restaurantId}/items/${itemId}/availability`, null, {
      params: { available }
    })
    return data
  },

  assignUserRole: async (userId: string, role: string) => {
    const { data } = await apiClient.post<any>(`/admin/users/${userId}/assign-role`, { role })
    return data
  }
}
