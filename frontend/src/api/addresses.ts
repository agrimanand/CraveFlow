import { apiClient } from './client'
import type { AddressResponseDto } from '@/types'

export interface CreateAddressRequest {
  label: string;
  addressLine1: string;
  addressLine2?: string;
  city: string;
  state: string;
  postalCode: string;
  isDefault?: boolean;
}

export const addressApi = {
  getUserAddresses: async () => {
    const { data } = await apiClient.get<AddressResponseDto[]>('/addresses')
    return data
  },

  addAddress: async (request: CreateAddressRequest) => {
    const { data } = await apiClient.post<AddressResponseDto>('/addresses', request)
    return data
  },

  updateAddress: async (id: string, request: Partial<CreateAddressRequest>) => {
    const { data } = await apiClient.put<AddressResponseDto>(`/addresses/${id}`, request)
    return data
  },

  setDefaultAddress: async (id: string) => {
    const { data } = await apiClient.post<AddressResponseDto>(`/addresses/${id}/default`)
    return data
  },

  deleteAddress: async (id: string) => {
    await apiClient.delete(`/addresses/${id}`)
  }
}
