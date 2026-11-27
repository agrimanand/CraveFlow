import { apiClient } from './client'
import type {
  PagedResponse,
  RestaurantResponse,
  RestaurantDetailResponse,
  MenuResponse,
  FoodItemDetailResponse,
  ReviewResponseDto,
} from '@/types'

export interface RestaurantQueryParams {
  query?: string;
  page?: number;
  size?: number;
  sort?: string;
  rating?: number;
  maxDeliveryTime?: number;
  priceRange?: string;
  openNow?: boolean;
  cuisine?: string;
  vegetarianOnly?: boolean;
  locality?: string;
  userLat?: number;
  userLng?: number;
}

export const restaurantApi = {
  getRestaurants: async (params?: RestaurantQueryParams) => {
    const { data } = await apiClient.get<PagedResponse<RestaurantResponse>>('/restaurants', { params })
    return data
  },

  searchRestaurants: async (query: string, page = 0, size = 12) => {
    const { data } = await apiClient.get<PagedResponse<RestaurantResponse>>('/restaurants/search', {
      params: { query, page, size }
    })
    return data
  },

  getRestaurantById: async (id: string) => {
    const { data } = await apiClient.get<RestaurantDetailResponse>(`/restaurants/${id}`)
    return data
  },

  getRestaurantMenu: async (id: string) => {
    const { data } = await apiClient.get<MenuResponse>(`/restaurants/${id}/menu`)
    return data
  },

  getFoodItem: async (restaurantId: string, itemId: string) => {
    const { data } = await apiClient.get<FoodItemDetailResponse>(`/restaurants/${restaurantId}/menu/items/${itemId}`)
    return data
  },

  getMyRestaurant: async () => {
    const { data } = await apiClient.get<RestaurantDetailResponse>('/restaurants/me')
    return data
  },

  toggleItemAvailability: async (restaurantId: string, itemId: string, available: boolean) => {
    const { data } = await apiClient.patch<{ available: boolean }>(
      `/restaurants/${restaurantId}/items/${itemId}/availability`,
      null,
      { params: { available } }
    )
    return data
  },

  toggleRestaurantOpenStatus: async (restaurantId: string, open: boolean) => {
    const { data } = await apiClient.patch<RestaurantDetailResponse>(
      `/restaurants/${restaurantId}/status`,
      null,
      { params: { open } }
    )
    return data
  },

  getRestaurantOrders: async (restaurantId: string, page = 0, size = 20, status?: string) => {
    const { data } = await apiClient.get<PagedResponse<any>>(`/orders/restaurant/${restaurantId}`, {
      params: { page, size, status }
    })
    return data
  },

  getRestaurantReviews: async (restaurantId: string, page = 0, size = 10) => {
    const { data } = await apiClient.get<PagedResponse<ReviewResponseDto>>(
      `/restaurants/${restaurantId}/reviews`,
      { params: { page, size } }
    )
    return data
  }
}
