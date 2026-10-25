import { apiClient } from './client'
import type { FavoriteResponseDto } from '@/types'

export const favoriteApi = {
  /**
   * Get all favorites for the authenticated user
   */
  getUserFavorites: async (): Promise<FavoriteResponseDto[]> => {
    const response = await apiClient.get('/favorites')
    return response.data
  },

  /**
   * Check if a specific restaurant is favorited
   */
  isFavorite: async (restaurantId: string): Promise<boolean> => {
    const response = await apiClient.get(`/favorites/${restaurantId}/status`)
    return response.data.isFavorite
  },

  /**
   * Add a restaurant to favorites
   */
  addFavorite: async (restaurantId: string): Promise<FavoriteResponseDto> => {
    const response = await apiClient.post(`/favorites/${restaurantId}`)
    return response.data
  },

  /**
   * Remove a restaurant from favorites
   */
  removeFavorite: async (restaurantId: string): Promise<void> => {
    await apiClient.delete(`/favorites/${restaurantId}`)
  },

  /**
   * Toggle favorite status (adds if not favorited, removes if favorited)
   */
  toggleFavorite: async (restaurantId: string): Promise<FavoriteResponseDto | null> => {
    const response = await apiClient.post(`/favorites/${restaurantId}/toggle`)
    return response.status === 204 ? null : response.data
  },
}
