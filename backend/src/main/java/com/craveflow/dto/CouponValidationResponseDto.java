package com.craveflow.dto;

import java.math.BigDecimal;

public record CouponValidationResponseDto(
        boolean valid,
        String code,
        BigDecimal discountAmount,
        String message
) {
}
