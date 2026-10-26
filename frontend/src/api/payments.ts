import { apiClient } from './client'
import type {
  PaymentRequestDto,
  PaymentResponseDto,
  RazorpayOrderResponse,
  RazorpayVerifyRequest,
} from '@/types'

export const paymentsApi = {
  createPayment: async (request: PaymentRequestDto) => {
    const { data } = await apiClient.post<PaymentResponseDto>('/payments', request)
    return data
  },

  createRazorpayOrder: async (orderId: string) => {
    const { data } = await apiClient.post<RazorpayOrderResponse>('/payments/razorpay/create-order', {
      orderId,
    })
    return data
  },

  verifyRazorpayPayment: async (request: RazorpayVerifyRequest) => {
    const { data } = await apiClient.post<PaymentResponseDto>('/payments/razorpay/verify', request)
    return data
  },

  processCashOnDelivery: async (orderId: string) => {
    const { data } = await apiClient.post<PaymentResponseDto>('/payments/cod', {
      orderId,
    })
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
