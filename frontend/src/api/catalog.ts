import { apiClient } from './client'

export const catalogApi = {
  getStatus: async () => {
    const { data } = await apiClient.get<{ restaurants: number; categories: number; foodItems: number }>('/catalog/status')
    return data
  },

  seedCatalog: async () => {
    const { data } = await apiClient.post<{
      restaurantsInserted: number
      restaurantsExisting: number
      itemsInserted: number
      itemsExisting: number
      message: string
    }>('/catalog/seed')
    return data
  },
}
