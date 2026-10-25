import { apiClient } from './client'

export interface CouponResponseDto {
  id: string;
  code: string;
  discountType: 'PERCENTAGE' | 'FLAT';
  discountValue: number;
  minOrderAmount?: number;
  maxDiscount?: number;
  validUntil?: string;
  isActive: boolean;
}

export interface CouponValidationResponseDto {
  valid: boolean;
  code: string;
  discount: number;
  message: string;
}

export const couponApi = {
  getActiveCoupons: async () => {
    const { data } = await apiClient.get<CouponResponseDto[]>('/coupons/active')
    return data
  },

  validateCoupon: async (code: string, orderAmount: number) => {
    const { data } = await apiClient.get<CouponValidationResponseDto>('/coupons/validate', {
      params: { code, orderAmount }
    })
    return data
  },

  getCouponByCode: async (code: string) => {
    const { data } = await apiClient.get<CouponResponseDto>(`/coupons/${code}`)
    return data
  }
}
