import { apiClient } from './client'
import type { DeliveryTrackingResponseDto, OrderResponseDto } from '@/types'

export const deliveryApi = {
  getAvailableDeliveries: async () => {
    const { data } = await apiClient.get<DeliveryTrackingResponseDto[]>('/delivery/available')
    return data
  },

  acceptDelivery: async (orderId: string) => {
    const { data } = await apiClient.post<DeliveryTrackingResponseDto>(`/delivery/orders/${orderId}/accept`)
    return data
  },

  getMyDeliveries: async () => {
    const { data } = await apiClient.get<DeliveryTrackingResponseDto[]>('/delivery/my-deliveries')
    return data
  },

  updateLocation: async (orderId: string, latitude: number, longitude: number) => {
    const { data } = await apiClient.patch<DeliveryTrackingResponseDto>(`/delivery/tracking/${orderId}/location`, {
      latitude,
      longitude
    })
    return data
  },

  getTracking: async (orderId: string) => {
    const { data } = await apiClient.get<DeliveryTrackingResponseDto>(`/delivery/tracking/${orderId}`)
    return data
  },

  updateOrderStatus: async (orderId: string, status: string) => {
    const { data } = await apiClient.patch<OrderResponseDto>(`/orders/${orderId}/status`, { status })
    return data
  }
}
