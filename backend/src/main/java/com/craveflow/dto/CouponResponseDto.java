package com.craveflow.dto;

import com.craveflow.enums.DiscountType;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record CouponResponseDto(
        UUID id,
        String code,
        String description,
        DiscountType discountType,
        BigDecimal discountValue,
        BigDecimal minimumOrderAmount,
        BigDecimal maximumDiscount,
        Instant validFrom,
        Instant validUntil,
        Integer usageLimit,
        int usedCount,
        boolean isActive,
        Instant createdAt,
        Instant updatedAt
) {
}
