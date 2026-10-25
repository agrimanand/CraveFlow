import { apiClient } from './client'
import type { PaymentRequestDto, PaymentResponseDto } from '@/types'

export const paymentsApi = {
  createPayment: async (request: PaymentRequestDto) => {
    const { data } = await apiClient.post<PaymentResponseDto>('/payments', request)
    return data
  },

  createAndProcessSandboxPayment: async (request: PaymentRequestDto) => {
    const { data } = await apiClient.post<PaymentResponseDto>('/payments/sandbox', request)
    return data
  },

  processSandboxPayment: async (id: string, success = true) => {
    const { data } = await apiClient.post<PaymentResponseDto>(`/payments/${id}/process-sandbox`, null, {
      params: { success }
    })
    return data
  },

  getPaymentById: async (id: string) => {
    const { data } = await apiClient.get<PaymentResponseDto>(`/payments/${id}`)
    return data
  },

  getPaymentByOrderId: async (orderId: string) => {
    const { data } = await apiClient.get<PaymentResponseDto>(`/payments/order/${orderId}`)
    return data
  }
}
