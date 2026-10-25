import { apiClient } from './client'
import type { AdminDashboardResponseDto } from '@/types'

export const adminApi = {
  getDashboard: async () => {
    const { data } = await apiClient.get<AdminDashboardResponseDto>('/admin/dashboard')
    return data
  }
}
